package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.HeadsetMic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ChatMessage
import com.example.data.GameCategory
import com.example.data.GamingSession
import com.example.data.OnlineStatus
import com.example.data.SquadAnnouncement
import com.example.data.SquadMember
import com.example.data.UiState
import com.example.data.VoiceRoom
import com.example.ui.components.EmptySquadState
import com.example.ui.components.ErrorBanner
import com.example.ui.components.GlassCard
import com.example.ui.components.MemberAvatar
import com.example.ui.components.NeonPill
import com.example.ui.components.SectionHeader
import com.example.ui.components.formatClockTime
import com.example.ui.components.gameAccentColor
import com.example.ui.components.statusColor
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElevatedCharcoal
import com.example.ui.theme.GamingViolet
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OnlineGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun DashboardScreen(
    me: SquadMember,
    membersState: UiState<List<SquadMember>>,
    voiceRoomsState: UiState<List<VoiceRoom>>,
    messagesState: UiState<List<ChatMessage>>,
    announcementsState: UiState<List<SquadAnnouncement>>,
    sessionsState: UiState<List<GamingSession>>,
    unreadNotificationCount: Int,
    onSetPresenceAndGame: (OnlineStatus, GameCategory?) -> Unit,
    onCreateSession: (String, GameCategory, String) -> Unit,
    onToggleRsvp: (GamingSession) -> Unit,
    onOpenChat: () -> Unit,
    onOpenVoice: () -> Unit,
    onJoinVoiceRoom: (VoiceRoom) -> Unit,
    onOpenGamingHub: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAdmin: () -> Unit,
    onInspectMember: (SquadMember) -> Unit
) {
    val members = (membersState as? UiState.Success)?.data.orEmpty()
    val voiceRooms = (voiceRoomsState as? UiState.Success)?.data.orEmpty()
    val recentMessages = (messagesState as? UiState.Success)?.data.orEmpty().takeLast(3).reversed()
    val announcements = (announcementsState as? UiState.Success)?.data.orEmpty()
    val sessions = (sessionsState as? UiState.Success)?.data.orEmpty()

    val onlineMembers = members.filter { it.resolvedStatus != OnlineStatus.OFFLINE }
    val gamingMembers = members.filter { !it.currentGame.isNullOrBlank() || it.resolvedStatus == OnlineStatus.GAMING }

    var showScheduleDialog by remember { mutableStateOf(false) }
    var showStatusDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 920.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Hero Welcome Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .border(
                            1.dp,
                            Brush.linearGradient(listOf(NeonPurple.copy(alpha = 0.65f), ElectricBlue.copy(alpha = 0.45f))),
                            RoundedCornerShape(22.dp)
                        )
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_squad_banner_1796560782513),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        ObsidianBg.copy(alpha = 0.92f),
                                        ObsidianBg.copy(alpha = 0.68f),
                                        ObsidianBg.copy(alpha = 0.85f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_launcher_logo_1796560782378),
                                    contentDescription = "9 Aafat Logo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(1.dp, NeonPurple, RoundedCornerShape(12.dp))
                                )
                                Column {
                                    Text(
                                        text = "9 AAFAT",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "ONE SQUAD. ONE CONNECTION.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ElectricBlue
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (me.adminFlag) {
                                    IconButton(
                                        onClick = onOpenAdmin,
                                        modifier = Modifier.testTag("dashboard_admin_button")
                                    ) {
                                        Icon(Icons.Default.Shield, contentDescription = "Admin Panel", tint = NeonPurple)
                                    }
                                }
                                IconButton(
                                    onClick = onOpenNotifications,
                                    modifier = Modifier.testTag("dashboard_notifications_button")
                                ) {
                                    BadgedBox(
                                        badge = {
                                            if (unreadNotificationCount > 0) {
                                                Badge(containerColor = NeonPurple) {
                                                    Text("$unreadNotificationCount")
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Default.Notifications, contentDescription = "Notifications", tint = TextPrimary)
                                    }
                                }
                            }
                        }

                        Text(
                            text = "Welcome back, ${me.displayName.ifBlank { me.username }}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            NeonPill(
                                text = me.resolvedStatus.label,
                                accent = statusColor(me.resolvedStatus)
                            )
                            if (!me.currentGame.isNullOrBlank()) {
                                NeonPill(
                                    text = "Playing ${me.currentGame}",
                                    accent = gameAccentColor(me.currentGame),
                                    icon = Icons.Default.SportsEsports
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            OutlinedButton(
                                onClick = { showStatusDialog = true },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.6f)),
                                modifier = Modifier.testTag("dashboard_set_status_button")
                            ) {
                                Text("Set Game / Status", style = MaterialTheme.typography.labelMedium, color = ElectricBlue)
                            }
                        }
                    }
                }
            }

            // Error display if any core feed fails
            if (membersState is UiState.Error) {
                item { ErrorBanner(membersState.message) }
            }

            // 2. Real-Time Squad Metrics (2x2 Grid)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DashboardKpiCard(
                            label = "SQUAD MEMBERS",
                            value = "${members.size}",
                            icon = Icons.Default.Group,
                            accent = NeonPurple,
                            modifier = Modifier.weight(1f)
                        )
                        DashboardKpiCard(
                            label = "ONLINE NOW",
                            value = "${onlineMembers.size}",
                            icon = Icons.Default.WifiTethering,
                            accent = OnlineGreen,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DashboardKpiCard(
                            label = "GAMING NOW",
                            value = "${gamingMembers.size}",
                            icon = Icons.Default.SportsEsports,
                            accent = GamingViolet,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenGamingHub
                        )
                        DashboardKpiCard(
                            label = "VOICE ROOMS",
                            value = "${voiceRooms.size}",
                            icon = Icons.Default.HeadsetMic,
                            accent = ElectricBlue,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenVoice
                        )
                    }
                }
            }

            // 3. Squad Announcements (if any posted by Admin)
            if (announcements.isNotEmpty()) {
                item {
                    val latest = announcements.first()
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        glowAccent = NeonPurple
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Campaign, contentDescription = null, tint = NeonPurple, modifier = Modifier.size(20.dp))
                            Text("SQUAD ANNOUNCEMENT", style = MaterialTheme.typography.labelMedium, color = NeonPurple)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(latest.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(latest.body, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Posted by ${latest.authorName}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    }
                }
            }

            // 4. Online & Gaming Squad Roster
            item {
                SectionHeader(
                    title = "Squad Presence",
                    subtitle = "${onlineMembers.size} online · ${gamingMembers.size} in game"
                )
            }
            item {
                if (members.isEmpty()) {
                    EmptySquadState(
                        icon = Icons.Default.Group,
                        title = "Your Squad Starts Here",
                        subtitle = if (me.adminFlag) {
                            "Generate an invite code in the Admin Panel to bring your friends into 9 Aafat."
                        } else {
                            "Approved squad members will appear here in real time."
                        },
                        actionLabel = if (me.adminFlag) "Open Admin Panel" else null,
                        onAction = if (me.adminFlag) onOpenAdmin else null
                    )
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(members, key = { it.uid.ifBlank { it.id } }) { member ->
                            GlassCard(
                                modifier = Modifier
                                    .width(142.dp)
                                    .testTag("dashboard_member_card_${member.username}"),
                                glowAccent = if (!member.currentGame.isNullOrBlank()) gameAccentColor(member.currentGame) else null,
                                contentPadding = PaddingValues(12.dp),
                                onClick = { onInspectMember(member) }
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    MemberAvatar(
                                        displayName = member.displayName.ifBlank { member.username },
                                        avatarUrl = member.avatarUrl,
                                        status = member.resolvedStatus,
                                        size = 48.dp
                                    )
                                    Text(
                                        text = member.displayName.ifBlank { member.username },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = member.currentGame?.takeIf { it.isNotBlank() } ?: member.resolvedStatus.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (!member.currentGame.isNullOrBlank()) gameAccentColor(member.currentGame) else statusColor(member.resolvedStatus),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 5. Active Voice Rooms
            item {
                SectionHeader(
                    title = "Active Voice Rooms",
                    subtitle = "Live squad signaling channels",
                    actionLabel = "All Rooms",
                    onActionClick = onOpenVoice
                )
            }
            item {
                if (voiceRooms.isEmpty()) {
                    EmptySquadState(
                        icon = Icons.Default.HeadsetMic,
                        title = "No Voice Rooms Live",
                        subtitle = "Spin up a voice or video room for the squad to jump in.",
                        actionLabel = "Open Voice Lobby",
                        onAction = onOpenVoice
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        voiceRooms.take(3).forEach { room ->
                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                glowAccent = ElectricBlue,
                                onClick = { onJoinVoiceRoom(room) }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.GraphicEq, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(26.dp))
                                        Column {
                                            Text(room.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                            Text(
                                                text = "${room.roomType} · ${room.participantUids.size} active · Host: ${room.hostName}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary
                                            )
                                        }
                                    }
                                    NeonPill("JOIN", accent = ElectricBlue, icon = Icons.Default.PlayArrow)
                                }
                            }
                        }
                    }
                }
            }

            // 6. Recent Squad Messages
            item {
                SectionHeader(
                    title = "Recent Squad Chat",
                    actionLabel = "Open Chat",
                    onActionClick = onOpenChat
                )
            }
            item {
                if (recentMessages.isEmpty()) {
                    EmptySquadState(
                        icon = Icons.AutoMirrored.Filled.Chat,
                        title = "Main Channel Quiet",
                        subtitle = "Drop the first message in the 9 Aafat main group chat.",
                        actionLabel = "Open Squad Chat",
                        onAction = onOpenChat
                    )
                } else {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onOpenChat
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            recentMessages.forEach { msg ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = msg.senderName,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = ElectricBlue
                                        )
                                        Text(
                                            text = msg.text,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = formatClockTime(msg.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 7. Upcoming Gaming Sessions
            item {
                SectionHeader(
                    title = "Upcoming Gaming Sessions",
                    subtitle = "Plan squad drops and RSVP",
                    actionLabel = "+ Schedule",
                    onActionClick = { showScheduleDialog = true }
                )
            }
            item {
                if (sessions.isEmpty()) {
                    EmptySquadState(
                        icon = Icons.Default.Event,
                        title = "No Sessions Scheduled",
                        subtitle = "Schedule tonight's BGMI push, GTA heist, or Minecraft build.",
                        actionLabel = "Schedule Session",
                        onAction = { showScheduleDialog = true }
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        sessions.forEach { session ->
                            val joined = me.uid in session.rsvpUids
                            val accent = gameAccentColor(session.game)
                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                glowAccent = accent
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        NeonPill(session.game, accent = accent, icon = Icons.Default.SportsEsports)
                                        Text(session.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                        Text(
                                            text = "${session.scheduledLabel} · ${session.rsvpUids.size} going · Host: ${session.hostName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Button(
                                        onClick = { onToggleRsvp(session) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (joined) ElevatedCharcoal else NeonPurple
                                        ),
                                        modifier = Modifier.testTag("session_rsvp_${session.id}")
                                    ) {
                                        Text(if (joined) "Going ✓" else "RSVP")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showStatusDialog) {
        StatusAndGameDialog(
            currentStatus = me.resolvedStatus,
            currentGame = GameCategory.fromLabel(me.currentGame),
            onDismiss = { showStatusDialog = false },
            onSave = { status, game ->
                showStatusDialog = false
                onSetPresenceAndGame(status, game)
            }
        )
    }

    if (showScheduleDialog) {
        ScheduleSessionDialog(
            onDismiss = { showScheduleDialog = false },
            onCreate = { title, game, whenLabel ->
                showScheduleDialog = false
                onCreateSession(title, game, whenLabel)
            }
        )
    }
}

@Composable
private fun DashboardKpiCard(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    GlassCard(
        modifier = modifier,
        glowAccent = accent,
        contentPadding = PaddingValues(14.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(value, style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
    }
}

@Composable
private fun StatusAndGameDialog(
    currentStatus: OnlineStatus,
    currentGame: GameCategory?,
    onDismiss: () -> Unit,
    onSave: (OnlineStatus, GameCategory?) -> Unit
) {
    var selectedStatus by remember { mutableStateOf(currentStatus) }
    var selectedGame by remember { mutableStateOf(currentGame) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CharcoalSurface,
        title = { Text("Presence & Current Game", color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Presence Status", style = MaterialTheme.typography.labelLarge, color = ElectricBlue)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(OnlineStatus.ONLINE, OnlineStatus.GAMING, OnlineStatus.AWAY).forEach { st ->
                        FilterChip(
                            selected = selectedStatus == st,
                            onClick = { selectedStatus = st },
                            label = { Text(st.label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NeonPurple.copy(alpha = 0.3f))
                        )
                    }
                }
                Text("Currently Playing (Manual)", style = MaterialTheme.typography.labelLarge, color = ElectricBlue)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = selectedGame == null,
                        onClick = { selectedGame = null },
                        label = { Text("None / Not Playing") }
                    )
                    GameCategory.entries.chunked(2).forEach { rowGames ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            rowGames.forEach { game ->
                                FilterChip(
                                    selected = selectedGame == game,
                                    onClick = {
                                        selectedGame = game
                                        selectedStatus = OnlineStatus.GAMING
                                    },
                                    label = { Text(game.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = gameAccentColor(game.label).copy(alpha = 0.25f)
                                    )
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(selectedStatus, selectedGame) },
                colors = ButtonDefaults.buttonColors(containerColor = NeonPurple)
            ) {
                Text("Update")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}

@Composable
private fun ScheduleSessionDialog(
    onDismiss: () -> Unit,
    onCreate: (String, GameCategory, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var timeLabel by remember { mutableStateOf("Tonight 10:00 PM") }
    var selectedGame by remember { mutableStateOf(GameCategory.BGMI) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CharcoalSurface,
        title = { Text("Schedule Squad Session", color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(60) },
                    label = { Text("Session Title") },
                    placeholder = { Text("Rank Push / Heist Night") },
                    singleLine = true,
                    colors = squadTextFieldColors()
                )
                OutlinedTextField(
                    value = timeLabel,
                    onValueChange = { timeLabel = it.take(50) },
                    label = { Text("When") },
                    placeholder = { Text("Tonight 10:30 PM") },
                    singleLine = true,
                    colors = squadTextFieldColors()
                )
                Text("Select Game", style = MaterialTheme.typography.labelLarge, color = ElectricBlue)
                GameCategory.entries.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        pair.forEach { g ->
                            FilterChip(
                                selected = selectedGame == g,
                                onClick = { selectedGame = g },
                                label = { Text(g.label) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.trim().length >= 2 && timeLabel.trim().length >= 2) {
                        onCreate(title.trim(), selectedGame, timeLabel.trim())
                    }
                },
                enabled = title.trim().length >= 2 && timeLabel.trim().length >= 2,
                colors = ButtonDefaults.buttonColors(containerColor = NeonPurple)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Schedule")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}
