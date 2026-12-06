package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val BOOTSTRAP_OWNER_EMAIL = "nextxpgaming@gmail.com"

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class GameCategory(val label: String) {
    MINECRAFT("Minecraft"),
    GTA_V("GTA V"),
    BGMI("BGMI"),
    FREE_FIRE("Free Fire"),
    OTHER("Other Games");

    companion object {
        fun fromLabel(raw: String?): GameCategory? =
            entries.firstOrNull { it.label.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true) }
    }
}

enum class OnlineStatus(val wireValue: String, val label: String) {
    ONLINE("ONLINE", "Online"),
    GAMING("GAMING", "In Game"),
    AWAY("AWAY", "Away"),
    OFFLINE("OFFLINE", "Offline");

    companion object {
        fun fromWire(raw: String?): OnlineStatus =
            entries.firstOrNull { it.wireValue == raw } ?: OFFLINE
    }
}

enum class MembershipStatus(val wireValue: String) {
    PENDING("PENDING"),
    APPROVED("APPROVED"),
    REJECTED("REJECTED"),
    REMOVED("REMOVED");

    companion object {
        fun fromWire(raw: String?): MembershipStatus =
            entries.firstOrNull { it.wireValue == raw } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class SquadMember(
    @DocumentId val id: String = "",
    val uid: String = "",
    val username: String = "",
    val displayName: String = "",
    val avatarUrl: String? = null,
    val bio: String? = null,
    val role: String = "MEMBER",
    val membershipStatus: String = "PENDING",
    val onlineStatus: String = "OFFLINE",
    val currentGame: String? = null,
    val currentActivity: String? = null,
    val inviteCodeUsed: String? = null,
    @ServerTimestamp val lastActiveAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val adminFlag: Boolean get() = role == "ADMIN"
    val approvedFlag: Boolean get() = membershipStatus == "APPROVED"
    val resolvedStatus: OnlineStatus get() = OnlineStatus.fromWire(onlineStatus)
    val resolvedMembership: MembershipStatus get() = MembershipStatus.fromWire(membershipStatus)
}

@Keep
@IgnoreExtraProperties
data class SquadInvite(
    @DocumentId val id: String = "",
    val code: String = "",
    val createdBy: String = "",
    val active: Boolean = true,
    val maxUses: Long = 5L,
    val usesCount: Long = 0L,
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SquadAnnouncement(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val title: String = "",
    val body: String = "",
    val pinned: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val senderAvatarUrl: String? = null,
    val text: String = "",
    val attachmentName: String? = null,
    val attachmentType: String? = null,
    val replyToId: String? = null,
    val replyToSender: String? = null,
    val replyToPreview: String? = null,
    val pinned: Boolean = false,
    val edited: Boolean = false,
    val reactions: Map<String, List<String>> = emptyMap(),
    val readByUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatChannelMeta(
    @DocumentId val id: String = "",
    val channelId: String = "",
    val typingUid: String? = null,
    val typingName: String? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DmThread(
    @DocumentId val id: String = "",
    val participantUids: List<String> = emptyList(),
    val participantNames: Map<String, String> = emptyMap(),
    val lastMessageText: String = "",
    val lastMessageSenderUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun otherMemberName(myUid: String): String {
        val otherUid = participantUids.firstOrNull { it != myUid } ?: return "Squad Member"
        return participantNames[otherUid] ?: "Squad Member"
    }

    fun otherMemberUid(myUid: String): String =
        participantUids.firstOrNull { it != myUid } ?: ""
}

@Keep
@IgnoreExtraProperties
data class DmMessage(
    @DocumentId val id: String = "",
    val participantUids: List<String> = emptyList(),
    val senderUid: String = "",
    val senderName: String = "",
    val text: String = "",
    val replyToId: String? = null,
    val replyToPreview: String? = null,
    val edited: Boolean = false,
    val reactions: Map<String, List<String>> = emptyMap(),
    val readByUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VoiceRoom(
    @DocumentId val id: String = "",
    val name: String = "",
    val roomType: String = "VOICE",
    val hostUid: String = "",
    val hostName: String = "",
    val linkedPartyId: String? = null,
    val participantUids: List<String> = emptyList(),
    val mutedUids: List<String> = emptyList(),
    val cameraOnUids: List<String> = emptyList(),
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GamingParty(
    @DocumentId val id: String = "",
    val title: String = "",
    val game: String = "BGMI",
    val leaderUid: String = "",
    val leaderName: String = "",
    val maxPlayers: Long = 4L,
    val memberUids: List<String> = emptyList(),
    val readyUids: List<String> = emptyList(),
    val status: String = "OPEN",
    val voiceRoomId: String? = null,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GamingSession(
    @DocumentId val id: String = "",
    val title: String = "",
    val game: String = "BGMI",
    val hostUid: String = "",
    val hostName: String = "",
    val scheduledLabel: String = "",
    val rsvpUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SquadNotification(
    @DocumentId val id: String = "",
    val recipientUid: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val type: String = "SYSTEM",
    val title: String = "",
    val body: String = "",
    val targetId: String? = null,
    val seen: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)
