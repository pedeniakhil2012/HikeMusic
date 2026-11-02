package com.hikemusic.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.imageLoader
import com.hikemusic.app.auth.UserSessionManager
import com.hikemusic.app.data.api.YouTubeAccountFetcher
import com.hikemusic.app.data.repository.AuthRepository
import com.hikemusic.app.model.UserSession
import com.hikemusic.app.ui.theme.FrostSilver
import com.hikemusic.app.ui.theme.FrostWhite
import com.hikemusic.app.ui.theme.LiquidAccentCyan
import com.hikemusic.app.ui.theme.LiquidAccentGlow
import com.hikemusic.app.ui.theme.LiquidBorderCrisp
import com.hikemusic.app.ui.theme.LiquidBorderSubtle
import com.hikemusic.app.ui.theme.LiquidCanvas
import com.hikemusic.app.ui.theme.LiquidDurationText
import com.hikemusic.app.ui.theme.LiquidPillBackground
import com.hikemusic.app.ui.theme.LiquidSurfaceDark
import com.hikemusic.app.ui.theme.TextPureWhite
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, coil.annotation.ExperimentalCoilApi::class)
@Composable
fun AccountProfileBottomSheet(
    session: UserSession,
    authRepository: AuthRepository,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var showWebLogin by remember { mutableStateOf(false) }
    var showGitHubLogin by remember { mutableStateOf(false) }
    var showCookieInput by remember { mutableStateOf(false) }
    var cookieString by remember { mutableStateOf("") }
    var isBusy by remember { mutableStateOf(false) }

    if (showGitHubLogin) {
        GitHubWebLoginSheet(
            authRepository = authRepository,
            onSuccess = {
                showGitHubLogin = false
                onDismiss()
            },
            onDismiss = { showGitHubLogin = false }
        )
    }

    if (showWebLogin) {
        YouTubeWebLoginSheet(
            authRepository = authRepository,
            onSuccess = {
                showWebLogin = false
                onDismiss()
            },
            onDismiss = { showWebLogin = false }
        )
    }

    fun handleCookieConnect() {
        if (cookieString.isBlank()) return
        isBusy = true
        scope.launch {
            // Intercept InnerTube account details from pasted cookie
            val profile = YouTubeAccountFetcher.fetchAccountProfile(cookieString)
            val displayName = profile?.displayName ?: "Google Account"
            val avatarUrl = profile?.avatarUrl
            val email = profile?.emailOrHandle ?: "Google Account Connected"

            UserSessionManager.getInstance(context).saveSession(
                displayName = displayName,
                avatarUrl = avatarUrl,
                email = email,
                cookie = cookieString
            )
            isBusy = false
            onDismiss()
        }
    }

    fun handleLogout() {
        isBusy = true
        scope.launch {
            if (!session.avatarUrl.isNullOrBlank()) {
                context.imageLoader.diskCache?.remove(session.avatarUrl)
                context.imageLoader.memoryCache?.remove(coil.memory.MemoryCache.Key(session.avatarUrl))
            }
            UserSessionManager.getInstance(context).clearSession()
            isBusy = false
            onDismiss()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = LiquidCanvas.copy(alpha = 0.98f),
        scrimColor = Color(0xB3000000),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 8.dp)
                .padding(bottom = 32.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Account & Profile",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPureWhite
                )

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(LiquidPillBackground)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = FrostSilver,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Profile Header Card (Liquid Glass Style with Real Avatar)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(LiquidSurfaceDark)
                    .border(1.dp, LiquidBorderCrisp, RoundedCornerShape(22.dp))
                    .padding(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (session.isLoggedIn && !session.avatarUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = session.avatarUrl,
                            contentDescription = session.displayName,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, Color.White.copy(alpha = 0.2f), CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(LiquidAccentGlow)
                                .border(1.dp, LiquidBorderCrisp, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountCircle,
                                contentDescription = "Guest",
                                tint = LiquidAccentCyan,
                                modifier = Modifier.size(42.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (session.isLoggedIn) session.displayName else "Guest User",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = FrostWhite
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        Text(
                            text = if (session.isLoggedIn) (session.email ?: "Google Account Connected") else "Zero sign-in required • Unlimited access",
                            fontSize = 12.sp,
                            color = Color(0xFF8E8E93)
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        // Sync Status Chip
                        if (session.isLoggedIn) {
                            if (session.isGitHubConnected) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFF24292F))
                                        .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                                        .padding(horizontal = 9.dp, vertical = 3.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            painter = painterResource(id = com.hikemusic.app.R.drawable.ic_github),
                                            contentDescription = "GitHub",
                                            tint = Color.White,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = "GitHub: @${session.githubUsername ?: session.shortName}",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0x2E34A853))
                                        .border(1.dp, Color(0x6634A853), RoundedCornerShape(12.dp))
                                        .padding(horizontal = 9.dp, vertical = 3.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.CloudDone,
                                            contentDescription = "Synced",
                                            tint = Color(0xFF34A853),
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = "Cloud Account Authenticated",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF34A853)
                                        )
                                    }
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(LiquidPillBackground)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "Guest Mode • Local Storage Only",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = LiquidDurationText
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Guest Mode Guarantee Badge
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(LiquidPillBackground)
                    .border(1.dp, LiquidBorderSubtle, RoundedCornerShape(16.dp))
                    .padding(14.dp)
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = LiquidAccentCyan,
                        modifier = Modifier
                            .size(20.dp)
                            .padding(top = 2.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Guest Mode Architecture",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = FrostWhite
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "All search queries, audio streaming, 3D Spatial Audio, and offline vault downloads work 100% free without any account.",
                            fontSize = 11.sp,
                            color = LiquidDurationText,
                            lineHeight = 16.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (!session.isLoggedIn) {
                // Real Google Account Authentication Flow (Google Credential Manager + In-App Web Login)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF4285F4))
                            .clickable(enabled = !isBusy) {
                                val activity = context as? android.app.Activity
                                if (activity != null) {
                                    scope.launch {
                                        isBusy = true
                                        val db = com.hikemusic.app.data.local.HikeMusicDatabase.getDatabase(context)
                                        val syncRepo = com.hikemusic.app.data.sync.SyncRepository.getInstance(db)
                                        val authManager = com.hikemusic.app.auth.GoogleAuthManager.getInstance(
                                            context,
                                            authRepository,
                                            syncRepo
                                        )
                                        val success = authManager.launchCredentialManagerSignIn(activity)
                                        isBusy = false
                                        if (success) {
                                            onDismiss()
                                        } else {
                                            showWebLogin = true
                                        }
                                    }
                                } else {
                                    showWebLogin = true
                                }
                            }
                            .padding(vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Language,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Sign In with Google Account",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }

                    // GitHub Sign In Flow
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF24292F))
                            .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(16.dp))
                            .clickable(enabled = !isBusy) {
                                showGitHubLogin = true
                            }
                            .padding(vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                painter = painterResource(id = com.hikemusic.app.R.drawable.ic_github),
                                contentDescription = "GitHub",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Sign In with GitHub",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }

                    // Advanced: Cookie Token Session Capture
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(LiquidSurfaceDark)
                            .border(1.dp, LiquidBorderCrisp, RoundedCornerShape(16.dp))
                            .clickable { showCookieInput = !showCookieInput }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (showCookieInput) "Hide Cookie Input" else "Advanced: Import YouTube Music Session Cookie",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = FrostSilver
                        )
                    }

                    AnimatedVisibility(visible = showCookieInput) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = cookieString,
                                onValueChange = { cookieString = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp)),
                                placeholder = { Text("Paste YouTube Music session cookie...", color = LiquidDurationText, fontSize = 12.sp) },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = FrostWhite,
                                    unfocusedTextColor = FrostSilver,
                                    focusedContainerColor = LiquidSurfaceDark,
                                    unfocusedContainerColor = LiquidSurfaceDark,
                                    focusedBorderColor = LiquidAccentCyan,
                                    unfocusedBorderColor = LiquidBorderSubtle
                                ),
                                maxLines = 3
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(LiquidAccentGlow)
                                    .clickable(enabled = !isBusy) { handleCookieConnect() }
                                    .padding(vertical = 11.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isBusy) {
                                    CircularProgressIndicator(color = FrostWhite, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                } else {
                                    Text("Authenticate Session Cookie", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = FrostWhite)
                                }
                            }
                        }
                    }
                }
            } else {
                // Logged In: Safe Disconnect / Logout Option (Preserves local downloads!)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0x22F87171))
                            .border(1.dp, Color(0x44F87171), RoundedCornerShape(16.dp))
                            .clickable(enabled = !isBusy) { handleLogout() }
                            .padding(vertical = 13.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(color = Color(0xFFF87171), strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = "Logout",
                                    tint = Color(0xFFF87171),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Sign Out & Switch to Guest Mode",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFF87171)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Local offline downloads and custom playlists are preserved safely.",
                        fontSize = 11.sp,
                        color = LiquidDurationText,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Developer Credits & Social Support
            DeveloperCreditsSection()
        }
    }
}
