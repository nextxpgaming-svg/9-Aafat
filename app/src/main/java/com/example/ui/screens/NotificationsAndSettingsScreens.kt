package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.HeadsetMic
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.NotificationPreferences
import com.example.data.SquadMember
import com.example.data.SquadNotification
import com.example.data.UiState
import com.example.ui.components.EmptySquadState
import com.example.ui.components.ErrorBanner
import com.example.ui.components.GlassCard
import com.example.ui.components.MemberAvatar
import com.example.ui.components.NeonPill
import com.example.ui.components.SectionHeader
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.DangerRed
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.OnlineGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun NotificationsScreen(
    notificationsState: UiState<List<SquadNotification>>,
    onMarkSeen: (String) -> Unit,
    onMarkAllSeen: (List<SquadNotification>) -> Unit,
    onOpenPartyInvite: (String) -> Unit,
    onOpenCallInvite: (String) -> Unit
) {
    val list = (notificationsState as? UiState.Success)?.data.orEmpty()
    val unreadCount = list.count { !it.seen }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 880.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionHeader(
                    title = "Squad Notifications",
                    subtitle = if (unreadCount > 0) "$unreadCount unread alerts" else "All caught up",
                    actionLabel = if (unreadCount > 0) "Mark All Read" else null,
                    onActionClick = if (unreadCount > 0) {
                        { onMarkAllSeen(list) }
                    } else null
                )
            }

            when (notificationsState) {
                is UiState.Loading -> item {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = NeonPurple)
                    }
                }
                is UiState.Error -> item { ErrorBanner(notificationsState.message) }
                is UiState.Success -> {
                    if (list.isEmpty()) {
                        item {
                            EmptySquadState(
                                icon = Icons.Default.NotificationsNone,
                                title = "No Notifications Yet",
                                subtitle = "Party invites, voice room calls, and admin approvals will appear here in real time."
                            )
                        }
                    } else {
                        items(list, key = { it.id.ifBlank { it.hashCode().toString() } }) { notif ->
                            val accent = when (notif.type) {
                                "PARTY_INVITE" -> NeonPurple
                                "CALL_INVITE" -> ElectricBlue
                                "MEMBER_APPROVED" -> OnlineGreen
                                else -> ElectricBlue
                            }
                            val icon = when (notif.type) {
                                "PARTY_INVITE" -> Icons.Default.SportsEsports
                                "CALL_INVITE" -> Icons.Default.HeadsetMic
                                "MEMBER_APPROVED" -> Icons.Default.CheckCircle
                                else -> Icons.Default.Campaign
                            }
                            GlassCard(
                                modifier = Modifier.fillMaxWidth().testTag("notification_card_${notif.id}"),
                                glowAccent = if (!notif.seen) accent else null,
                                onClick = {
                                    if (!notif.seen) onMarkSeen(notif.id)
                                    if (notif.type == "PARTY_INVITE" && !notif.targetId.isNullOrBlank()) {
                                        onOpenPartyInvite(notif.targetId)
                                    } else if (notif.type == "CALL_INVITE" && !notif.targetId.isNullOrBlank()) {
                                        onOpenCallInvite(notif.targetId)
                                    }
                                }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(notif.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                            Text(formatRelativeTime(notif.createdAt), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                        }
                                        Text(notif.body, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                        if (notif.type == "PARTY_INVITE" && !notif.targetId.isNullOrBlank()) {
                                            NeonPill("TAP TO OPEN PARTY", accent = NeonPurple)
                                        } else if (notif.type == "CALL_INVITE" && !notif.targetId.isNullOrBlank()) {
                                            NeonPill("TAP TO OPEN VOICE ROOM", accent = ElectricBlue)
                                        }
                                    }
                                    if (notif.seen) {
                                        Icon(Icons.Default.DoneAll, contentDescription = "Seen", tint = TextMuted, modifier = Modifier.size(16.dp))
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

@Composable
fun SettingsScreen(
    me: SquadMember,
    email: String?,
    prefs: NotificationPreferences,
    isBusy: Boolean,
    onSaveProfile: (username: String, displayName: String, bio: String, activity: String) -> Unit,
    onTogglePref: (String, Boolean) -> Unit,
    onOpenAdmin: () -> Unit,
    onSignOut: () -> Unit
) {
    var username by remember(me.username) { mutableStateOf(me.username) }
    var displayName by remember(me.displayName) { mutableStateOf(me.displayName) }
    var bio by remember(me.bio) { mutableStateOf(me.bio.orEmpty()) }
    var activity by remember(me.currentActivity) { mutableStateOf(me.currentActivity.orEmpty()) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 860.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                SectionHeader(
                    title = "Profile & Settings",
                    subtitle = "Manage your 9 Aafat squad identity"
                )
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth(), glowAccent = NeonPurple) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        MemberAvatar(
                            displayName = me.displayName.ifBlank { me.username },
                            avatarUrl = me.avatarUrl,
                            status = me.resolvedStatus,
                            size = 64.dp
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(me.displayName.ifBlank { me.username }, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                            Text("@${me.username}", style = MaterialTheme.typography.labelMedium, color = ElectricBlue)
                            if (!email.isNullOrBlank()) {
                                Text(email, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                            }
                        }
                        if (me.adminFlag) {
                            NeonPill("ADMIN", accent = NeonPurple, icon = Icons.Default.Shield)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it.replace(" ", "_").take(24) },
                        label = { Text("Squad Username") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("settings_username_input"),
                        colors = squadTextFieldColors()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it.take(40) },
                        label = { Text("Display Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("settings_displayname_input"),
                        colors = squadTextFieldColors()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = activity,
                        onValueChange = { activity = it.take(80) },
                        label = { Text("Current Activity") },
                        placeholder = { Text("Grinding ranked / Chilling on Discord") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = squadTextFieldColors()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = bio,
                        onValueChange = { bio = it.take(200) },
                        label = { Text("Custom Bio") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                        colors = squadTextFieldColors()
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = { onSaveProfile(username, displayName, bio, activity) },
                        enabled = !isBusy && username.trim().length >= 3 && displayName.trim().isNotBlank(),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_save_profile_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonPurple)
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save Profile")
                    }
                }
            }

            if (me.adminFlag) {
                item {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        glowAccent = ElectricBlue,
                        onClick = onOpenAdmin
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Icon(Icons.Default.Shield, contentDescription = null, tint = NeonPurple)
                                Column {
                                    Text("Admin Command Center", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text("Approve members, manage invite codes & announcements", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                            }
                            NeonPill("OPEN", accent = ElectricBlue)
                        }
                    }
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("NOTIFICATION PREFERENCES", style = MaterialTheme.typography.labelMedium, color = ElectricBlue)
                    Spacer(modifier = Modifier.height(10.dp))
                    SettingSwitchRow("Squad & DM Message Alerts", prefs.messageAlerts) { onTogglePref("messages", it) }
                    SettingSwitchRow("Incoming Voice / Video Call Invites", prefs.callAlerts) { onTogglePref("calls", it) }
                    SettingSwitchRow("Gaming Party Invitations", prefs.partyInvites) { onTogglePref("parties", it) }
                    SettingSwitchRow("Friend Gaming Activity", prefs.friendActivity) { onTogglePref("activity", it) }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "In-app real-time notifications are active via Firestore. To deliver background push alerts when the app is closed, enable Firebase Cloud Messaging (FCM) in the Firebase Console.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
            }

            item {
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("settings_sign_out_button"),
                    border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.65f))
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = DangerRed)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sign Out of 9 Aafat", color = DangerRed)
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = NeonPurple)
        )
    }
}
