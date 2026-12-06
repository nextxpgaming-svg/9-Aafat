package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom

class SquadRepository(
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

    fun observeMyMember(uid: String): Flow<SquadMember?> = flow {
        require(uid.isNotBlank()) { "UID cannot be blank" }
        val path = "members/$uid"
        emitAll(
            db.collection("members").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(SquadMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .logFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    fun observeApprovedMembers(uid: String): Flow<List<SquadMember>> = flow {
        require(uid.isNotBlank()) { "UID cannot be blank" }
        val path = "members"
        emitAll(
            db.collection("members")
                .whereEqualTo("membershipStatus", "APPROVED")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SquadMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareBy<SquadMember> {
                                when (it.resolvedStatus) {
                                    OnlineStatus.GAMING -> 0
                                    OnlineStatus.ONLINE -> 1
                                    OnlineStatus.AWAY -> 2
                                    OnlineStatus.OFFLINE -> 3
                                }
                            }.thenBy { it.username.lowercase() }
                        )
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeAllMembersForAdmin(uid: String): Flow<List<SquadMember>> = flow {
        require(uid.isNotBlank()) { "UID cannot be blank" }
        val path = "members"
        emitAll(
            db.collection("members")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SquadMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeInvitesForAdmin(uid: String): Flow<List<SquadInvite>> = flow {
        require(uid.isNotBlank()) { "UID cannot be blank" }
        val path = "invites"
        emitAll(
            db.collection("invites")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SquadInvite::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeAnnouncements(uid: String): Flow<List<SquadAnnouncement>> = flow {
        require(uid.isNotBlank()) { "UID cannot be blank" }
        val path = "announcements"
        emitAll(
            db.collection("announcements")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SquadAnnouncement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeUpcomingSessions(uid: String): Flow<List<GamingSession>> = flow {
        require(uid.isNotBlank()) { "UID cannot be blank" }
        val path = "gaming_sessions"
        emitAll(
            db.collection("gaming_sessions")
                .snapshots()
                .map { snap ->
                    snap.toObjects(GamingSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeNotifications(uid: String): Flow<List<SquadNotification>> = flow {
        require(uid.isNotBlank()) { "UID cannot be blank" }
        val path = "users/$uid/notifications"
        emitAll(
            db.collection("users").document(uid).collection("notifications")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SquadNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun bootstrapOwnerProfile(
        username: String,
        displayName: String,
        email: String?,
        avatarUrl: String?,
        bio: String?
    ): Result<Unit> {
        val cleanUsername = username.trim()
        val cleanDisplay = displayName.trim().ifBlank { cleanUsername }
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            require(cleanUsername.matches(Regex("^[a-zA-Z0-9_]{3,24}$"))) {
                "Username must be 3–24 characters using letters, numbers, or underscores."
            }
            // 1. Create authoritative admin record
            db.collection("admins").document(uid).set(
                mapOf(
                    "uid" to uid,
                    "grantedBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // 2. Store private PII separately
            savePrivateInfoInternal(uid, email)

            // 3. Create approved ADMIN squad profile
            val payload = mapOf(
                "uid" to uid,
                "username" to cleanUsername,
                "displayName" to cleanDisplay.take(40),
                "avatarUrl" to avatarUrl?.take(500),
                "bio" to bio?.trim()?.takeIf { it.isNotBlank() }?.take(200),
                "role" to "ADMIN",
                "membershipStatus" to "APPROVED",
                "onlineStatus" to "ONLINE",
                "lastActiveAt" to FieldValue.serverTimestamp(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            db.collection("members").document(uid).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "members/$uid")
            Result.failure(e)
        }
    }

    suspend fun registerWithInviteCode(
        inviteCodeRaw: String,
        username: String,
        displayName: String,
        email: String?,
        avatarUrl: String?,
        bio: String?
    ): Result<Unit> {
        val code = inviteCodeRaw.trim().uppercase()
        val cleanUsername = username.trim()
        val cleanDisplay = displayName.trim().ifBlank { cleanUsername }
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            require(code.matches(Regex("^[a-zA-Z0-9_\\-]{4,32}$"))) {
                "Enter a valid squad invite code."
            }
            require(cleanUsername.matches(Regex("^[a-zA-Z0-9_]{3,24}$"))) {
                "Username must be 3–24 characters using letters, numbers, or underscores."
            }
            val inviteRef = db.collection("invites").document(code)
            val inviteSnap = inviteRef.get().await()
            if (!inviteSnap.exists()) {
                return Result.failure(IllegalArgumentException("Invite code not found. Ask a 9 Aafat admin for a valid code."))
            }
            val invite = inviteSnap.toObject(SquadInvite::class.java)
            if (invite == null || !invite.active || invite.usesCount >= invite.maxUses) {
                return Result.failure(IllegalArgumentException("This invite code is expired or has reached its maximum uses."))
            }

            savePrivateInfoInternal(uid, email)

            val memberPayload = mapOf(
                "uid" to uid,
                "username" to cleanUsername,
                "displayName" to cleanDisplay.take(40),
                "avatarUrl" to avatarUrl?.take(500),
                "bio" to bio?.trim()?.takeIf { it.isNotBlank() }?.take(200),
                "role" to "MEMBER",
                "membershipStatus" to "PENDING",
                "onlineStatus" to "ONLINE",
                "inviteCodeUsed" to code,
                "lastActiveAt" to FieldValue.serverTimestamp(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            db.collection("members").document(uid).set(memberPayload).await()

            // Increment invite usesCount (rules verify usesCount == existing + 1)
            try {
                inviteRef.update(
                    mapOf(
                        "usesCount" to (invite.usesCount + 1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } catch (_: Exception) {
                // Non-fatal if concurrent redemption already reached maxUses
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "members/$uid")
            Result.failure(e)
        }
    }

    private suspend fun savePrivateInfoInternal(uid: String, email: String?) {
        val data = mapOf(
            "uid" to uid,
            "email" to email?.take(120),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }
        db.collection("users").document(uid).collection("private").document("info").set(data).await()
    }

    suspend fun updateMyPresenceAndGame(
        onlineStatus: OnlineStatus,
        currentGame: String?,
        currentActivity: String? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "members/$uid"
        return try {
            val updates = mutableMapOf<String, Any?>(
                "onlineStatus" to onlineStatus.wireValue,
                "currentGame" to currentGame?.takeIf { it.isNotBlank() }?.take(40),
                "lastActiveAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (currentActivity != null) {
                updates["currentActivity"] = currentActivity.trim().takeIf { it.isNotBlank() }?.take(80)
            }
            db.collection("members").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMyProfile(
        username: String,
        displayName: String,
        bio: String?,
        currentActivity: String?
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "members/$uid"
        return try {
            val cleanUsername = username.trim()
            val cleanDisplay = displayName.trim()
            require(cleanUsername.matches(Regex("^[a-zA-Z0-9_]{3,24}$"))) {
                "Username must be 3–24 letters, numbers, or underscores."
            }
            require(cleanDisplay.length in 1..40) { "Display name must be 1–40 characters." }
            db.collection("members").document(uid).update(
                mapOf(
                    "username" to cleanUsername,
                    "displayName" to cleanDisplay,
                    "bio" to bio?.trim()?.takeIf { it.isNotBlank() }?.take(200),
                    "currentActivity" to currentActivity?.trim()?.takeIf { it.isNotBlank() }?.take(80),
                    "lastActiveAt" to FieldValue.serverTimestamp(),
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

    suspend fun markOfflineBeforeSignOut() {
        val uid = auth.currentUser?.uid ?: return
        try {
            db.collection("members").document(uid).update(
                mapOf(
                    "onlineStatus" to OnlineStatus.OFFLINE.wireValue,
                    "lastActiveAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
            // Best-effort presence update
        }
    }

    // --- ADMIN OPERATIONS ---

    suspend fun setMemberApproval(
        targetUid: String,
        newStatus: MembershipStatus,
        adminName: String
    ): Result<Unit> {
        val adminUid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "members/$targetUid"
        return try {
            db.collection("members").document(targetUid).update(
                mapOf(
                    "membershipStatus" to newStatus.wireValue,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (newStatus == MembershipStatus.APPROVED) {
                sendNotification(
                    recipientUid = targetUid,
                    senderUid = adminUid,
                    senderName = adminName,
                    type = "MEMBER_APPROVED",
                    title = "Welcome to 9 Aafat",
                    body = "$adminName approved your squad access. Jump into the Hub!"
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setMemberAdminRole(targetUid: String, makeAdmin: Boolean): Result<Unit> {
        val adminUid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "members/$targetUid"
        return try {
            if (makeAdmin) {
                db.collection("admins").document(targetUid).set(
                    mapOf(
                        "uid" to targetUid,
                        "grantedBy" to adminUid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                db.collection("admins").document(targetUid).delete().await()
            }
            db.collection("members").document(targetUid).update(
                mapOf(
                    "role" to if (makeAdmin) "ADMIN" else "MEMBER",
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

    suspend fun createInviteCode(maxUses: Long, note: String?): Result<String> {
        val adminUid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val random = SecureRandom()
        val suffix = (1..6).map { alphabet[random.nextInt(alphabet.length)] }.joinToString("")
        val code = "9AAFAT-$suffix"
        val path = "invites/$code"
        return try {
            val boundedUses = maxUses.coerceIn(1L, 100L)
            val payload = mapOf(
                "code" to code,
                "createdBy" to adminUid,
                "active" to true,
                "maxUses" to boundedUses,
                "usesCount" to 0L,
                "note" to note?.trim()?.takeIf { it.isNotBlank() }?.take(100),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("invites").document(code).set(payload).await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleInviteActive(code: String, active: Boolean): Result<Unit> {
        val path = "invites/$code"
        return try {
            requireUserId()
            db.collection("invites").document(code).update(
                mapOf(
                    "active" to active,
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

    suspend fun deleteInvite(code: String): Result<Unit> {
        val path = "invites/$code"
        return try {
            requireUserId()
            db.collection("invites").document(code).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun postAnnouncement(authorName: String, title: String, body: String): Result<Unit> {
        val adminUid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docRef = db.collection("announcements").document()
        return try {
            val cleanTitle = title.trim()
            val cleanBody = body.trim()
            require(cleanTitle.length in 1..80) { "Announcement title must be 1–80 characters." }
            require(cleanBody.length in 1..500) { "Announcement body must be 1–500 characters." }
            docRef.set(
                mapOf(
                    "authorUid" to adminUid,
                    "authorName" to authorName.take(40),
                    "title" to cleanTitle,
                    "body" to cleanBody,
                    "pinned" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteAnnouncement(announcementId: String): Result<Unit> {
        val path = "announcements/$announcementId"
        return try {
            requireUserId()
            db.collection("announcements").document(announcementId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- UPCOMING GAMING SESSIONS ---

    suspend fun createGamingSession(
        hostName: String,
        title: String,
        game: GameCategory,
        scheduledLabel: String
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docRef = db.collection("gaming_sessions").document()
        return try {
            val cleanTitle = title.trim()
            val cleanTime = scheduledLabel.trim()
            require(cleanTitle.length in 2..60) { "Session title must be 2–60 characters." }
            require(cleanTime.length in 2..50) { "Time label must be 2–50 characters." }
            docRef.set(
                mapOf(
                    "title" to cleanTitle,
                    "game" to game.label,
                    "hostUid" to uid,
                    "hostName" to hostName.take(40),
                    "scheduledLabel" to cleanTime,
                    "rsvpUids" to listOf(uid),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleSessionRsvp(session: GamingSession): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "gaming_sessions/${session.id}"
        return try {
            val updated = if (uid in session.rsvpUids) {
                session.rsvpUids - uid
            } else {
                (session.rsvpUids + uid).distinct().take(30)
            }
            db.collection("gaming_sessions").document(session.id).update(
                mapOf(
                    "rsvpUids" to updated,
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

    suspend fun deleteGamingSession(sessionId: String): Result<Unit> {
        val path = "gaming_sessions/$sessionId"
        return try {
            requireUserId()
            db.collection("gaming_sessions").document(sessionId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- NOTIFICATIONS ---

    suspend fun sendNotification(
        recipientUid: String,
        senderUid: String,
        senderName: String,
        type: String,
        title: String,
        body: String,
        targetId: String? = null
    ): Result<Unit> {
        val docRef = db.collection("users").document(recipientUid).collection("notifications").document()
        return try {
            val payload = mapOf(
                "recipientUid" to recipientUid,
                "senderUid" to senderUid,
                "senderName" to senderName.take(40),
                "type" to type,
                "title" to title.take(80),
                "body" to body.take(240),
                "targetId" to targetId?.take(128),
                "seen" to false,
                "createdAt" to FieldValue.serverTimestamp()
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

    suspend fun markNotificationSeen(uid: String, notifId: String): Result<Unit> {
        val path = "users/$uid/notifications/$notifId"
        return try {
            requireUserId()
            db.collection("users").document(uid)
                .collection("notifications").document(notifId)
                .update("seen", true)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markAllNotificationsSeen(uid: String, unseenIds: List<String>): Result<Unit> {
        return try {
            requireUserId()
            if (unseenIds.isEmpty()) return Result.success(Unit)
            val batch = db.batch()
            unseenIds.forEach { id ->
                val ref = db.collection("users").document(uid).collection("notifications").document(id)
                batch.update(ref, "seen", true)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid/notifications")
            Result.failure(e)
        }
    }
}
