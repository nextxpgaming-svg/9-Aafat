package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DmMessage
import com.example.data.DmThread
import com.example.data.SquadMember
import com.example.data.UiState
import com.example.ui.components.EmptySquadState
import com.example.ui.components.ErrorBanner
import com.example.ui.components.GlassCard
import com.example.ui.components.MemberAvatar
import com.example.ui.components.SectionHeader
import com.example.ui.components.formatClockTime
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.CardHighlight
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.DangerRed
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElevatedCharcoal
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletContainer

@Composable
fun DirectMessagesPane(
    me: SquadMember,
    members: List<SquadMember>,
    threadsState: UiState<List<DmThread>>,
    activeThreadId: String?,
    activeMessagesState: UiState<List<DmMessage>>,
    onSelectThread: (String?) -> Unit,
    onStartDmWithMember: (SquadMember) -> Unit,
    onSendDm: (DmThread, String, DmMessage?) -> Unit,
    onDeleteDm: (String, String) -> Unit
) {
    val threads = (threadsState as? UiState.Success)?.data.orEmpty()
    val activeThread = threads.firstOrNull { it.id == activeThreadId }
    var showNewDmDialog by remember { mutableStateOf(false) }

    if (activeThread != null) {
        BackHandler { onSelectThread(null) }
        DmThreadConversation(
            me = me,
            thread = activeThread,
            messagesState = activeMessagesState,
            onBack = { onSelectThread(null) },
            onSend = { text -> onSendDm(activeThread, text, null) },
            onDelete = { msgId -> onDeleteDm(activeThread.id, msgId) }
        )
        return
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 880.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionHeader(
                    title = "Private Conversations",
                    subtitle = "Encrypted 1:1 squad messaging",
                    actionLabel = "+ New DM",
                    onActionClick = { showNewDmDialog = true }
                )
            }

            when (threadsState) {
                is UiState.Loading -> item {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = NeonPurple)
                    }
                }
                is UiState.Error -> item { ErrorBanner(threadsState.message) }
                is UiState.Success -> {
                    if (threads.isEmpty()) {
                        item {
                            EmptySquadState(
                                icon = Icons.AutoMirrored.Filled.Chat,
                                title = "No Direct Messages Yet",
                                subtitle = "Start a private 1:1 thread with any approved 9 Aafat squad member.",
                                actionLabel = "Start a DM",
                                onAction = { showNewDmDialog = true }
                            )
                        }
                    } else {
                        items(threads, key = { it.id }) { thread ->
                            val otherName = thread.otherMemberName(me.uid)
                            val otherMember = members.firstOrNull { it.uid == thread.otherMemberUid(me.uid) }
                            GlassCard(
                                modifier = Modifier.fillMaxWidth().testTag("dm_thread_${thread.id}"),
                                onClick = { onSelectThread(thread.id) }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    MemberAvatar(
                                        displayName = otherName,
                                        avatarUrl = otherMember?.avatarUrl,
                                        status = otherMember?.resolvedStatus ?: com.example.data.OnlineStatus.OFFLINE,
                                        size = 44.dp
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(otherName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                            Text(formatRelativeTime(thread.updatedAt), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                        }
                                        Text(
                                            text = thread.lastMessageText.ifBlank { "Tap to start chatting..." },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewDmDialog) {
        val otherMembers = members.filter { it.uid != me.uid }
        AlertDialog(
            onDismissRequest = { showNewDmDialog = false },
            containerColor = CharcoalSurface,
            title = { Text("Start Private Chat", color = TextPrimary) },
            text = {
                if (otherMembers.isEmpty()) {
                    Text("No other approved squad members yet.", color = TextSecondary)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        otherMembers.forEach { member ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ElevatedCharcoal)
                                    .clickable {
                                        showNewDmDialog = false
                                        onStartDmWithMember(member)
                                    }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MemberAvatar(
                                    displayName = member.displayName.ifBlank { member.username },
                                    avatarUrl = member.avatarUrl,
                                    status = member.resolvedStatus,
                                    size = 36.dp
                                )
                                Column {
                                    Text(member.displayName.ifBlank { member.username }, color = TextPrimary, style = MaterialTheme.typography.titleSmall)
                                    Text("@${member.username}", color = ElectricBlue, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showNewDmDialog = false }) { Text("Close", color = TextSecondary) }
            }
        )
    }
}

@Composable
private fun DmThreadConversation(
    me: SquadMember,
    thread: DmThread,
    messagesState: UiState<List<DmMessage>>,
    onBack: () -> Unit,
    onSend: (String) -> Unit,
    onDelete: (String) -> Unit
) {
    var draft by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val messages = (messagesState as? UiState.Success)?.data.orEmpty()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.widthIn(max = 880.dp).fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ObsidianDeep)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("dm_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Column {
                    Text(thread.otherMemberName(me.uid), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text("Private 1:1 Thread", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (messagesState) {
                    is UiState.Loading -> CircularProgressIndicator(Modifier.align(Alignment.Center), color = NeonPurple)
                    is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorBanner(messagesState.message) }
                    is UiState.Success -> {
                        if (messages.isEmpty()) {
                            Box(Modifier.padding(24.dp).align(Alignment.Center)) {
                                EmptySquadState(
                                    icon = Icons.Default.AddComment,
                                    title = "Say Hello",
                                    subtitle = "Private messages here are only visible to you and ${thread.otherMemberName(me.uid)}."
                                )
                            }
                        } else {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(messages, key = { it.id.ifBlank { it.hashCode().toString() } }) { msg ->
                                    val isMine = msg.senderUid == me.uid
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .widthIn(max = 460.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(if (isMine) VioletContainer else ElevatedCharcoal)
                                                .border(1.dp, BorderHairline, RoundedCornerShape(16.dp))
                                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                        ) {
                                            Text(msg.text, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                                            Spacer(modifier = Modifier.height(3.dp))
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(formatClockTime(msg.createdAt), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                                if (isMine) {
                                                    Icon(
                                                        Icons.Default.Delete,
                                                        contentDescription = "Delete DM",
                                                        tint = DangerRed.copy(alpha = 0.7f),
                                                        modifier = Modifier
                                                            .size(14.dp)
                                                            .clickable { onDelete(msg.id) }
                                                    )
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

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CharcoalSurface)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it.take(1500) },
                    placeholder = { Text("Direct message...") },
                    maxLines = 4,
                    modifier = Modifier.weight(1f).testTag("dm_message_input"),
                    colors = squadTextFieldColors()
                )
                IconButton(
                    onClick = {
                        if (draft.isNotBlank()) {
                            onSend(draft.trim())
                            draft = ""
                        }
                    },
                    enabled = draft.isNotBlank(),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (draft.isNotBlank()) NeonPurple else CardHighlight)
                        .testTag("dm_send_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send DM", tint = Color.White)
                }
            }
        }
    }
}
