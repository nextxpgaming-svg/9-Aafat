package com.example.ui.screens

import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ChatChannelMeta
import com.example.data.ChatMessage
import com.example.data.DmMessage
import com.example.data.DmThread
import com.example.data.SquadMember
import com.example.data.UiState
import com.example.ui.components.EmptySquadState
import com.example.ui.components.ErrorBanner
import com.example.ui.components.MemberAvatar
import com.example.ui.components.formatClockTime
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

private val QUICK_REACTIONS = listOf("🔥", "💀", "👑", "😂", "⚡", "🎮")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatHubScreen(
    me: SquadMember,
    members: List<SquadMember>,
    groupMessagesState: UiState<List<ChatMessage>>,
    typingMeta: ChatChannelMeta?,
    chatPageSize: Long,
    dmThreadsState: UiState<List<DmThread>>,
    activeDmThreadId: String?,
    activeDmMessagesState: UiState<List<DmMessage>>,
    initialTab: Int,
    onLoadOlderGroup: () -> Unit,
    onSetTyping: (Boolean) -> Unit,
    onSendGroupMessage: (String, ChatMessage?, String?, String?) -> Unit,
    onEditGroupMessage: (String, String) -> Unit,
    onToggleReaction: (ChatMessage, String) -> Unit,
    onTogglePin: (ChatMessage) -> Unit,
    onMarkGroupRead: (List<ChatMessage>) -> Unit,
    onDeleteGroupMessage: (String) -> Unit,
    onSelectDmThread: (String?) -> Unit,
    onStartDmWithMember: (SquadMember) -> Unit,
    onSendDmMessage: (DmThread, String, DmMessage?) -> Unit,
    onDeleteDmMessage: (String, String) -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }

    LaunchedEffect(activeDmThreadId) {
        if (!activeDmThreadId.isNullOrBlank()) {
            selectedTab = 1
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = CharcoalSurface,
            contentColor = ElectricBlue,
            indicator = { tabPositions ->
                if (selectedTab < tabPositions.size) {
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = NeonPurple
                    )
                }
            }
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("9 Aafat Squad Chat") },
                modifier = Modifier.testTag("chat_tab_group")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Direct Messages") },
                modifier = Modifier.testTag("chat_tab_dms")
            )
        }

        if (selectedTab == 0) {
            GroupChatPane(
                me = me,
                messagesState = groupMessagesState,
                typingMeta = typingMeta,
                chatPageSize = chatPageSize,
                onLoadOlder = onLoadOlderGroup,
                onSetTyping = onSetTyping,
                onSend = onSendGroupMessage,
                onEdit = onEditGroupMessage,
                onReact = onToggleReaction,
                onPin = onTogglePin,
                onMarkRead = onMarkGroupRead,
                onDelete = onDeleteGroupMessage
            )
        } else {
            DirectMessagesPane(
                me = me,
                members = members,
                threadsState = dmThreadsState,
                activeThreadId = activeDmThreadId,
                activeMessagesState = activeDmMessagesState,
                onSelectThread = onSelectDmThread,
                onStartDmWithMember = onStartDmWithMember,
                onSendDm = onSendDmMessage,
                onDeleteDm = onDeleteDmMessage
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GroupChatPane(
    me: SquadMember,
    messagesState: UiState<List<ChatMessage>>,
    typingMeta: ChatChannelMeta?,
    chatPageSize: Long,
    onLoadOlder: () -> Unit,
    onSetTyping: (Boolean) -> Unit,
    onSend: (String, ChatMessage?, String?, String?) -> Unit,
    onEdit: (String, String) -> Unit,
    onReact: (ChatMessage, String) -> Unit,
    onPin: (ChatMessage) -> Unit,
    onMarkRead: (List<ChatMessage>) -> Unit,
    onDelete: (String) -> Unit
) {
    val context = LocalContext.current
    var draft by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }
    var showSearch by remember { mutableStateOf(false) }
    var replyingTo by remember { mutableStateOf<ChatMessage?>(null) }
    var selectedMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var editingMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var pendingAttachment by remember { mutableStateOf<Pair<String, String>?>(null) }
    val listState = rememberLazyListState()

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val mime = context.contentResolver.getType(uri) ?: ""
            val type = if (mime.startsWith("video")) "VIDEO" else "IMAGE"
            val name = runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) c.getString(0) else null
                }
            }.getOrNull() ?: "shared_${type.lowercase()}"
            pendingAttachment = name to type
        }
    }

    val allMessages = (messagesState as? UiState.Success)?.data.orEmpty()
    val filteredMessages = remember(allMessages, searchQuery) {
        if (searchQuery.isBlank()) allMessages
        else allMessages.filter {
            it.text.contains(searchQuery, ignoreCase = true) ||
                it.senderName.contains(searchQuery, ignoreCase = true)
        }
    }
    val pinnedMessages = remember(allMessages) { allMessages.filter { it.pinned } }

    LaunchedEffect(allMessages.size) {
        if (allMessages.isNotEmpty()) {
            onMarkRead(allMessages)
            if (searchQuery.isBlank()) {
                listState.animateScrollToItem(allMessages.lastIndex)
            }
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 880.dp)
                .fillMaxSize()
        ) {
            // Top bar: Search + Pinned summary
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ObsidianDeep)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (showSearch) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search squad messages...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("chat_search_input"),
                        colors = squadTextFieldColors(),
                        trailingIcon = {
                            IconButton(onClick = { searchQuery = ""; showSearch = false }) {
                                Icon(Icons.Default.Close, contentDescription = "Close search")
                            }
                        }
                    )
                } else {
                    Text(
                        text = "# 9-aafat-general · ${allMessages.size} loaded",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    IconButton(
                        onClick = { showSearch = true },
                        modifier = Modifier.testTag("chat_search_button")
                    ) {
                        Icon(Icons.Default.Search, contentDescription = "Search messages", tint = ElectricBlue)
                    }
                }
            }

            // Pinned message strip
            if (pinnedMessages.isNotEmpty()) {
                val latestPin = pinnedMessages.last()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(VioletContainer.copy(alpha = 0.7f))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.PushPin, contentDescription = null, tint = NeonPurple, modifier = Modifier.size(16.dp))
                    Text(
                        text = "Pinned (${latestPin.senderName}): ${latestPin.text}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Messages feed
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (messagesState) {
                    is UiState.Loading -> {
                        CircularProgressIndicator(
                            modifier = Modifier.align(Alignment.Center),
                            color = NeonPurple
                        )
                    }
                    is UiState.Error -> {
                        Box(modifier = Modifier.padding(16.dp)) {
                            ErrorBanner(messagesState.message)
                        }
                    }
                    is UiState.Success -> {
                        if (filteredMessages.isEmpty()) {
                            Box(modifier = Modifier.padding(20.dp).align(Alignment.Center)) {
                                EmptySquadState(
                                    icon = Icons.Default.Forum,
                                    title = if (searchQuery.isNotBlank()) "No Matching Messages" else "Start the Chaos",
                                    subtitle = if (searchQuery.isNotBlank()) {
                                        "Try another keyword or clear your search filter."
                                    } else {
                                        "Messages sent here sync across the entire 9 Aafat squad in real time."
                                    }
                                )
                            }
                        } else {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (allMessages.size >= chatPageSize) {
                                    item {
                                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                            OutlinedButton(
                                                onClick = onLoadOlder,
                                                border = BorderStroke(1.dp, BorderHairline),
                                                modifier = Modifier.testTag("load_older_messages_button")
                                            ) {
                                                Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Load Older Messages")
                                            }
                                        }
                                    }
                                }
                                items(filteredMessages, key = { it.id.ifBlank { it.hashCode().toString() } }) { message ->
                                    GroupMessageBubble(
                                        message = message,
                                        isMine = message.senderUid == me.uid,
                                        onClick = { selectedMessage = message },
                                        onReactionClick = { emoji -> onReact(message, emoji) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Live typing indicator
            if (typingMeta != null && !typingMeta.typingUid.isNullOrBlank() && typingMeta.typingUid != me.uid) {
                Text(
                    text = "${typingMeta.typingName ?: "Someone"} is typing...",
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricBlue,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            // Reply preview or attachment chip
            if (replyingTo != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CardHighlight)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.AutoMirrored.Filled.Reply, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Replying to ${replyingTo!!.senderName}: ${replyingTo!!.text}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { replyingTo = null }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Cancel reply", modifier = Modifier.size(16.dp))
                    }
                }
            }

            if (pendingAttachment != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ElevatedCharcoal)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Image, contentDescription = null, tint = NeonPurple, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Attached ${pendingAttachment!!.second}: ${pendingAttachment!!.first} (enable Firebase Storage for full media upload)",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { pendingAttachment = null }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Remove attachment", modifier = Modifier.size(16.dp))
                    }
                }
            }

            // Message composer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CharcoalSurface)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = {
                        mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                    },
                    modifier = Modifier.testTag("chat_attach_media_button")
                ) {
                    Icon(Icons.Default.AttachFile, contentDescription = "Attach media", tint = ElectricBlue)
                }

                OutlinedTextField(
                    value = draft,
                    onValueChange = {
                        draft = it.take(1500)
                        onSetTyping(it.isNotBlank())
                    },
                    placeholder = { Text("Message 9 Aafat...") },
                    maxLines = 4,
                    modifier = Modifier.weight(1f).testTag("chat_message_input"),
                    colors = squadTextFieldColors()
                )

                IconButton(
                    onClick = {
                        val content = draft.trim().ifBlank {
                            pendingAttachment?.let { "[Shared ${it.second}: ${it.first}]" } ?: ""
                        }
                        if (content.isNotBlank()) {
                            onSend(content, replyingTo, pendingAttachment?.first, pendingAttachment?.second)
                            draft = ""
                            replyingTo = null
                            pendingAttachment = null
                        }
                    },
                    enabled = draft.isNotBlank() || pendingAttachment != null,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (draft.isNotBlank() || pendingAttachment != null) NeonPurple else CardHighlight)
                        .testTag("chat_send_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = Color.White)
                }
            }
        }
    }

    // Message Action Sheet
    if (selectedMessage != null) {
        val msg = selectedMessage!!
        ModalBottomSheet(
            onDismissRequest = { selectedMessage = null },
            containerColor = CharcoalSurface
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    QUICK_REACTIONS.forEach { emoji ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CardHighlight,
                            modifier = Modifier.clickable {
                                onReact(msg, emoji)
                                selectedMessage = null
                            }
                        ) {
                            Text(emoji, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), style = MaterialTheme.typography.titleLarge)
                        }
                    }
                }
                TextButton(
                    onClick = {
                        replyingTo = msg
                        selectedMessage = null
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.AutoMirrored.Filled.Reply, contentDescription = null, tint = ElectricBlue)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Reply", color = TextPrimary, modifier = Modifier.weight(1f))
                }
                TextButton(
                    onClick = {
                        onPin(msg)
                        selectedMessage = null
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.PushPin, contentDescription = null, tint = NeonPurple)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(if (msg.pinned) "Unpin Message" else "Pin Message", color = TextPrimary, modifier = Modifier.weight(1f))
                }
                if (msg.senderUid == me.uid) {
                    TextButton(
                        onClick = {
                            editingMessage = msg
                            selectedMessage = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, tint = ElectricBlue)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Edit Message", color = TextPrimary, modifier = Modifier.weight(1f))
                    }
                }
                if (msg.senderUid == me.uid || me.adminFlag) {
                    TextButton(
                        onClick = {
                            onDelete(msg.id)
                            selectedMessage = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, tint = DangerRed)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Delete Message", color = DangerRed, modifier = Modifier.weight(1f))
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (editingMessage != null) {
        var editedText by remember(editingMessage) { mutableStateOf(editingMessage!!.text) }
        AlertDialog(
            onDismissRequest = { editingMessage = null },
            containerColor = CharcoalSurface,
            title = { Text("Edit Message", color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = editedText,
                    onValueChange = { editedText = it.take(1500) },
                    maxLines = 5,
                    colors = squadTextFieldColors()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (editedText.isNotBlank()) {
                            onEdit(editingMessage!!.id, editedText.trim())
                            editingMessage = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonPurple)
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingMessage = null }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }
}

@Composable
private fun GroupMessageBubble(
    message: ChatMessage,
    isMine: Boolean,
    onClick: () -> Unit,
    onReactionClick: (String) -> Unit
) {
    val bgColor = if (isMine) VioletContainer else ElevatedCharcoal
    val borderColor = if (message.pinned) NeonPurple else BorderHairline

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top
    ) {
        if (!isMine) {
            MemberAvatar(
                displayName = message.senderName,
                avatarUrl = message.senderAvatarUrl,
                size = 34.dp,
                showStatusDot = false
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(bgColor)
                .border(1.dp, borderColor, RoundedCornerShape(16.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = message.senderName,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isMine) ElectricBlue else NeonPurple
                )
                if (message.pinned) {
                    Icon(Icons.Default.PushPin, contentDescription = "Pinned", tint = NeonPurple, modifier = Modifier.size(12.dp))
                }
                Text(
                    text = formatClockTime(message.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                if (message.edited) {
                    Text("(edited)", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                }
            }

            if (!message.replyToPreview.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(ObsidianDeep.copy(alpha = 0.65f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${message.replyToSender ?: "Reply"}: ${message.replyToPreview}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (!message.attachmentName.isNullOrBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(ObsidianDeep.copy(alpha = 0.55f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Default.Image, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(14.dp))
                    Text(
                        text = "${message.attachmentType ?: "FILE"}: ${message.attachmentName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricBlue
                    )
                }
            }

            Text(
                text = message.text,
                style = MaterialTheme.typography.bodyLarge,
                color = TextPrimary
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                message.reactions.forEach { (emoji, users) ->
                    if (users.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = ObsidianDeep,
                            border = BorderStroke(1.dp, BorderHairline),
                            modifier = Modifier.clickable { onReactionClick(emoji) }
                        ) {
                            Text(
                                text = "$emoji ${users.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                if (isMine && message.readByUids.size > 1) {
                    Icon(Icons.Default.DoneAll, contentDescription = "Read", tint = ElectricBlue, modifier = Modifier.size(14.dp))
                    Text("${message.readByUids.size - 1}", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                }
            }
        }
    }
}
