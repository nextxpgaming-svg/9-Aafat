package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BOOTSTRAP_OWNER_EMAIL
import com.example.data.ChatChannelMeta
import com.example.data.ChatMessage
import com.example.data.CommsRepository
import com.example.data.DmMessage
import com.example.data.DmThread
import com.example.data.GameCategory
import com.example.data.GamingParty
import com.example.data.GamingSession
import com.example.data.MembershipStatus
import com.example.data.NotificationPreferences
import com.example.data.OnlineStatus
import com.example.data.SquadAnnouncement
import com.example.data.SquadInvite
import com.example.data.SquadMember
import com.example.data.SquadNotification
import com.example.data.SquadPreferences
import com.example.data.SquadRepository
import com.example.data.UiState
import com.example.data.VoiceRoom
import com.example.data.extractFirestoreMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface GateState {
    data object Loading : GateState
    data object NeedsOwnerBootstrap : GateState
    data object NeedsInviteRegistration : GateState
    data class PendingApproval(val member: SquadMember) : GateState
    data class Denied(val member: SquadMember) : GateState
    data class Approved(val member: SquadMember) : GateState
    data class Error(val message: String) : GateState
}

@OptIn(ExperimentalCoroutinesApi::class)
class SquadViewModel(
    private val squadRepo: SquadRepository,
    private val commsRepo: CommsRepository,
    private val prefs: SquadPreferences,
    val currentUserId: String,
    val userEmail: String?,
    val userEmailVerified: Boolean,
    val userDisplayName: String?,
    val userPhotoUrl: String?
) : ViewModel() {

    private companion object {
        const val TAG = "SquadVM"
        const val STOP_TIMEOUT_MS = 5000L
        const val INITIAL_CHAT_PAGE = 40L
        const val CHAT_PAGE_INCREMENT = 30L
    }

    val isBootstrapOwner: Boolean =
        userEmail?.equals(BOOTSTRAP_OWNER_EMAIL, ignoreCase = true) == true && userEmailVerified

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    private val _actionBusy = MutableStateFlow(false)
    val actionBusy: StateFlow<Boolean> = _actionBusy.asStateFlow()

    private val _chatPageSize = MutableStateFlow(INITIAL_CHAT_PAGE)
    val chatPageSize: StateFlow<Long> = _chatPageSize.asStateFlow()

    private val _activeDmThreadId = MutableStateFlow<String?>(null)
    val activeDmThreadId: StateFlow<String?> = _activeDmThreadId.asStateFlow()

    private val _activePartyId = MutableStateFlow<String?>(null)
    val activePartyId: StateFlow<String?> = _activePartyId.asStateFlow()

    private val _activeVoiceRoomId = MutableStateFlow<String?>(null)
    val activeVoiceRoomId: StateFlow<String?> = _activeVoiceRoomId.asStateFlow()

    val notificationPrefs: StateFlow<NotificationPreferences> = prefs.notificationPrefs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), NotificationPreferences())

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(extractFirestoreMessage(rootError, "Failed to load $label")))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val gateState: StateFlow<GateState> = squadRepo.observeMyMember(currentUserId)
        .map { member ->
            when {
                member == null && isBootstrapOwner -> GateState.NeedsOwnerBootstrap
                member == null -> GateState.NeedsInviteRegistration
                member.resolvedMembership == MembershipStatus.APPROVED -> GateState.Approved(member)
                member.resolvedMembership == MembershipStatus.PENDING -> GateState.PendingApproval(member)
                else -> GateState.Denied(member)
            }
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing gate state", firestoreError ?: error)
            emit(GateState.Error(extractFirestoreMessage(error, "Unable to verify squad membership.")))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = GateState.Loading
        )

    private val approvedMemberFlow: Flow<SquadMember?> = gateState.map { (it as? GateState.Approved)?.member }

    val approvedMembers: StateFlow<UiState<List<SquadMember>>> = approvedMemberFlow
        .flatMapLatest { me ->
            if (me == null) flowOf(emptyList())
            else squadRepo.observeApprovedMembers(currentUserId)
        }
        .toUiState("squad members")

    val allMembersAdmin: StateFlow<UiState<List<SquadMember>>> = approvedMemberFlow
        .flatMapLatest { me ->
            if (me?.adminFlag == true) squadRepo.observeAllMembersForAdmin(currentUserId)
            else flowOf(emptyList())
        }
        .toUiState("all members")

    val invitesAdmin: StateFlow<UiState<List<SquadInvite>>> = approvedMemberFlow
        .flatMapLatest { me ->
            if (me?.adminFlag == true) squadRepo.observeInvitesForAdmin(currentUserId)
            else flowOf(emptyList())
        }
        .toUiState("invite codes")

    val announcements: StateFlow<UiState<List<SquadAnnouncement>>> = approvedMemberFlow
        .flatMapLatest { me ->
            if (me == null) flowOf(emptyList())
            else squadRepo.observeAnnouncements(currentUserId)
        }
        .toUiState("announcements")

    val upcomingSessions: StateFlow<UiState<List<GamingSession>>> = approvedMemberFlow
        .flatMapLatest { me ->
            if (me == null) flowOf(emptyList())
            else squadRepo.observeUpcomingSessions(currentUserId)
        }
        .toUiState("gaming sessions")

    val groupMessages: StateFlow<UiState<List<ChatMessage>>> = approvedMemberFlow
        .flatMapLatest { me ->
            if (me == null) flowOf(emptyList())
            else _chatPageSize.flatMapLatest { limit ->
                commsRepo.observeGroupMessages(currentUserId, limit)
            }
        }
        .toUiState("group chat")

    val groupTypingMeta: StateFlow<ChatChannelMeta?> = approvedMemberFlow
        .flatMapLatest { me ->
            if (me == null) flowOf(null)
            else commsRepo.observeGroupTypingMeta(currentUserId)
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val dmThreads: StateFlow<UiState<List<DmThread>>> = approvedMemberFlow
        .flatMapLatest { me ->
            if (me == null) flowOf(emptyList())
            else commsRepo.observeDmThreads(currentUserId)
        }
        .toUiState("direct messages")

    val activeDmMessages: StateFlow<UiState<List<DmMessage>>> = _activeDmThreadId
        .flatMapLatest { threadId ->
            if (threadId.isNullOrBlank()) flowOf(emptyList())
            else commsRepo.observeDmMessages(currentUserId, threadId)
        }
        .toUiState("conversation messages")

    val voiceRooms: StateFlow<UiState<List<VoiceRoom>>> = approvedMemberFlow
        .flatMapLatest { me ->
            if (me == null) flowOf(emptyList())
            else commsRepo.observeVoiceRooms(currentUserId)
        }
        .toUiState("voice rooms")

    val gamingParties: StateFlow<UiState<List<GamingParty>>> = approvedMemberFlow
        .flatMapLatest { me ->
            if (me == null) flowOf(emptyList())
            else commsRepo.observeGamingParties(currentUserId)
        }
        .toUiState("gaming parties")

    val notifications: StateFlow<UiState<List<SquadNotification>>> = approvedMemberFlow
        .flatMapLatest { me ->
            if (me == null) flowOf(emptyList())
            else squadRepo.observeNotifications(currentUserId)
        }
        .toUiState("notifications")

    fun clearBanner() {
        _bannerMessage.value = null
    }

    fun showBanner(msg: String) {
        _bannerMessage.value = msg
    }

    private fun currentApprovedMember(): SquadMember? = (gateState.value as? GateState.Approved)?.member

    // --- REGISTRATION & PRESENCE ---

    fun completeOwnerBootstrap(username: String, bio: String) {
        viewModelScope.launch {
            _actionBusy.value = true
            val res = squadRepo.bootstrapOwnerProfile(
                username = username,
                displayName = userDisplayName ?: username,
                email = userEmail,
                avatarUrl = userPhotoUrl,
                bio = bio
            )
            _actionBusy.value = false
            res.onFailure {
                _bannerMessage.value = extractFirestoreMessage(it, "Could not initialize owner profile.")
            }
        }
    }

    fun submitInviteRegistration(inviteCode: String, username: String, bio: String) {
        viewModelScope.launch {
            _actionBusy.value = true
            val res = squadRepo.registerWithInviteCode(
                inviteCodeRaw = inviteCode,
                username = username,
                displayName = userDisplayName ?: username,
                email = userEmail,
                avatarUrl = userPhotoUrl,
                bio = bio
            )
            _actionBusy.value = false
            res.onFailure {
                _bannerMessage.value = extractFirestoreMessage(it, "Invite registration failed.")
            }
        }
    }

    fun setPresenceAndGame(status: OnlineStatus, game: GameCategory?, activity: String? = null) {
        viewModelScope.launch {
            val effectiveStatus = if (game != null && status == OnlineStatus.ONLINE) OnlineStatus.GAMING else status
            squadRepo.updateMyPresenceAndGame(effectiveStatus, game?.label, activity)
                .onSuccess {
                    _bannerMessage.value = if (game != null) "Playing ${game.label}" else "Status set to ${effectiveStatus.label}"
                }
                .onFailure {
                    _bannerMessage.value = extractFirestoreMessage(it, "Failed to update status.")
                }
        }
    }

    fun updateMyProfile(username: String, displayName: String, bio: String, activity: String) {
        viewModelScope.launch {
            _actionBusy.value = true
            squadRepo.updateMyProfile(username, displayName, bio, activity)
                .onSuccess { _bannerMessage.value = "Profile updated." }
                .onFailure { _bannerMessage.value = extractFirestoreMessage(it, "Profile update failed.") }
            _actionBusy.value = false
        }
    }

    suspend fun markOfflineForSignOut() {
        squadRepo.markOfflineBeforeSignOut()
    }

    // --- GROUP CHAT ---

    fun loadOlderGroupMessages() {
        _chatPageSize.value += CHAT_PAGE_INCREMENT
    }

    fun setGroupTyping(isTyping: Boolean) {
        val me = currentApprovedMember() ?: return
        viewModelScope.launch {
            commsRepo.setGroupTypingIndicator(me.displayName.ifBlank { me.username }, isTyping)
        }
    }

    fun sendGroupMessage(
        text: String,
        replyTo: ChatMessage? = null,
        attachmentName: String? = null,
        attachmentType: String? = null
    ) {
        val me = currentApprovedMember() ?: return
        viewModelScope.launch {
            commsRepo.sendGroupMessage(me, text, replyTo, attachmentName, attachmentType)
                .onFailure { _bannerMessage.value = extractFirestoreMessage(it, "Failed to send message.") }
            commsRepo.setGroupTypingIndicator(me.displayName.ifBlank { me.username }, false)
        }
    }

    fun editGroupMessage(messageId: String, newText: String) {
        viewModelScope.launch {
            commsRepo.editGroupMessage(messageId, newText)
                .onFailure { _bannerMessage.value = extractFirestoreMessage(it, "Failed to edit message.") }
        }
    }

    fun toggleGroupReaction(message: ChatMessage, emoji: String) {
        viewModelScope.launch {
            commsRepo.toggleGroupReaction(message, emoji)
                .onFailure { _bannerMessage.value = extractFirestoreMessage(it, "Failed to react.") }
        }
    }

    fun toggleGroupPin(message: ChatMessage) {
        viewModelScope.launch {
            commsRepo.toggleGroupPin(message)
                .onFailure { _bannerMessage.value = extractFirestoreMessage(it, "Failed to update pin.") }
        }
    }

    fun markGroupMessagesSeen(messages: List<ChatMessage>) {
        viewModelScope.launch {
            commsRepo.markGroupMessagesRead(messages)
        }
    }

    fun deleteGroupMessage(messageId: String) {
        viewModelScope.launch {
            commsRepo.deleteGroupMessage(messageId)
                .onFailure { _bannerMessage.value = extractFirestoreMessage(it, "Failed to delete message.") }
        }
    }

    // --- DIRECT MESSAGES ---

    fun openDmWithMember(other: SquadMember, onOpened: (String) -> Unit = {}) {
        val me = currentApprovedMember() ?: return
        if (other.uid == me.uid) return
        viewModelScope.launch {
            commsRepo.getOrCreateDmThread(me, other)
                .onSuccess { threadId ->
                    _activeDmThreadId.value = threadId
                    onOpened(threadId)
                }
                .onFailure { _bannerMessage.value = extractFirestoreMessage(it, "Unable to open conversation.") }
        }
    }

    fun selectDmThread(threadId: String?) {
        _activeDmThreadId.value = threadId
    }

    fun sendDmMessage(thread: DmThread, text: String, replyTo: DmMessage? = null) {
        val me = currentApprovedMember() ?: return
        viewModelScope.launch {
            commsRepo.sendDmMessage(
                threadId = thread.id,
                participantUids = thread.participantUids,
                participantNames = thread.participantNames,
                sender = me,
                text = text,
                replyTo = replyTo
            ).onFailure {
                _bannerMessage.value = extractFirestoreMessage(it, "Failed to send direct message.")
            }
        }
    }

    fun deleteDmMessage(threadId: String, messageId: String) {
        viewModelScope.launch {
            commsRepo.deleteDmMessage(threadId, messageId)
                .onFailure { _bannerMessage.value = extractFirestoreMessage(it, "Failed to delete message.") }
        }
    }

    // --- VOICE ROOMS ---

    fun createVoiceRoom(name: String, roomType: String) {
        val me = currentApprovedMember() ?: return
        viewModelScope.launch {
            commsRepo.createVoiceRoom(me, name, roomType)
                .onSuccess { roomId ->
                    _activeVoiceRoomId.value = roomId
                    _bannerMessage.value = "Room created."
                }
                .onFailure { _bannerMessage.value = extractFirestoreMessage(it, "Could not create room.") }
        }
    }

    fun joinVoiceRoom(room: VoiceRoom) {
        viewModelScope.launch {
            commsRepo.joinVoiceRoom(room)
                .onSuccess { _activeVoiceRoomId.value = room.id }
                .onFailure { _bannerMessage.value = extractFirestoreMessage(it, "Could not join room.") }
        }
    }

    fun leaveVoiceRoom(room: VoiceRoom) {
        viewModelScope.launch {
            commsRepo.leaveVoiceRoom(room)
                .onSuccess {
                    if (_activeVoiceRoomId.value == room.id) _activeVoiceRoomId.value = null
                }
                .onFailure { _bannerMessage.value = extractFirestoreMessage(it, "Could not leave room.") }
        }
    }

    fun toggleVoiceMute(room: VoiceRoom) {
        viewModelScope.launch {
            commsRepo.toggleVoiceRoomMute(room)
        }
    }

    fun toggleVoiceCamera(room: VoiceRoom) {
        viewModelScope.launch {
            commsRepo.toggleVoiceRoomCamera(room)
        }
    }

    fun inviteMemberToVoiceRoom(room: VoiceRoom, target: SquadMember) {
        val me = currentApprovedMember() ?: return
        viewModelScope.launch {
            squadRepo.sendNotification(
                recipientUid = target.uid,
                senderUid = me.uid,
                senderName = me.displayName.ifBlank { me.username },
                type = "CALL_INVITE",
                title = "Voice Room Invite: ${room.name}",
                body = "${me.displayName.ifBlank { me.username }} invited you to join ${room.name}.",
                targetId = room.id
            ).onSuccess {
                _bannerMessage.value = "Invited @${target.username} to ${room.name}"
            }.onFailure {
                _bannerMessage.value = extractFirestoreMessage(it, "Failed to send call invite.")
            }
        }
    }

    fun deleteVoiceRoom(roomId: String) {
        viewModelScope.launch {
            commsRepo.deleteVoiceRoom(roomId)
                .onSuccess {
                    if (_activeVoiceRoomId.value == roomId) _activeVoiceRoomId.value = null
                    _bannerMessage.value = "Room closed."
                }
                .onFailure { _bannerMessage.value = extractFirestoreMessage(it, "Failed to close room.") }
        }
    }

    // --- GAMING HUB & PARTIES ---

    fun selectParty(partyId: String?) {
        _activePartyId.value = partyId
    }

    fun createGamingParty(title: String, game: GameCategory, maxPlayers: Long, notes: String) {
        val me = currentApprovedMember() ?: return
        viewModelScope.launch {
            _actionBusy.value = true
            commsRepo.createGamingParty(me, title, game, maxPlayers, notes)
                .onSuccess { partyId ->
                    _activePartyId.value = partyId
                    squadRepo.updateMyPresenceAndGame(OnlineStatus.GAMING, game.label, "In Party: $title")
                    _bannerMessage.value = "Gaming party created!"
                }
                .onFailure { _bannerMessage.value = extractFirestoreMessage(it, "Could not create party.") }
            _actionBusy.value = false
        }
    }

    fun joinGamingParty(party: GamingParty) {
        viewModelScope.launch {
            commsRepo.joinGamingParty(party)
                .onSuccess {
                    _activePartyId.value = party.id
                    val game = GameCategory.fromLabel(party.game)
                    squadRepo.updateMyPresenceAndGame(OnlineStatus.GAMING, game?.label ?: party.game, "In Party: ${party.title}")
                }
                .onFailure { _bannerMessage.value = extractFirestoreMessage(it, "Could not join party.") }
        }
    }

    fun leaveGamingParty(party: GamingParty) {
        viewModelScope.launch {
            commsRepo.leaveGamingParty(party)
                .onSuccess {
                    if (_activePartyId.value == party.id) _activePartyId.value = null
                }
                .onFailure { _bannerMessage.value = extractFirestoreMessage(it, "Could not leave party.") }
        }
    }

    fun togglePartyReady(party: GamingParty) {
        viewModelScope.launch {
            commsRepo.togglePartyReady(party)
                .onFailure { _bannerMessage.value = extractFirestoreMessage(it, "Could not toggle ready status.") }
        }
    }

    fun updatePartyStatus(partyId: String, status: String) {
        viewModelScope.launch {
            commsRepo.updatePartyStatus(partyId, status)
                .onFailure { _bannerMessage.value = extractFirestoreMessage(it, "Failed to update party status.") }
        }
    }

    fun deleteGamingParty(party: GamingParty) {
        viewModelScope.launch {
            commsRepo.deleteGamingParty(party)
                .onSuccess {
                    if (_activePartyId.value == party.id) _activePartyId.value = null
                    _bannerMessage.value = "Party disbanded."
                }
                .onFailure { _bannerMessage.value = extractFirestoreMessage(it, "Failed to disband party.") }
        }
    }

    fun inviteMemberToParty(party: GamingParty, target: SquadMember) {
        val me = currentApprovedMember() ?: return
        viewModelScope.launch {
            squadRepo.sendNotification(
                recipientUid = target.uid,
                senderUid = me.uid,
                senderName = me.displayName.ifBlank { me.username },
                type = "PARTY_INVITE",
                title = "${party.game} Party Invite",
                body = "${me.displayName.ifBlank { me.username }} invited you to '${party.title}'.",
                targetId = party.id
            ).onSuccess {
                _bannerMessage.value = "Party invite sent to @${target.username}"
            }.onFailure {
                _bannerMessage.value = extractFirestoreMessage(it, "Failed to send invite.")
            }
        }
    }

    // --- UPCOMING SESSIONS ---

    fun createGamingSession(title: String, game: GameCategory, scheduledLabel: String) {
        val me = currentApprovedMember() ?: return
        viewModelScope.launch {
            squadRepo.createGamingSession(me.displayName.ifBlank { me.username }, title, game, scheduledLabel)
                .onSuccess { _bannerMessage.value = "Gaming session scheduled!" }
                .onFailure { _bannerMessage.value = extractFirestoreMessage(it, "Failed to schedule session.") }
        }
    }

    fun toggleSessionRsvp(session: GamingSession) {
        viewModelScope.launch {
            squadRepo.toggleSessionRsvp(session)
        }
    }

    fun deleteGamingSession(sessionId: String) {
        viewModelScope.launch {
            squadRepo.deleteGamingSession(sessionId)
        }
    }

    // --- NOTIFICATIONS & PREFERENCES ---

    fun markNotificationSeen(notifId: String) {
        viewModelScope.launch {
            squadRepo.markNotificationSeen(currentUserId, notifId)
        }
    }

    fun markAllNotificationsSeen(notifs: List<SquadNotification>) {
        viewModelScope.launch {
            val ids = notifs.filter { !it.seen && it.id.isNotBlank() }.map { it.id }
            squadRepo.markAllNotificationsSeen(currentUserId, ids)
        }
    }

    fun updateNotificationPref(type: String, enabled: Boolean) {
        viewModelScope.launch {
            when (type) {
                "messages" -> prefs.setMessageAlerts(enabled)
                "calls" -> prefs.setCallAlerts(enabled)
                "parties" -> prefs.setPartyInvites(enabled)
                "activity" -> prefs.setFriendActivity(enabled)
            }
        }
    }

    // --- ADMIN ACTIONS ---

    fun approveMember(member: SquadMember) {
        val me = currentApprovedMember() ?: return
        viewModelScope.launch {
            squadRepo.setMemberApproval(member.uid, MembershipStatus.APPROVED, me.displayName.ifBlank { me.username })
                .onSuccess { _bannerMessage.value = "Approved @${member.username}" }
                .onFailure { _bannerMessage.value = extractFirestoreMessage(it, "Approval failed.") }
        }
    }

    fun rejectOrRemoveMember(member: SquadMember, status: MembershipStatus) {
        val me = currentApprovedMember() ?: return
        viewModelScope.launch {
            squadRepo.setMemberApproval(member.uid, status, me.displayName.ifBlank { me.username })
                .onSuccess { _bannerMessage.value = "Updated @${member.username} to ${status.wireValue}" }
                .onFailure { _bannerMessage.value = extractFirestoreMessage(it, "Update failed.") }
        }
    }

    fun toggleAdminRole(member: SquadMember) {
        viewModelScope.launch {
            squadRepo.setMemberAdminRole(member.uid, !member.adminFlag)
                .onSuccess {
                    _bannerMessage.value = if (!member.adminFlag) "Promoted @${member.username} to Admin" else "Removed Admin from @${member.username}"
                }
                .onFailure { _bannerMessage.value = extractFirestoreMessage(it, "Role change failed.") }
        }
    }

    fun generateInviteCode(maxUses: Long, note: String) {
        viewModelScope.launch {
            squadRepo.createInviteCode(maxUses, note)
                .onSuccess { code -> _bannerMessage.value = "Invite created: $code" }
                .onFailure { _bannerMessage.value = extractFirestoreMessage(it, "Could not create invite code.") }
        }
    }

    fun toggleInviteActive(invite: SquadInvite) {
        viewModelScope.launch {
            squadRepo.toggleInviteActive(invite.code, !invite.active)
        }
    }

    fun deleteInvite(code: String) {
        viewModelScope.launch {
            squadRepo.deleteInvite(code)
        }
    }

    fun postAnnouncement(title: String, body: String) {
        val me = currentApprovedMember() ?: return
        viewModelScope.launch {
            squadRepo.postAnnouncement(me.displayName.ifBlank { me.username }, title, body)
                .onSuccess { _bannerMessage.value = "Announcement published." }
                .onFailure { _bannerMessage.value = extractFirestoreMessage(it, "Could not publish announcement.") }
        }
    }

    fun deleteAnnouncement(id: String) {
        viewModelScope.launch {
            squadRepo.deleteAnnouncement(id)
        }
    }
}
