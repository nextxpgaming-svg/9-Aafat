package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.SquadMember
import com.example.data.attemptAutoSignIn
import com.example.data.onGoogleSignInClicked
import com.example.ui.components.ErrorBanner
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonPill
import com.example.ui.theme.AwayAmber
import com.example.ui.theme.BorderGlowBlue
import com.example.ui.theme.BorderGlowPurple
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.DangerRed
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun LoginScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = { /* Stay on interactive sign-in screen */ },
            scope = scope
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_hero_squad_banner_1796560782513),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .alpha(0.42f)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            ObsidianBg.copy(alpha = 0.85f),
                            ObsidianBg
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                modifier = Modifier.widthIn(max = 460.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(116.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .border(
                            width = 2.dp,
                            brush = Brush.linearGradient(listOf(NeonPurple, ElectricBlue)),
                            shape = RoundedCornerShape(28.dp)
                        )
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_launcher_logo_1796560782378),
                        contentDescription = "9 Aafat Squad Emblem",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                NeonPill(
                    text = "INVITE-ONLY PRIVATE SQUAD",
                    accent = ElectricBlue,
                    icon = Icons.Default.Lock
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "9 AAFAT",
                    style = MaterialTheme.typography.displayLarge,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "ONE SQUAD. ONE CONNECTION. INFINITE CHAOS.",
                    style = MaterialTheme.typography.labelMedium,
                    color = NeonPurple,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(28.dp))

                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    glowAccent = NeonPurple,
                    contentPadding = PaddingValues(22.dp)
                ) {
                    Text(
                        text = "Private Command Access",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Sign in with your Google account. New members require a valid 9 Aafat invite code and admin approval before entering.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )

                    if (!authError.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        ErrorBanner(message = authError!!)
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Button(
                        onClick = {
                            authError = null
                            isLoading = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    authError = msg
                                },
                                scope = scope,
                                onAuthCancelled = {
                                    isLoading = false
                                }
                            )
                        },
                        enabled = !isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("google_sign_in_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonPurple,
                            contentColor = Color.White
                        )
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Verifying Identity...")
                        } else {
                            Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Sign in with Google",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = "Protected by Firebase Authentication & Zero-Trust Squad Rules",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun PrivateRegistrationScreen(
    isOwnerBootstrap: Boolean,
    defaultDisplayName: String?,
    email: String?,
    isBusy: Boolean,
    errorMessage: String?,
    onSubmitOwner: (username: String, bio: String) -> Unit,
    onSubmitInvite: (inviteCode: String, username: String, bio: String) -> Unit,
    onSignOut: () -> Unit
) {
    val suggestedHandle = remember(defaultDisplayName) {
        defaultDisplayName
            ?.lowercase()
            ?.replace(Regex("[^a-z0-9_]"), "_")
            ?.trim('_')
            ?.take(18)
            ?.takeIf { it.length >= 3 }
            ?: "aafat_member"
    }
    var username by remember { mutableStateOf(suggestedHandle) }
    var inviteCode by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .safeDrawingPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                modifier = Modifier.widthIn(max = 480.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                NeonPill(
                    text = if (isOwnerBootstrap) "SQUAD FOUNDER SETUP" else "PRIVATE SQUAD GATE",
                    accent = if (isOwnerBootstrap) NeonPurple else ElectricBlue,
                    icon = if (isOwnerBootstrap) Icons.Default.Shield else Icons.Default.Key
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = if (isOwnerBootstrap) "Claim 9 Aafat Command" else "Enter Squad Invite Code",
                    style = MaterialTheme.typography.headlineLarge,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isOwnerBootstrap) {
                        "Signed in as squad owner (${email ?: "verified"}). Claim your admin profile to generate invite codes and approve your friends."
                    } else {
                        "9 Aafat is closed to the public. Enter the invite code shared by an admin and pick your squad handle."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(22.dp))

                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    glowAccent = if (isOwnerBootstrap) NeonPurple else ElectricBlue,
                    contentPadding = PaddingValues(20.dp)
                ) {
                    if (!isOwnerBootstrap) {
                        OutlinedTextField(
                            value = inviteCode,
                            onValueChange = { inviteCode = it.uppercase().take(32) },
                            label = { Text("Squad Invite Code") },
                            placeholder = { Text("9AAFAT-XXXXXX") },
                            leadingIcon = { Icon(Icons.Default.Key, contentDescription = null, tint = ElectricBlue) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("invite_code_input"),
                            colors = squadTextFieldColors()
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                    }

                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it.replace(" ", "_").take(24) },
                        label = { Text("Unique Squad Username") },
                        placeholder = { Text("e.g. shadow_op") },
                        supportingText = { Text("3–24 chars: letters, numbers, underscores") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = NeonPurple) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("username_input"),
                        colors = squadTextFieldColors()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = bio,
                        onValueChange = { bio = it.take(200) },
                        label = { Text("Short Bio (Optional)") },
                        placeholder = { Text("Main games, role, or motto...") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("bio_input"),
                        colors = squadTextFieldColors()
                    )

                    val shownError = localError ?: errorMessage
                    if (!shownError.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        ErrorBanner(message = shownError)
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Button(
                        onClick = {
                            localError = null
                            if (!username.trim().matches(Regex("^[a-zA-Z0-9_]{3,24}$"))) {
                                localError = "Username must be 3–24 letters, numbers, or underscores."
                                return@Button
                            }
                            if (isOwnerBootstrap) {
                                onSubmitOwner(username.trim(), bio.trim())
                            } else {
                                if (inviteCode.trim().length < 4) {
                                    localError = "Enter a valid invite code from a 9 Aafat admin."
                                    return@Button
                                }
                                onSubmitInvite(inviteCode.trim(), username.trim(), bio.trim())
                            }
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("complete_registration_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonPurple)
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Text(if (isOwnerBootstrap) "Initialize Squad HQ" else "Request Squad Approval")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedButton(
                    onClick = onSignOut,
                    border = BorderStroke(1.dp, BorderHairline),
                    modifier = Modifier.testTag("registration_sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Switch Google Account")
                }
            }
        }
    }
}

@Composable
fun MembershipStatusGateScreen(
    member: SquadMember,
    isPending: Boolean,
    onSignOut: () -> Unit
) {
    val accent = if (isPending) AwayAmber else DangerRed
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .safeDrawingPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(
            modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
            glowAccent = accent,
            contentPadding = PaddingValues(26.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f))
                        .border(1.5.dp, accent.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPending) Icons.Default.HourglassTop else Icons.Default.Block,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(34.dp)
                    )
                }

                NeonPill(
                    text = if (isPending) "APPROVAL PENDING" else "ACCESS RESTRICTED",
                    accent = accent
                )

                Text(
                    text = if (isPending) "Awaiting Admin Clearance" else "Squad Access Denied",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = if (isPending) {
                        "Welcome @${member.username}. Your invite code (${member.inviteCodeUsed ?: "verified"}) was submitted. This screen unlocks automatically the moment a 9 Aafat admin approves you."
                    } else {
                        "Your account (@${member.username}) is currently marked ${member.membershipStatus} by a 9 Aafat administrator."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("gate_sign_out_button"),
                    border = BorderStroke(1.dp, BorderHairline)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sign Out")
                }
            }
        }
    }
}

@Composable
fun squadTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = NeonPurple,
    unfocusedBorderColor = BorderHairline,
    focusedLabelColor = ElectricBlue,
    unfocusedLabelColor = TextSecondary,
    cursorColor = ElectricBlue,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedContainerColor = ObsidianDeep,
    unfocusedContainerColor = ObsidianDeep
)
