package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.HeadsetMic
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GameCategory
import com.example.data.GamingParty
import com.example.data.OnlineStatus
import com.example.data.SquadMember
import com.example.data.UiState
import com.example.data.VoiceRoom
import com.example.ui.components.EmptySquadState
import com.example.ui.components.ErrorBanner
import com.example.ui.components.GlassCard
import com.example.ui.components.MemberAvatar
import com.example.ui.components.NeonPill
import com.example.ui.components.SectionHeader
import com.example.ui.components.gameAccentColor
import com.example.ui.theme.AwayAmber
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.DangerRed
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElevatedCharcoal
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OnlineGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun GamingHubScreen(
    me: SquadMember,
    members: List<SquadMember>,
    partiesState: UiState<List<GamingParty>>,
    voiceRooms: List<VoiceRoom>,
    activePartyId: String?,
    onSelectParty: (String?) -> Unit,
    onSetCurrentGame: (GameCategory?) -> Unit,
    onCreateParty: (title: String, game: GameCategory, maxPlayers: Long, notes: String) -> Unit,
    onJoinParty: (GamingParty) -> Unit,
    onLeaveParty: (GamingParty) -> Unit,
    onToggleReady: (GamingParty) -> Unit,
    onUpdatePartyStatus: (String, String) -> Unit,
    onDeleteParty: (GamingParty) -> Unit,
    onInviteMemberToParty: (GamingParty, SquadMember) -> Unit,
    onJumpToVoiceRoom: (VoiceRoom) -> Unit
) {
    val parties = (partiesState as? UiState.Success)?.data.orEmpty()
    val activeParty = parties.firstOrNull { it.id == activePartyId }
    var selectedFilter by remember { mutableStateOf<GameCategory?>(null) }
    var showCreatePartyDialog by remember { mutableStateOf(false) }

    if (activeParty != null) {
        BackHandler { onSelectParty(null) }
        val linkedRoom = voiceRooms.firstOrNull { it.id == activeParty.voiceRoomId }
        GamingPartyRoomScreen(
            me = me,
            party = activeParty,
            members = members,
            linkedVoiceRoom = linkedRoom,
            onBack = { onSelectParty(null) },
            onToggleReady = { onToggleReady(activeParty) },
            onUpdateStatus = { st -> onUpdatePartyStatus(activeParty.id, st) },
            onLeave = { onLeaveParty(activeParty) },
            onDisband = { onDeleteParty(activeParty) },
            onInviteMember = { target -> onInviteMemberToParty(activeParty, target) },
            onOpenVoiceRoom = { room -> onJumpToVoiceRoom(room) }
        )
        return
    }

    val filteredParties = remember(parties, selectedFilter) {
        if (selectedFilter == null) parties
        else parties.filter { it.game.equals(selectedFilter!!.label, ignoreCase = true) }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 920.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Gaming Hub Hero Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .border(
                            1.dp,
                            Brush.linearGradient(listOf(NeonPurple, ElectricBlue)),
                            RoundedCornerShape(22.dp)
                        )
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_gaming_hub_banner_1796560783411),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(ObsidianBg.copy(alpha = 0.92f), ObsidianBg.copy(alpha = 0.55f))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier.fillMaxSize().padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        NeonPill("GAMING CONNECTIVITY MODE", accent = ElectricBlue, icon = Icons.Default.SportsEsports)
                        Column {
                            Text("9 Aafat Gaming Hub", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                            Text(
                                text = "PC & mobile squad parties with live voice coordination and manual game status.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Button(
                            onClick = { showCreatePartyDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
                            modifier = Modifier.testTag("create_gaming_party_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Create Gaming Party")
                        }
                    }
                }
            }

            // Manual Game Status Bar
            item {
                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                    Text("MY CURRENT GAME (MANUAL STATUS)", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = me.currentGame.isNullOrBlank(),
                                onClick = { onSetCurrentGame(null) },
                                label = { Text("None") }
                            )
                        }
                        items(GameCategory.entries) { category ->
                            val isSelected = me.currentGame.equals(category.label, ignoreCase = true)
                            val accent = gameAccentColor(category.label)
                            FilterChip(
                                selected = isSelected,
                                onClick = { onSetCurrentGame(category) },
                                label = { Text(category.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = accent.copy(alpha = 0.25f),
                                    selectedLabelColor = accent
                                ),
                                modifier = Modifier.testTag("set_game_${category.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            // Category Filter
            item {
                SectionHeader(
                    title = "Active Squad Parties",
                    subtitle = "${filteredParties.size} open lobbies"
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedFilter == null,
                            onClick = { selectedFilter = null },
                            label = { Text("All Games") }
                        )
                    }
                    items(GameCategory.entries) { category ->
                        FilterChip(
                            selected = selectedFilter == category,
                            onClick = { selectedFilter = if (selectedFilter == category) null else category },
                            label = { Text(category.label) }
                        )
                    }
                }
            }

            when (partiesState) {
                is UiState.Loading -> item {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = NeonPurple)
                    }
                }
                is UiState.Error -> item { ErrorBanner(partiesState.message) }
                is UiState.Success -> {
                    if (filteredParties.isEmpty()) {
                        item {
                            EmptySquadState(
                                icon = Icons.Default.SportsEsports,
                                title = "No Open Parties Yet",
                                subtitle = "Create a party for Minecraft, GTA V, BGMI, Free Fire, or any custom game.",
                                actionLabel = "Create Party",
                                onAction = { showCreatePartyDialog = true }
                            )
                        }
                    } else {
                        items(filteredParties, key = { it.id }) { party ->
                            val accent = gameAccentColor(party.game)
                            val inParty = me.uid in party.memberUids
                            val isFull = party.memberUids.size >= party.maxPlayers
                            GlassCard(
                                modifier = Modifier.fillMaxWidth().testTag("gaming_party_card_${party.id}"),
                                glowAccent = accent,
                                onClick = { if (inParty) onSelectParty(party.id) }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            NeonPill(party.game, accent = accent, icon = Icons.Default.SportsEsports)
                                            NeonPill(
                                                text = "${party.memberUids.size}/${party.maxPlayers} SLOTS",
                                                accent = if (isFull) AwayAmber else OnlineGreen
                                            )
                                        }
                                        Text(party.title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                        Text(
                                            text = "Leader: ${party.leaderName} · ${party.readyUids.size} ready · ${party.status}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                        if (!party.notes.isNullOrBlank()) {
                                            Text(party.notes, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Button(
                                        onClick = {
                                            if (inParty) onSelectParty(party.id)
                                            else onJoinParty(party)
                                        },
                                        enabled = inParty || !isFull,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (inParty) ElectricBlue else NeonPurple,
                                            contentColor = if (inParty) ObsidianBg else Color.White
                                        ),
                                        modifier = Modifier.testTag("join_party_${party.id}")
                                    ) {
                                        Text(if (inParty) "Enter" else if (isFull) "Full" else "Join")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreatePartyDialog) {
        CreateGamingPartyDialog(
            onDismiss = { showCreatePartyDialog = false },
            onCreate = { title, game, slots, notes ->
                showCreatePartyDialog = false
                onCreateParty(title, game, slots, notes)
            }
        )
    }
}

@Composable
private fun GamingPartyRoomScreen(
    me: SquadMember,
    party: GamingParty,
    members: List<SquadMember>,
    linkedVoiceRoom: VoiceRoom?,
    onBack: () -> Unit,
    onToggleReady: () -> Unit,
    onUpdateStatus: (String) -> Unit,
    onLeave: () -> Unit,
    onDisband: () -> Unit,
    onInviteMember: (SquadMember) -> Unit,
    onOpenVoiceRoom: (VoiceRoom) -> Unit
) {
    val accent = gameAccentColor(party.game)
    val isLeader = party.leaderUid == me.uid
    val isReady = me.uid in party.readyUids
    var showInviteDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 900.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("party_room_back_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                        }
                        Column {
                            Text(party.title, style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                            Text("${party.game} Party Room", style = MaterialTheme.typography.labelMedium, color = accent)
                        }
                    }
                    OutlinedButton(
                        onClick = { showInviteDialog = true },
                        border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.6f)),
                        modifier = Modifier.testTag("party_invite_member_button")
                    ) {
                        Icon(Icons.Default.PersonAdd, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Invite", color = ElectricBlue)
                    }
                }
            }

            // Status & Linked Party Voice Room Card
            item {
                GlassCard(modifier = Modifier.fillMaxWidth(), glowAccent = accent) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                NeonPill(party.game, accent = accent, icon = Icons.Default.SportsEsports)
                                NeonPill(party.status, accent = if (party.status == "IN_GAME") OnlineGreen else ElectricBlue)
                            }
                            Text(
                                text = "${party.readyUids.size} of ${party.memberUids.size} squad members ready",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                        Button(
                            onClick = onToggleReady,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isReady) OnlineGreen else NeonPurple,
                                contentColor = if (isReady) ObsidianBg else Color.White
                            ),
                            modifier = Modifier.height(48.dp).testTag("party_ready_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (isReady) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isReady) "Ready ✓" else "Mark Ready")
                        }
                    }

                    if (!party.notes.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Party Notes: ${party.notes}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }

                    if (linkedVoiceRoom != null) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(ElevatedCharcoal)
                                .clickable { onOpenVoiceRoom(linkedVoiceRoom) }
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Default.HeadsetMic, contentDescription = null, tint = ElectricBlue)
                                Column {
                                    Text("Private Party Voice Room", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    Text("${linkedVoiceRoom.participantUids.size} connected · Tap to open comms", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                            }
                            NeonPill("OPEN", accent = ElectricBlue)
                        }
                    }
                }
            }

            // Party Roster
            item {
                SectionHeader(
                    title = "Party Roster (${party.memberUids.size}/${party.maxPlayers})",
                    subtitle = "Live ready check for PC & mobile players"
                )
            }
            items(party.memberUids) { uid ->
                val member = members.firstOrNull { it.uid == uid }
                val memberReady = uid in party.readyUids
                val memberIsLeader = uid == party.leaderUid
                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MemberAvatar(
                            displayName = member?.displayName ?: member?.username ?: "Player",
                            avatarUrl = member?.avatarUrl,
                            status = member?.resolvedStatus ?: OnlineStatus.GAMING,
                            size = 42.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = member?.displayName?.ifBlank { member.username } ?: "Squad Player",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                if (memberIsLeader) {
                                    Icon(Icons.Default.Star, contentDescription = "Party Leader", tint = AwayAmber, modifier = Modifier.size(16.dp))
                                }
                            }
                            Text(
                                text = if (memberIsLeader) "Party Leader" else "Squad Member",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        NeonPill(
                            text = if (memberReady) "READY" else "NOT READY",
                            accent = if (memberReady) OnlineGreen else AwayAmber
                        )
                    }
                }
            }

            // Leader / Leave Controls
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isLeader || me.adminFlag) {
                        val nextStatus = if (party.status == "IN_GAME") "OPEN" else "IN_GAME"
                        Button(
                            onClick = { onUpdateStatus(nextStatus) },
                            modifier = Modifier.weight(1f).height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = ObsidianBg)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (party.status == "IN_GAME") "Back to Lobby" else "Launch Match")
                        }
                        Button(
                            onClick = onDisband,
                            modifier = Modifier.height(48.dp).testTag("party_disband_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Disband Party")
                        }
                    } else {
                        OutlinedButton(
                            onClick = onLeave,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("party_leave_button"),
                            border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.6f))
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = DangerRed)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Leave Party", color = DangerRed)
                        }
                    }
                }
            }
        }
    }

    if (showInviteDialog) {
        val invitees = members.filter { it.uid != me.uid && it.uid !in party.memberUids }
        AlertDialog(
            onDismissRequest = { showInviteDialog = false },
            containerColor = CharcoalSurface,
            title = { Text("Invite Squad to Party", color = TextPrimary) },
            text = {
                if (invitees.isEmpty()) {
                    Text("Everyone in the squad is already in this party.", color = TextSecondary)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        invitees.forEach { member ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ElevatedCharcoal)
                                    .clickable {
                                        onInviteMember(member)
                                        showInviteDialog = false
                                    }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MemberAvatar(member.displayName.ifBlank { member.username }, member.avatarUrl, member.resolvedStatus, size = 34.dp)
                                Text(member.displayName.ifBlank { member.username }, color = TextPrimary, modifier = Modifier.weight(1f))
                                Text("Send Invite", color = ElectricBlue, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showInviteDialog = false }) { Text("Close", color = TextSecondary) } }
        )
    }
}

@Composable
private fun CreateGamingPartyDialog(
    onDismiss: () -> Unit,
    onCreate: (String, GameCategory, Long, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var selectedGame by remember { mutableStateOf(GameCategory.BGMI) }
    var maxPlayers by remember { mutableLongStateOf(4L) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CharcoalSurface,
        title = { Text("Create Gaming Party", color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(60) },
                    label = { Text("Party Name") },
                    placeholder = { Text("Erangel Rush / GTA Heist") },
                    singleLine = true,
                    colors = squadTextFieldColors()
                )
                Text("Game Category", style = MaterialTheme.typography.labelLarge, color = ElectricBlue)
                GameCategory.entries.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        pair.forEach { game ->
                            FilterChip(
                                selected = selectedGame == game,
                                onClick = { selectedGame = game },
                                label = { Text(game.label) }
                            )
                        }
                    }
                }
                Text("Squad Size: $maxPlayers players", style = MaterialTheme.typography.labelLarge, color = ElectricBlue)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(2L, 4L, 6L, 8L).forEach { slots ->
                        FilterChip(
                            selected = maxPlayers == slots,
                            onClick = { maxPlayers = slots },
                            label = { Text("$slots") }
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(200) },
                    label = { Text("Room Code / Notes (Optional)") },
                    maxLines = 2,
                    colors = squadTextFieldColors()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (title.trim().length >= 2) onCreate(title.trim(), selectedGame, maxPlayers, notes.trim()) },
                enabled = title.trim().length >= 2,
                colors = ButtonDefaults.buttonColors(containerColor = NeonPurple)
            ) {
                Text("Launch Party")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}
