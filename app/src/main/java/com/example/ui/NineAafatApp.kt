package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.HeadsetMic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.HeadsetMic
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.CommsRepository
import com.example.data.OnlineStatus
import com.example.data.SquadMember
import com.example.data.SquadPreferences
import com.example.data.SquadRepository
import com.example.data.UiState
import com.example.data.observeNetworkOnline
import com.example.data.performSquadSignOut
import com.example.ui.components.ErrorBanner
import com.example.ui.components.MemberProfileSheet
import com.example.ui.components.OfflineBanner
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.ChatHubScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.GamingHubScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.MembershipStatusGateScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.PrivateRegistrationScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VoiceRoomsScreen
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.VioletContainer
import com.example.viewmodel.GateState
import com.example.viewmodel.SquadViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class AppDestination(
    val routeId: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DASHBOARD("dashboard", "Hub", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    CHAT("chat", "Chat", Icons.AutoMirrored.Filled.Chat, Icons.AutoMirrored.Outlined.Chat),
    VOICE("voice", "Voice", Icons.Filled.HeadsetMic, Icons.Outlined.HeadsetMic),
    GAMING("gaming", "Gaming", Icons.Filled.SportsEsports, Icons.Outlined.SportsEsports),
    SETTINGS("settings", "Settings", Icons.Filled.Settings, Icons.Outlined.Settings)
}

@Composable
fun NineAafatApp() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        LoginScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedNineAafatShell(
                currentUserId = uid,
                userEmail = user.email,
                userEmailVerified = user.isEmailVerified,
                userDisplayName = user.displayName,
                userPhotoUrl = user.photoUrl?.toString()
            )
        }
    }
}

@Composable
private fun AuthenticatedNineAafatShell(
    currentUserId: String,
    userEmail: String?,
    userEmailVerified: Boolean,
    userDisplayName: String?,
    userPhotoUrl: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val viewModel: SquadViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                SquadViewModel(
                    squadRepo = SquadRepository(db),
                    commsRepo = CommsRepository(db),
                    prefs = SquadPreferences(app.applicationContext),
                    currentUserId = currentUserId,
                    userEmail = userEmail,
                    userEmailVerified = userEmailVerified,
                    userDisplayName = userDisplayName,
                    userPhotoUrl = userPhotoUrl
                )
            }
        }
    )

    val gateState by viewModel.gateState.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()
    val actionBusy by viewModel.actionBusy.collectAsStateWithLifecycle()
    val isOnline by remember { observeNetworkOnline(context) }.collectAsStateWithLifecycle(initialValue = true)

    val signOutAction: () -> Unit = {
        performSquadSignOut(
            credentialManager = credentialManager,
            scope = scope,
            onBeforeSignOut = { viewModel.markOfflineForSignOut() }
        )
    }

    when (val gate = gateState) {
        is GateState.Loading -> {
            Box(
                modifier = Modifier.fillMaxSize().background(ObsidianBg),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = NeonPurple)
                    Text(
                        text = "Verifying 9 Aafat clearance...",
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricBlue,
                        modifier = Modifier.padding(top = 14.dp)
                    )
                }
            }
        }
        is GateState.NeedsOwnerBootstrap -> {
            PrivateRegistrationScreen(
                isOwnerBootstrap = true,
                defaultDisplayName = userDisplayName,
                email = userEmail,
                isBusy = actionBusy,
                errorMessage = bannerMessage,
                onSubmitOwner = { u, b -> viewModel.completeOwnerBootstrap(u, b) },
                onSubmitInvite = { _, _, _ -> },
                onSignOut = signOutAction
            )
        }
        is GateState.NeedsInviteRegistration -> {
            PrivateRegistrationScreen(
                isOwnerBootstrap = false,
                defaultDisplayName = userDisplayName,
                email = userEmail,
                isBusy = actionBusy,
                errorMessage = bannerMessage,
                onSubmitOwner = { _, _ -> },
                onSubmitInvite = { code, u, b -> viewModel.submitInviteRegistration(code, u, b) },
                onSignOut = signOutAction
            )
        }
        is GateState.PendingApproval -> {
            MembershipStatusGateScreen(
                member = gate.member,
                isPending = true,
                onSignOut = signOutAction
            )
        }
        is GateState.Denied -> {
            MembershipStatusGateScreen(
                member = gate.member,
                isPending = false,
                onSignOut = signOutAction
            )
        }
        is GateState.Error -> {
            Box(
                modifier = Modifier.fillMaxSize().background(ObsidianBg).padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                ErrorBanner(gate.message)
            }
        }
        is GateState.Approved -> {
            ApprovedSquadWorkspace(
                me = gate.member,
                userEmail = userEmail,
                isOnline = isOnline,
                viewModel = viewModel,
                onSignOut = signOutAction
            )
        }
    }
}

@Composable
private fun ApprovedSquadWorkspace(
    me: SquadMember,
    userEmail: String?,
    isOnline: Boolean,
    viewModel: SquadViewModel,
    onSignOut: () -> Unit
) {
    val membersState by viewModel.approvedMembers.collectAsStateWithLifecycle()
    val allMembersAdmin by viewModel.allMembersAdmin.collectAsStateWithLifecycle()
    val invitesAdmin by viewModel.invitesAdmin.collectAsStateWithLifecycle()
    val announcementsState by viewModel.announcements.collectAsStateWithLifecycle()
    val sessionsState by viewModel.upcomingSessions.collectAsStateWithLifecycle()
    val groupMessagesState by viewModel.groupMessages.collectAsStateWithLifecycle()
    val typingMeta by viewModel.groupTypingMeta.collectAsStateWithLifecycle()
    val chatPageSize by viewModel.chatPageSize.collectAsStateWithLifecycle()
    val dmThreadsState by viewModel.dmThreads.collectAsStateWithLifecycle()
    val activeDmThreadId by viewModel.activeDmThreadId.collectAsStateWithLifecycle()
    val activeDmMessagesState by viewModel.activeDmMessages.collectAsStateWithLifecycle()
    val voiceRoomsState by viewModel.voiceRooms.collectAsStateWithLifecycle()
    val activeVoiceRoomId by viewModel.activeVoiceRoomId.collectAsStateWithLifecycle()
    val gamingPartiesState by viewModel.gamingParties.collectAsStateWithLifecycle()
    val activePartyId by viewModel.activePartyId.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notifications.collectAsStateWithLifecycle()
    val notificationPrefs by viewModel.notificationPrefs.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()
    val actionBusy by viewModel.actionBusy.collectAsStateWithLifecycle()

    val members = (membersState as? UiState.Success)?.data.orEmpty()
    val voiceRooms = (voiceRoomsState as? UiState.Success)?.data.orEmpty()
    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val unreadNotifs = notifications.count { !it.seen }

    var currentDest by remember { mutableStateOf(AppDestination.DASHBOARD) }
    var showNotificationsOverlay by remember { mutableStateOf(false) }
    var showAdminOverlay by remember { mutableStateOf(false) }
    var chatInitialTab by remember { mutableIntStateOf(0) }
    var inspectedMember by remember { mutableStateOf<SquadMember?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    // Set member presence online when workspace opens
    LaunchedEffect(me.uid) {
        if (me.resolvedStatus == OnlineStatus.OFFLINE) {
            viewModel.setPresenceAndGame(OnlineStatus.ONLINE, null)
        }
    }

    LaunchedEffect(bannerMessage) {
        val msg = bannerMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearBanner()
    }

    androidx.activity.compose.BackHandler(enabled = showNotificationsOverlay) {
        showNotificationsOverlay = false
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        val isWideScreen = maxWidth >= 600.dp

        val navigateTab: (AppDestination) -> Unit = { dest ->
            showNotificationsOverlay = false
            showAdminOverlay = false
            currentDest = dest
        }

        val contentBlock: @Composable (Modifier) -> Unit = { contentMod ->
            Column(modifier = contentMod.fillMaxSize()) {
                if (!isOnline) {
                    OfflineBanner()
                }
                when {
                    showAdminOverlay && me.adminFlag -> {
                        AdminDashboardScreen(
                            me = me,
                            allMembersState = allMembersAdmin,
                            invitesState = invitesAdmin,
                            announcementsState = announcementsState,
                            voiceRooms = voiceRooms,
                            onBack = { showAdminOverlay = false },
                            onApproveMember = viewModel::approveMember,
                            onRejectOrRemove = viewModel::rejectOrRemoveMember,
                            onToggleAdminRole = viewModel::toggleAdminRole,
                            onGenerateInvite = viewModel::generateInviteCode,
                            onToggleInviteActive = viewModel::toggleInviteActive,
                            onDeleteInvite = viewModel::deleteInvite,
                            onPostAnnouncement = viewModel::postAnnouncement,
                            onDeleteAnnouncement = viewModel::deleteAnnouncement,
                            onCloseVoiceRoom = viewModel::deleteVoiceRoom,
                            onCopyToast = viewModel::showBanner
                        )
                    }
                    showNotificationsOverlay -> {
                        NotificationsScreen(
                            notificationsState = notificationsState,
                            onMarkSeen = viewModel::markNotificationSeen,
                            onMarkAllSeen = viewModel::markAllNotificationsSeen,
                            onOpenPartyInvite = { partyId ->
                                showNotificationsOverlay = false
                                viewModel.selectParty(partyId)
                                currentDest = AppDestination.GAMING
                            },
                            onOpenCallInvite = { _ ->
                                showNotificationsOverlay = false
                                currentDest = AppDestination.VOICE
                            }
                        )
                    }
                    else -> {
                        when (currentDest) {
                            AppDestination.DASHBOARD -> DashboardScreen(
                                me = me,
                                membersState = membersState,
                                voiceRoomsState = voiceRoomsState,
                                messagesState = groupMessagesState,
                                announcementsState = announcementsState,
                                sessionsState = sessionsState,
                                unreadNotificationCount = unreadNotifs,
                                onSetPresenceAndGame = { st, game -> viewModel.setPresenceAndGame(st, game) },
                                onCreateSession = viewModel::createGamingSession,
                                onToggleRsvp = viewModel::toggleSessionRsvp,
                                onOpenChat = {
                                    chatInitialTab = 0
                                    navigateTab(AppDestination.CHAT)
                                },
                                onOpenVoice = { navigateTab(AppDestination.VOICE) },
                                onJoinVoiceRoom = { room ->
                                    viewModel.joinVoiceRoom(room)
                                    navigateTab(AppDestination.VOICE)
                                },
                                onOpenGamingHub = { navigateTab(AppDestination.GAMING) },
                                onOpenNotifications = { showNotificationsOverlay = true },
                                onOpenAdmin = { showAdminOverlay = true },
                                onInspectMember = { inspectedMember = it }
                            )
                            AppDestination.CHAT -> ChatHubScreen(
                                me = me,
                                members = members,
                                groupMessagesState = groupMessagesState,
                                typingMeta = typingMeta,
                                chatPageSize = chatPageSize,
                                dmThreadsState = dmThreadsState,
                                activeDmThreadId = activeDmThreadId,
                                activeDmMessagesState = activeDmMessagesState,
                                initialTab = chatInitialTab,
                                onLoadOlderGroup = viewModel::loadOlderGroupMessages,
                                onSetTyping = viewModel::setGroupTyping,
                                onSendGroupMessage = viewModel::sendGroupMessage,
                                onEditGroupMessage = viewModel::editGroupMessage,
                                onToggleReaction = viewModel::toggleGroupReaction,
                                onTogglePin = viewModel::toggleGroupPin,
                                onMarkGroupRead = viewModel::markGroupMessagesSeen,
                                onDeleteGroupMessage = viewModel::deleteGroupMessage,
                                onSelectDmThread = viewModel::selectDmThread,
                                onStartDmWithMember = { other -> viewModel.openDmWithMember(other) },
                                onSendDmMessage = viewModel::sendDmMessage,
                                onDeleteDmMessage = viewModel::deleteDmMessage
                            )
                            AppDestination.VOICE -> VoiceRoomsScreen(
                                me = me,
                                members = members,
                                voiceRoomsState = voiceRoomsState,
                                activeVoiceRoomId = activeVoiceRoomId,
                                onCreateRoom = viewModel::createVoiceRoom,
                                onJoinRoom = viewModel::joinVoiceRoom,
                                onLeaveRoom = viewModel::leaveVoiceRoom,
                                onToggleMute = viewModel::toggleVoiceMute,
                                onToggleCamera = viewModel::toggleVoiceCamera,
                                onInviteMember = viewModel::inviteMemberToVoiceRoom,
                                onDeleteRoom = viewModel::deleteVoiceRoom
                            )
                            AppDestination.GAMING -> GamingHubScreen(
                                me = me,
                                members = members,
                                partiesState = gamingPartiesState,
                                voiceRooms = voiceRooms,
                                activePartyId = activePartyId,
                                onSelectParty = viewModel::selectParty,
                                onSetCurrentGame = { game ->
                                    val st = if (game != null) OnlineStatus.GAMING else OnlineStatus.ONLINE
                                    viewModel.setPresenceAndGame(st, game)
                                },
                                onCreateParty = viewModel::createGamingParty,
                                onJoinParty = viewModel::joinGamingParty,
                                onLeaveParty = viewModel::leaveGamingParty,
                                onToggleReady = viewModel::togglePartyReady,
                                onUpdatePartyStatus = viewModel::updatePartyStatus,
                                onDeleteParty = viewModel::deleteGamingParty,
                                onInviteMemberToParty = viewModel::inviteMemberToParty,
                                onJumpToVoiceRoom = { room ->
                                    viewModel.joinVoiceRoom(room)
                                    navigateTab(AppDestination.VOICE)
                                }
                            )
                            AppDestination.SETTINGS -> SettingsScreen(
                                me = me,
                                email = userEmail,
                                prefs = notificationPrefs,
                                isBusy = actionBusy,
                                onSaveProfile = viewModel::updateMyProfile,
                                onTogglePref = viewModel::updateNotificationPref,
                                onOpenAdmin = { showAdminOverlay = true },
                                onSignOut = onSignOut
                            )
                        }
                    }
                }
            }
        }

        if (isWideScreen) {
            Scaffold(
                containerColor = ObsidianBg,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavigationRail(
                        containerColor = CharcoalSurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        AppDestination.entries.forEach { dest ->
                            val selected = !showNotificationsOverlay && !showAdminOverlay && currentDest == dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTab(dest) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ElectricBlue,
                                    selectedTextColor = TextPrimary,
                                    indicatorColor = VioletContainer,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                ),
                                modifier = Modifier.testTag("rail_${dest.routeId}")
                            )
                        }
                        NavigationRailItem(
                            selected = showNotificationsOverlay,
                            onClick = { showAdminOverlay = false; showNotificationsOverlay = true },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (unreadNotifs > 0) Badge(containerColor = NeonPurple) { Text("$unreadNotifs") }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (showNotificationsOverlay) Icons.Filled.Notifications else Icons.Outlined.Notifications,
                                        contentDescription = "Alerts"
                                    )
                                }
                            },
                            label = { Text("Alerts") },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = ElectricBlue,
                                selectedTextColor = TextPrimary,
                                indicatorColor = VioletContainer,
                                unselectedIconColor = TextMuted,
                                unselectedTextColor = TextMuted
                            )
                        )
                        if (me.adminFlag) {
                            NavigationRailItem(
                                selected = showAdminOverlay,
                                onClick = { showNotificationsOverlay = false; showAdminOverlay = true },
                                icon = { Icon(Icons.Filled.Shield, contentDescription = "Admin") },
                                label = { Text("Admin") },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = NeonPurple,
                                    selectedTextColor = TextPrimary,
                                    indicatorColor = VioletContainer,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                )
                            )
                        }
                    }
                    contentBlock(Modifier.weight(1f))
                }
            }
        } else {
            Scaffold(
                containerColor = ObsidianBg,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    NavigationBar(
                        containerColor = CharcoalSurface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        AppDestination.entries.forEach { dest ->
                            val selected = !showNotificationsOverlay && !showAdminOverlay && currentDest == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTab(dest) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label,
                                        modifier = Modifier.size(22.dp)
                                    )
                                },
                                label = { Text(dest.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ElectricBlue,
                                    selectedTextColor = TextPrimary,
                                    indicatorColor = VioletContainer,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                ),
                                modifier = Modifier.testTag("nav_${dest.routeId}")
                            )
                        }
                    }
                }
            ) { innerPadding ->
                contentBlock(
                    Modifier
                        .statusBarsPadding()
                        .padding(innerPadding)
                )
            }
        }
    }

    if (inspectedMember != null) {
        MemberProfileSheet(
            member = inspectedMember!!,
            isMe = inspectedMember!!.uid == me.uid,
            onDismiss = { inspectedMember = null },
            onStartDm = { target ->
                chatInitialTab = 1
                viewModel.openDmWithMember(target) {
                    showNotificationsOverlay = false
                    showAdminOverlay = false
                    currentDest = AppDestination.CHAT
                }
            }
        )
    }
}
