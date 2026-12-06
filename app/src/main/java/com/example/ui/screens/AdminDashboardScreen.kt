package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.data.MembershipStatus
import com.example.data.SquadAnnouncement
import com.example.data.SquadInvite
import com.example.data.SquadMember
import com.example.data.UiState
import com.example.data.VoiceRoom
import com.example.ui.components.EmptySquadState
import com.example.ui.components.GlassCard
import com.example.ui.components.MemberAvatar
import com.example.ui.components.NeonPill
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AwayAmber
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.DangerRed
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.OnlineGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun AdminDashboardScreen(
    me: SquadMember,
    allMembersState: UiState<List<SquadMember>>,
    invitesState: UiState<List<SquadInvite>>,
    announcementsState: UiState<List<SquadAnnouncement>>,
    voiceRooms: List<VoiceRoom>,
    onBack: () -> Unit,
    onApproveMember: (SquadMember) -> Unit,
    onRejectOrRemove: (SquadMember, MembershipStatus) -> Unit,
    onToggleAdminRole: (SquadMember) -> Unit,
    onGenerateInvite: (Long, String) -> Unit,
    onToggleInviteActive: (SquadInvite) -> Unit,
    onDeleteInvite: (String) -> Unit,
    onPostAnnouncement: (String, String) -> Unit,
    onDeleteAnnouncement: (String) -> Unit,
    onCloseVoiceRoom: (String) -> Unit,
    onCopyToast: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    val clipboard = LocalClipboardManager.current
    val allMembers = (allMembersState as? UiState.Success)?.data.orEmpty()
    val invites = (invitesState as? UiState.Success)?.data.orEmpty()
    val announcements = (announcementsState as? UiState.Success)?.data.orEmpty()

    val pendingMembers = allMembers.filter { it.resolvedMembership == MembershipStatus.PENDING }
    val approvedMembers = allMembers.filter { it.resolvedMembership == MembershipStatus.APPROVED }

    var showInviteDialog by remember { mutableStateOf(false) }
    var showAnnouncementDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 920.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                    Column {
                        Text("9 Aafat Admin Command", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                        Text("Backend-enforced RBAC & private squad controls", style = MaterialTheme.typography.labelSmall, color = NeonPurple)
                    }
                }
            }

            // Activity Summary
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AdminStatTile("APPROVED", "${approvedMembers.size}", OnlineGreen, Modifier.weight(1f))
                    AdminStatTile("PENDING", "${pendingMembers.size}", AwayAmber, Modifier.weight(1f))
                    AdminStatTile("INVITES", "${invites.count { it.active }}", ElectricBlue, Modifier.weight(1f))
                    AdminStatTile("ROOMS", "${voiceRooms.size}", NeonPurple, Modifier.weight(1f))
                }
            }

            // 1. Pending Approvals Queue
            item {
                SectionHeader(
                    title = "Pending Member Approvals (${pendingMembers.size})",
                    subtitle = "Approve or reject invite-code applicants"
                )
            }
            if (pendingMembers.isEmpty()) {
                item {
                    EmptySquadState(
                        icon = Icons.Default.Shield,
                        title = "No Pending Requests",
                        subtitle = "Generate an invite code below and share it with your squad friends."
                    )
                }
            } else {
                items(pendingMembers, key = { it.uid }) { applicant ->
                    GlassCard(modifier = Modifier.fillMaxWidth(), glowAccent = AwayAmber) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            MemberAvatar(applicant.displayName.ifBlank { applicant.username }, applicant.avatarUrl, size = 44.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(applicant.displayName.ifBlank { applicant.username }, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text("@${applicant.username} · Code: ${applicant.inviteCodeUsed ?: "-"}", style = MaterialTheme.typography.labelSmall, color = AwayAmber)
                            }
                            IconButton(
                                onClick = { onApproveMember(applicant) },
                                modifier = Modifier.testTag("admin_approve_${applicant.uid}")
                            ) {
                                Icon(Icons.Default.Check, contentDescription = "Approve", tint = OnlineGreen)
                            }
                            IconButton(
                                onClick = { onRejectOrRemove(applicant, MembershipStatus.REJECTED) },
                                modifier = Modifier.testTag("admin_reject_${applicant.uid}")
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Reject", tint = DangerRed)
                            }
                        }
                    }
                }
            }

            // 2. Invite Codes Manager
            item {
                SectionHeader(
                    title = "Squad Invite Codes",
                    subtitle = "Only users with an active code can apply",
                    actionLabel = "+ Generate Code",
                    onActionClick = { showInviteDialog = true }
                )
            }
            if (invites.isEmpty()) {
                item {
                    EmptySquadState(
                        icon = Icons.Default.Key,
                        title = "No Invite Codes Created",
                        subtitle = "Create a private invite code to onboard the 9 Aafat squad.",
                        actionLabel = "Generate Invite Code",
                        onAction = { showInviteDialog = true }
                    )
                }
            } else {
                items(invites, key = { it.code }) { invite ->
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        glowAccent = if (invite.active) ElectricBlue else null
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(invite.code, style = MaterialTheme.typography.titleMedium, color = ElectricBlue)
                                    NeonPill(
                                        text = if (invite.active) "ACTIVE" else "PAUSED",
                                        accent = if (invite.active) OnlineGreen else TextMuted
                                    )
                                }
                                Text(
                                    text = "Uses: ${invite.usesCount}/${invite.maxUses}" + (invite.note?.let { " · $it" } ?: ""),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Row {
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(invite.code))
                                        onCopyToast("Copied ${invite.code}")
                                    },
                                    modifier = Modifier.testTag("copy_invite_${invite.code}")
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy code", tint = ElectricBlue)
                                }
                                TextButton(onClick = { onToggleInviteActive(invite) }) {
                                    Text(if (invite.active) "Pause" else "Enable", color = AwayAmber)
                                }
                                IconButton(onClick = { onDeleteInvite(invite.code) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete invite", tint = DangerRed)
                                }
                            }
                        }
                    }
                }
            }

            // 3. Squad Announcements Manager
            item {
                SectionHeader(
                    title = "Squad Announcements",
                    subtitle = "Pinned to the Main Dashboard",
                    actionLabel = "+ Post",
                    onActionClick = { showAnnouncementDialog = true }
                )
            }
            if (announcements.isEmpty()) {
                item {
                    OutlinedButton(
                        onClick = { showAnnouncementDialog = true },
                        modifier = Modifier.fillMaxWidth().testTag("admin_post_announcement_button"),
                        border = BorderStroke(1.dp, BorderHairline)
                    ) {
                        Icon(Icons.Default.Campaign, contentDescription = null, tint = NeonPurple)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Publish Squad Announcement", color = TextPrimary)
                    }
                }
            } else {
                items(announcements, key = { it.id }) { ann ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ann.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(ann.body, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            IconButton(onClick = { onDeleteAnnouncement(ann.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete announcement", tint = DangerRed)
                            }
                        }
                    }
                }
            }

            // 4. Squad Roster & Permissions
            item {
                SectionHeader(
                    title = "Squad Roster & Roles",
                    subtitle = "Assign admins or revoke membership"
                )
            }
            items(approvedMembers, key = { it.uid }) { member ->
                val isSelf = member.uid == me.uid
                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MemberAvatar(member.displayName.ifBlank { member.username }, member.avatarUrl, member.resolvedStatus, size = 40.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(member.displayName.ifBlank { member.username }, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text("@${member.username} · ${member.role}", style = MaterialTheme.typography.labelSmall, color = if (member.adminFlag) NeonPurple else TextSecondary)
                        }
                        if (!isSelf) {
                            TextButton(onClick = { onToggleAdminRole(member) }) {
                                Text(if (member.adminFlag) "Demote" else "Make Admin", color = ElectricBlue)
                            }
                            IconButton(onClick = { onRejectOrRemove(member, MembershipStatus.REMOVED) }) {
                                Icon(Icons.Default.PersonRemove, contentDescription = "Remove member", tint = DangerRed)
                            }
                        } else {
                            NeonPill("YOU", accent = NeonPurple)
                        }
                    }
                }
            }

            // 5. Voice Rooms Moderation
            if (voiceRooms.isNotEmpty()) {
                item {
                    SectionHeader(title = "Voice Room Controls", subtitle = "Close active rooms")
                }
                items(voiceRooms, key = { it.id }) { room ->
                    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(room.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text("${room.roomType} · ${room.participantUids.size} active", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                            TextButton(onClick = { onCloseVoiceRoom(room.id) }) {
                                Text("Close Room", color = DangerRed)
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showInviteDialog) {
        var maxUsesText by remember { mutableStateOf("5") }
        var note by remember { mutableStateOf("Squad Batch") }
        AlertDialog(
            onDismissRequest = { showInviteDialog = false },
            containerColor = CharcoalSurface,
            title = { Text("Generate Squad Invite Code", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = maxUsesText,
                        onValueChange = { maxUsesText = it.filter { c -> c.isDigit() }.take(3) },
                        label = { Text("Max Uses (1–100)") },
                        singleLine = true,
                        colors = squadTextFieldColors()
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it.take(100) },
                        label = { Text("Note (Optional)") },
                        singleLine = true,
                        colors = squadTextFieldColors()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val uses = maxUsesText.toLongOrNull()?.coerceIn(1L, 100L) ?: 5L
                        onGenerateInvite(uses, note)
                        showInviteDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonPurple)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Generate")
                }
            },
            dismissButton = { TextButton(onClick = { showInviteDialog = false }) { Text("Cancel", color = TextSecondary) } }
        )
    }

    if (showAnnouncementDialog) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAnnouncementDialog = false },
            containerColor = CharcoalSurface,
            title = { Text("Post Squad Announcement", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it.take(80) },
                        label = { Text("Title") },
                        singleLine = true,
                        colors = squadTextFieldColors()
                    )
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it.take(500) },
                        label = { Text("Announcement Message") },
                        maxLines = 4,
                        colors = squadTextFieldColors()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank() && body.isNotBlank()) {
                            onPostAnnouncement(title.trim(), body.trim())
                            showAnnouncementDialog = false
                        }
                    },
                    enabled = title.isNotBlank() && body.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonPurple)
                ) { Text("Publish") }
            },
            dismissButton = { TextButton(onClick = { showAnnouncementDialog = false }) { Text("Cancel", color = TextSecondary) } }
        )
    }
}

@Composable
private fun AdminStatTile(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier,
        glowAccent = accent,
        contentPadding = PaddingValues(10.dp)
    ) {
        Text(value, style = MaterialTheme.typography.headlineSmall, color = accent)
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}
