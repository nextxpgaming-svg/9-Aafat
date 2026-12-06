package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HeadsetMic
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.SquadMember
import com.example.data.UiState
import com.example.data.VoiceRoom
import com.example.ui.components.EmptySquadState
import com.example.ui.components.ErrorBanner
import com.example.ui.components.GlassCard
import com.example.ui.components.MemberAvatar
import com.example.ui.components.NeonPill
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AwayAmber
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.DangerRed
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElevatedCharcoal
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.OnlineGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@Composable
fun VoiceRoomsScreen(
    me: SquadMember,
    members: List<SquadMember>,
    voiceRoomsState: UiState<List<VoiceRoom>>,
    activeVoiceRoomId: String?,
    onCreateRoom: (name: String, roomType: String) -> Unit,
    onJoinRoom: (VoiceRoom) -> Unit,
    onLeaveRoom: (VoiceRoom) -> Unit,
    onToggleMute: (VoiceRoom) -> Unit,
    onToggleCamera: (VoiceRoom) -> Unit,
    onInviteMember: (VoiceRoom, SquadMember) -> Unit,
    onDeleteRoom: (String) -> Unit
) {
    val rooms = (voiceRoomsState as? UiState.Success)?.data.orEmpty()
    val joinedRoom = rooms.firstOrNull { me.uid in it.participantUids || it.id == activeVoiceRoomId && me.uid in it.participantUids }

    var showCreateDialog by remember { mutableStateOf(false) }
    var showWebRtcGuide by remember { mutableStateOf(false) }
    var inviteTargetRoom by remember { mutableStateOf<VoiceRoom?>(null) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 900.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SectionHeader(
                    title = "Voice & Video Rooms",
                    subtitle = "Real-time Firestore room signaling & LiveKit WebRTC bridge",
                    actionLabel = "+ Create Room",
                    onActionClick = { showCreateDialog = true }
                )
            }

            // Honest WebRTC Media Bridge Status Banner
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    glowAccent = ElectricBlue,
                    onClick = { showWebRtcGuide = true }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(22.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("WebRTC Media Transport Ready (Phase 3 Integration)", style = MaterialTheme.typography.titleSmall, color = ElectricBlue)
                            Text(
                                text = "Room state, live participants, mute/camera flags, and call invites sync in real time via Firestore. Tap to view LiveKit / TURN media server setup requirements.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            // Active Connected Room Panel
            if (joinedRoom != null) {
                item {
                    ActiveVoiceRoomCard(
                        me = me,
                        room = joinedRoom,
                        members = members,
                        onToggleMute = { onToggleMute(joinedRoom) },
                        onToggleCamera = { onToggleCamera(joinedRoom) },
                        onInviteClick = { inviteTargetRoom = joinedRoom },
                        onLeave = { onLeaveRoom(joinedRoom) }
                    )
                }
            }

            when (voiceRoomsState) {
                is UiState.Loading -> item {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = NeonPurple)
                    }
                }
                is UiState.Error -> item { ErrorBanner(voiceRoomsState.message) }
                is UiState.Success -> {
                    if (rooms.isEmpty()) {
                        item {
                            EmptySquadState(
                                icon = Icons.Default.HeadsetMic,
                                title = "No Active Squad Rooms",
                                subtitle = "Create a Voice Lounge or Video Room to coordinate with 9 Aafat.",
                                actionLabel = "Create Room",
                                onAction = { showCreateDialog = true }
                            )
                        }
                    } else {
                        items(rooms, key = { it.id }) { room ->
                            val isMember = me.uid in room.participantUids
                            val canClose = room.hostUid == me.uid || me.adminFlag
                            GlassCard(
                                modifier = Modifier.fillMaxWidth().testTag("voice_room_card_${room.id}"),
                                glowAccent = if (isMember) OnlineGreen else NeonPurple
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            NeonPill(
                                                text = room.roomType,
                                                accent = if (room.roomType == "VIDEO") NeonPurple else ElectricBlue,
                                                icon = if (room.roomType == "VIDEO") Icons.Default.Videocam else Icons.Default.GraphicEq
                                            )
                                            Text(
                                                text = "${room.participantUids.size} in room",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = OnlineGreen
                                            )
                                        }
                                        Text(room.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                        Text("Host: ${room.hostName}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        if (canClose) {
                                            IconButton(onClick = { onDeleteRoom(room.id) }) {
                                                Icon(Icons.Default.Delete, contentDescription = "Close room", tint = DangerRed)
                                            }
                                        }
                                        Button(
                                            onClick = { if (isMember) onLeaveRoom(room) else onJoinRoom(room) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (isMember) DangerRed else NeonPurple
                                            ),
                                            modifier = Modifier.testTag("voice_room_join_${room.id}")
                                        ) {
                                            Text(if (isMember) "Leave" else "Join")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateVoiceRoomDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { name, type ->
                showCreateDialog = false
                onCreateRoom(name, type)
            }
        )
    }

    if (inviteTargetRoom != null) {
        val room = inviteTargetRoom!!
        val candidates = members.filter { it.uid != me.uid && it.uid !in room.participantUids }
        AlertDialog(
            onDismissRequest = { inviteTargetRoom = null },
            containerColor = CharcoalSurface,
            title = { Text("Invite to ${room.name}", color = TextPrimary) },
            text = {
                if (candidates.isEmpty()) {
                    Text("All approved squad members are already in this room.", color = TextSecondary)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        candidates.forEach { member ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ElevatedCharcoal)
                                    .clickable {
                                        onInviteMember(room, member)
                                        inviteTargetRoom = null
                                    }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MemberAvatar(member.displayName.ifBlank { member.username }, member.avatarUrl, member.resolvedStatus, size = 34.dp)
                                Text(member.displayName.ifBlank { member.username }, color = TextPrimary, modifier = Modifier.weight(1f))
                                Text("Invite", color = ElectricBlue, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { inviteTargetRoom = null }) { Text("Close", color = TextSecondary) } }
        )
    }

    if (showWebRtcGuide) {
        AlertDialog(
            onDismissRequest = { showWebRtcGuide = false },
            containerColor = CharcoalSurface,
            title = { Text("WebRTC / LiveKit Setup Guide", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "To stream live encrypted audio & video inside 9 Aafat rooms without exposing secrets in the Android client:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "1. Create a LiveKit Cloud project (or self-hosted LiveKit + TURN server).\n" +
                            "2. Deploy a lightweight token endpoint (Cloud Run / Firebase Function) holding LIVEKIT_API_KEY and LIVEKIT_API_SECRET server-side.\n" +
                            "3. Add the LiveKit Android SDK dependency and request RECORD_AUDIO / CAMERA runtime permissions only when joining a room.\n" +
                            "4. Store the public LIVEKIT_URL and token endpoint URL in AI Studio Secrets (.env.example).",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            },
            confirmButton = {
                Button(onClick = { showWebRtcGuide = false }, colors = ButtonDefaults.buttonColors(containerColor = NeonPurple)) {
                    Text("Got It")
                }
            }
        )
    }
}

@Composable
private fun ActiveVoiceRoomCard(
    me: SquadMember,
    room: VoiceRoom,
    members: List<SquadMember>,
    onToggleMute: () -> Unit,
    onToggleCamera: () -> Unit,
    onInviteClick: () -> Unit,
    onLeave: () -> Unit
) {
    val isMuted = me.uid in room.mutedUids
    val isCamOn = me.uid in room.cameraOnUids
    var elapsedSec by remember(room.id) { mutableLongStateOf(0L) }

    LaunchedEffect(room.id, room.createdAt) {
        while (true) {
            val startMs = room.createdAt?.toDate()?.time ?: System.currentTimeMillis()
            elapsedSec = ((System.currentTimeMillis() - startMs) / 1000L).coerceAtLeast(0L)
            delay(1000L)
        }
    }

    val mins = elapsedSec / 60L
    val secs = elapsedSec % 60L
    val durationLabel = "%02d:%02d".format(mins, secs)

    GlassCard(
        modifier = Modifier.fillMaxWidth().testTag("active_voice_room_panel"),
        glowAccent = OnlineGreen
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                NeonPill("SIGNALING CONNECTED · $durationLabel", accent = OnlineGreen)
                Spacer(modifier = Modifier.height(6.dp))
                Text(room.name, style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
            }
            OutlinedButton(
                onClick = onInviteClick,
                border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.6f))
            ) {
                Icon(Icons.Default.PersonAdd, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Invite", color = ElectricBlue)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text("ACTIVE PARTICIPANTS (${room.participantUids.size})", style = MaterialTheme.typography.labelSmall, color = TextMuted)
        Spacer(modifier = Modifier.height(8.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            room.participantUids.forEach { uid ->
                val member = members.firstOrNull { it.uid == uid }
                val muted = uid in room.mutedUids
                val camOn = uid in room.cameraOnUids
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ElevatedCharcoal)
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MemberAvatar(
                        displayName = member?.displayName ?: member?.username ?: "Member",
                        avatarUrl = member?.avatarUrl,
                        status = member?.resolvedStatus ?: com.example.data.OnlineStatus.ONLINE,
                        size = 36.dp
                    )
                    Text(
                        text = member?.displayName?.ifBlank { member.username } ?: "Squad Member",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = if (muted) Icons.Default.MicOff else Icons.Default.Mic,
                        contentDescription = if (muted) "Muted" else "Mic active",
                        tint = if (muted) DangerRed else OnlineGreen,
                        modifier = Modifier.size(18.dp)
                    )
                    if (room.roomType == "VIDEO") {
                        Icon(
                            imageVector = if (camOn) Icons.Default.Videocam else Icons.Default.VideocamOff,
                            contentDescription = if (camOn) "Camera on" else "Camera off",
                            tint = if (camOn) ElectricBlue else TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onToggleMute,
                modifier = Modifier.weight(1f).height(48.dp).testTag("voice_mute_button"),
                border = BorderStroke(1.dp, if (isMuted) AwayAmber else BorderHairline)
            ) {
                Icon(if (isMuted) Icons.Default.MicOff else Icons.Default.Mic, contentDescription = null, tint = if (isMuted) AwayAmber else TextPrimary)
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isMuted) "Unmute" else "Mute", color = TextPrimary)
            }
            if (room.roomType == "VIDEO") {
                OutlinedButton(
                    onClick = onToggleCamera,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("voice_camera_button"),
                    border = BorderStroke(1.dp, if (isCamOn) ElectricBlue else BorderHairline)
                ) {
                    Icon(if (isCamOn) Icons.Default.Videocam else Icons.Default.VideocamOff, contentDescription = null, tint = if (isCamOn) ElectricBlue else TextPrimary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isCamOn) "Cam On" else "Cam Off", color = TextPrimary)
                }
            }
            Button(
                onClick = onLeave,
                modifier = Modifier.height(48.dp).testTag("voice_leave_button"),
                colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
            ) {
                Icon(Icons.Default.CallEnd, contentDescription = "Leave Room", tint = Color.White)
            }
        }
    }
}

@Composable
private fun CreateVoiceRoomDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String) -> Unit
) {
    var roomName by remember { mutableStateOf("") }
    var roomType by remember { mutableStateOf("VOICE") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CharcoalSurface,
        title = { Text("Create Squad Room", color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = roomName,
                    onValueChange = { roomName = it.take(50) },
                    label = { Text("Room Name") },
                    placeholder = { Text("Late Night Lounge / BGMI Comms") },
                    singleLine = true,
                    colors = squadTextFieldColors()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("VOICE", "VIDEO").forEach { type ->
                        FilterChip(
                            selected = roomType == type,
                            onClick = { roomType = type },
                            label = { Text(type) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (roomName.trim().length >= 2) onCreate(roomName.trim(), roomType) },
                enabled = roomName.trim().length >= 2,
                colors = ButtonDefaults.buttonColors(containerColor = NeonPurple)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}
