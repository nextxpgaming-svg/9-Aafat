package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CommsRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun <T> Flow<T>.logFirestoreErrors(uid: String, op: OperationType, path: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    // --- MAIN GROUP CHAT (PAGINATED) ---

    fun observeGroupMessages(uid: String, limitCount: Long): Flow<List<ChatMessage>> = flow {
        require(uid.isNotBlank()) { "UID cannot be blank" }
        val path = "group_messages"
        emitAll(
            db.collection("group_messages")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limitCount)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeGroupTypingMeta(uid: String): Flow<ChatChannelMeta?> = flow {
        require(uid.isNotBlank()) { "UID cannot be blank" }
        val path = "chat_meta/main_group"
        emitAll(
            db.collection("chat_meta").document("main_group")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(ChatChannelMeta::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .logFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    suspend fun setGroupTypingIndicator(memberName: String, isTyping: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "chat_meta/main_group"
        return try {
            val payload = mapOf(
                "channelId" to "main_group",
                "typingUid" to if (isTyping) uid else null,
                "typingName" to if (isTyping) memberName.take(40) else null,
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("chat_meta").document("main_group").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun sendGroupMessage(
        sender: SquadMember,
        text: String,
        replyTo: ChatMessage? = null,
        attachmentName: String? = null,
        attachmentType: String? = null
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docRef = db.collection("group_messages").document()
        return try {
            val cleanText = text.trim()
            require(cleanText.length in 1..1500) { "Message must be 1–1500 characters." }
            val payload = mapOf(
                "senderUid" to uid,
                "senderName" to sender.displayName.ifBlank { sender.username }.take(40),
                "senderAvatarUrl" to sender.avatarUrl?.take(500),
                "text" to cleanText,
                "attachmentName" to attachmentName?.take(160),
                "attachmentType" to attachmentType,
                "replyToId" to replyTo?.id?.takeIf { it.isNotBlank() }?.take(128),
                "replyToSender" to replyTo?.senderName?.take(40),
                "replyToPreview" to replyTo?.text?.take(140),
                "pinned" to false,
                "edited" to false,
                "reactions" to emptyMap<String, List<String>>(),
                "readByUids" to listOf(uid),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun editGroupMessage(messageId: String, newText: String): Result<Unit> {
        val path = "group_messages/$messageId"
        return try {
            requireUserId()
            val clean = newText.trim()
            require(clean.length in 1..1500) { "Message must be 1–1500 characters." }
            db.collection("group_messages").document(messageId).update(
                mapOf(
                    "text" to clean,
                    "edited" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleGroupReaction(message: ChatMessage, emoji: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "group_messages/${message.id}"
        return try {
            val updated = message.reactions.toMutableMap()
            val currentList = updated[emoji].orEmpty()
            val nextList = if (uid in currentList) currentList - uid else (currentList + uid).distinct()
            if (nextList.isEmpty()) updated.remove(emoji) else updated[emoji] = nextList
            db.collection("group_messages").document(message.id).update(
                mapOf(
                    "reactions" to updated.entries.take(12).associate { it.key to it.value },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleGroupPin(message: ChatMessage): Result<Unit> {
        val path = "group_messages/${message.id}"
        return try {
            requireUserId()
            db.collection("group_messages").document(message.id).update(
                mapOf(
                    "pinned" to !message.pinned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markGroupMessagesRead(messages: List<ChatMessage>): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val unread = messages.filter { it.id.isNotBlank() && uid !in it.readByUids }.takeLast(10)
        if (unread.isEmpty()) return Result.success(Unit)
        return try {
            val batch = db.batch()
            unread.forEach { msg ->
                val ref = db.collection("group_messages").document(msg.id)
                val nextReaders = (msg.readByUids + uid).distinct().take(50)
                batch.update(ref, "readByUids", nextReaders)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "group_messages")
            Result.failure(e)
        }
    }

    suspend fun deleteGroupMessage(messageId: String): Result<Unit> {
        val path = "group_messages/$messageId"
        return try {
            requireUserId()
            db.collection("group_messages").document(messageId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- PRIVATE 1:1 DIRECT MESSAGES ---

    fun deterministicDmThreadId(uid1: String, uid2: String): String =
        if (uid1 < uid2) "${uid1}_${uid2}" else "${uid2}_${uid1}"

    fun observeDmThreads(uid: String): Flow<List<DmThread>> = flow {
        require(uid.isNotBlank()) { "UID cannot be blank" }
        val path = "dm_threads"
        emitAll(
            db.collection("dm_threads")
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(DmThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeDmMessages(uid: String, threadId: String): Flow<List<DmMessage>> = flow {
        require(uid.isNotBlank() && threadId.isNotBlank()) { "UID and threadId cannot be blank" }
        val path = "dm_threads/$threadId/messages"
        emitAll(
            db.collection("dm_threads").document(threadId).collection("messages")
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(DmMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun getOrCreateDmThread(me: SquadMember, other: SquadMember): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val threadId = deterministicDmThreadId(uid, other.uid)
        val docRef = db.collection("dm_threads").document(threadId)
        return try {
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val participants = listOf(uid, other.uid).sorted()
                val names = mapOf(
                    uid to me.displayName.ifBlank { me.username }.take(40),
                    other.uid to other.displayName.ifBlank { other.username }.take(40)
                )
                docRef.set(
                    mapOf(
                        "participantUids" to participants,
                        "participantNames" to names,
                        "lastMessageText" to "",
                        "lastMessageSenderUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(threadId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun sendDmMessage(
        threadId: String,
        participantUids: List<String>,
        participantNames: Map<String, String>,
        sender: SquadMember,
        text: String,
        replyTo: DmMessage? = null
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val msgRef = db.collection("dm_threads").document(threadId).collection("messages").document()
        return try {
            val clean = text.trim()
            require(clean.length in 1..1500) { "Message must be 1–1500 characters." }
            val payload = mapOf(
                "participantUids" to participantUids,
                "senderUid" to uid,
                "senderName" to sender.displayName.ifBlank { sender.username }.take(40),
                "text" to clean,
                "replyToId" to replyTo?.id?.takeIf { it.isNotBlank() }?.take(128),
                "replyToPreview" to replyTo?.text?.take(140),
                "edited" to false,
                "reactions" to emptyMap<String, List<String>>(),
                "readByUids" to listOf(uid),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            msgRef.set(payload).await()

            db.collection("dm_threads").document(threadId).update(
                mapOf(
                    "participantNames" to participantNames,
                    "lastMessageText" to clean.take(200),
                    "lastMessageSenderUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, msgRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteDmMessage(threadId: String, messageId: String): Result<Unit> {
        val path = "dm_threads/$threadId/messages/$messageId"
        return try {
            requireUserId()
            db.collection("dm_threads").document(threadId)
                .collection("messages").document(messageId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- VOICE & VIDEO ROOMS SIGNALING ---

    fun observeVoiceRooms(uid: String): Flow<List<VoiceRoom>> = flow {
        require(uid.isNotBlank()) { "UID cannot be blank" }
        val path = "voice_rooms"
        emitAll(
            db.collection("voice_rooms")
                .snapshots()
                .map { snap ->
                    snap.toObjects(VoiceRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.active }
                        .sortedByDescending { it.participantUids.size }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun createVoiceRoom(
        host: SquadMember,
        name: String,
        roomType: String,
        linkedPartyId: String? = null
    ): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docRef = db.collection("voice_rooms").document()
        return try {
            val cleanName = name.trim()
            require(cleanName.length in 2..50) { "Room name must be 2–50 characters." }
            val payload = mapOf(
                "name" to cleanName,
                "roomType" to roomType,
                "hostUid" to uid,
                "hostName" to host.displayName.ifBlank { host.username }.take(40),
                "linkedPartyId" to linkedPartyId?.take(128),
                "participantUids" to listOf(uid),
                "mutedUids" to emptyList<String>(),
                "cameraOnUids" to if (roomType == "VIDEO") listOf(uid) else emptyList(),
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun joinVoiceRoom(room: VoiceRoom): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "voice_rooms/${room.id}"
        return try {
            val nextParticipants = (room.participantUids + uid).distinct().take(20)
            db.collection("voice_rooms").document(room.id).update(
                mapOf(
                    "participantUids" to nextParticipants,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun leaveVoiceRoom(room: VoiceRoom): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "voice_rooms/${room.id}"
        return try {
            db.collection("voice_rooms").document(room.id).update(
                mapOf(
                    "participantUids" to (room.participantUids - uid),
                    "mutedUids" to (room.mutedUids - uid),
                    "cameraOnUids" to (room.cameraOnUids - uid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleVoiceRoomMute(room: VoiceRoom): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "voice_rooms/${room.id}"
        return try {
            val nextMuted = if (uid in room.mutedUids) room.mutedUids - uid else (room.mutedUids + uid).distinct()
            db.collection("voice_rooms").document(room.id).update(
                mapOf(
                    "mutedUids" to nextMuted,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleVoiceRoomCamera(room: VoiceRoom): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "voice_rooms/${room.id}"
        return try {
            val nextCam = if (uid in room.cameraOnUids) room.cameraOnUids - uid else (room.cameraOnUids + uid).distinct()
            db.collection("voice_rooms").document(room.id).update(
                mapOf(
                    "cameraOnUids" to nextCam,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteVoiceRoom(roomId: String): Result<Unit> {
        val path = "voice_rooms/$roomId"
        return try {
            requireUserId()
            db.collection("voice_rooms").document(roomId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- GAMING HUB & PARTIES ---

    fun observeGamingParties(uid: String): Flow<List<GamingParty>> = flow {
        require(uid.isNotBlank()) { "UID cannot be blank" }
        val path = "gaming_parties"
        emitAll(
            db.collection("gaming_parties")
                .snapshots()
                .map { snap ->
                    snap.toObjects(GamingParty::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.status != "CLOSED" }
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun createGamingParty(
        leader: SquadMember,
        title: String,
        game: GameCategory,
        maxPlayers: Long,
        notes: String?
    ): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val partyRef = db.collection("gaming_parties").document()
        return try {
            val cleanTitle = title.trim()
            require(cleanTitle.length in 2..60) { "Party title must be 2–60 characters." }
            val slots = maxPlayers.coerceIn(2L, 8L)

            // Create linked party voice room automatically
            val voiceRoomRes = createVoiceRoom(
                host = leader,
                name = "${game.label}: $cleanTitle".take(50),
                roomType = "PARTY",
                linkedPartyId = partyRef.id
            )
            val voiceRoomId = voiceRoomRes.getOrNull()

            val payload = mapOf(
                "title" to cleanTitle,
                "game" to game.label,
                "leaderUid" to uid,
                "leaderName" to leader.displayName.ifBlank { leader.username }.take(40),
                "maxPlayers" to slots,
                "memberUids" to listOf(uid),
                "readyUids" to listOf(uid),
                "status" to "OPEN",
                "voiceRoomId" to voiceRoomId,
                "notes" to notes?.trim()?.takeIf { it.isNotBlank() }?.take(200),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            partyRef.set(payload).await()
            Result.success(partyRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, partyRef.path)
            Result.failure(e)
        }
    }

    suspend fun joinGamingParty(party: GamingParty): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "gaming_parties/${party.id}"
        return try {
            if (uid in party.memberUids) return Result.success(Unit)
            if (party.memberUids.size >= party.maxPlayers) {
                return Result.failure(IllegalStateException("Party is already full."))
            }
            db.collection("gaming_parties").document(party.id).update(
                mapOf(
                    "memberUids" to (party.memberUids + uid).distinct(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun leaveGamingParty(party: GamingParty): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "gaming_parties/${party.id}"
        return try {
            db.collection("gaming_parties").document(party.id).update(
                mapOf(
                    "memberUids" to (party.memberUids - uid),
                    "readyUids" to (party.readyUids - uid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun togglePartyReady(party: GamingParty): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "gaming_parties/${party.id}"
        return try {
            val nextReady = if (uid in party.readyUids) party.readyUids - uid else (party.readyUids + uid).distinct()
            db.collection("gaming_parties").document(party.id).update(
                mapOf(
                    "readyUids" to nextReady,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePartyStatus(partyId: String, status: String): Result<Unit> {
        val path = "gaming_parties/$partyId"
        return try {
            requireUserId()
            db.collection("gaming_parties").document(partyId).update(
                mapOf(
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteGamingParty(party: GamingParty): Result<Unit> {
        val path = "gaming_parties/${party.id}"
        return try {
            requireUserId()
            party.voiceRoomId?.let { roomId ->
                try {
                    db.collection("voice_rooms").document(roomId).delete().await()
                } catch (_: Exception) {
                    // Best-effort linked room cleanup
                }
            }
            db.collection("gaming_parties").document(party.id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
