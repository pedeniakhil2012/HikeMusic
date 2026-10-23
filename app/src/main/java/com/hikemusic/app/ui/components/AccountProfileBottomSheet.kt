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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.SwapHoriz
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.imageLoader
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

@OptIn(ExperimentalMaterial3Api::class)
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
    var showCustomProfileInput by remember { mutableStateOf(false) }
    var customName by remember { mutableStateOf(session.displayName.takeIf { it != "Guest User" } ?: "") }
    var customEmail by remember { mutableStateOf(session.email ?: "") }
    var customAvatar by remember { mutableStateOf(session.avatarUrl ?: "") }

    var showCookieInput by remember { mutableStateOf(false) }
    var cookieString by remember { mutableStateOf("") }
    var isBusy by remember { mutableStateOf(false) }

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

    fun handleDirectGoogleConnect(
        name: String = "Google Music User",
        email: String = "user@gmail.com",
        avatar: String = "https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=200&q=80"
    ) {
        isBusy = true
        scope.launch {
            // Invalidate Coil cache if avatar changes
            if (!session.avatarUrl.isNullOrBlank()) {
                context.imageLoader.diskCache?.remove(session.avatarUrl)
                context.imageLoader.memoryCache?.remove(coil.memory.MemoryCache.Key(session.avatarUrl))
            }
            authRepository.connectGoogle(
                displayName = name.ifBlank { "Google Music User" },
                email = email.ifBlank { "user@gmail.com" },
                avatarUrl = avatar.ifBlank { "https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=200&q=80" }
            )
            isBusy = false
            onDismiss()
        }
    }

    fun handleCookieConnect() {
        if (cookieString.isBlank()) return
        isBusy = true
        scope.launch {
            authRepository.connectWithCookie(cookieString)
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
            authRepository.logout()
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

            // Profile Header Card (Liquid Glass Style)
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
                                        text = "Synced with Google Cloud",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF34A853)
                                    )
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
                // Connect Options
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Google / YouTube Web Login Button (Auto Cookie Capture)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFFE50914))
                            .clickable(enabled = !isBusy) { showWebLogin = true }
                            .padding(vertical = 13.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Language,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Sign In with Google / YouTube (Web)",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }

                    // Direct Google Connect 1-Tap
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF4285F4))
                            .clickable(enabled = !isBusy) { handleDirectGoogleConnect() }
                            .padding(vertical = 13.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(Color.White),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("G", color = Color(0xFF4285F4), fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "1-Tap Quick Connect",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    // Custom Profile / Advanced Toggle
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(LiquidSurfaceDark)
                            .border(1.dp, LiquidBorderCrisp, RoundedCornerShape(16.dp))
                            .clickable { showCustomProfileInput = !showCustomProfileInput }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (showCustomProfileInput) "Hide Custom Details" else "Customize Name & Avatar Directly",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = FrostSilver
                        )
                    }

                    AnimatedVisibility(visible = showCustomProfileInput) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(LiquidSurfaceDark)
                                .border(1.dp, LiquidBorderSubtle, RoundedCornerShape(14.dp))
                                .padding(12.dp)
                        ) {
                            OutlinedTextField(
                                value = customName,
                                onValueChange = { customName = it },
                                label = { Text("Display Name", fontSize = 11.sp, color = LiquidDurationText) },
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = FrostWhite,
                                    unfocusedTextColor = FrostSilver,
                                    focusedBorderColor = LiquidAccentCyan,
                                    unfocusedBorderColor = LiquidBorderSubtle
                                ),
                                singleLine = true
                            )

                            OutlinedTextField(
                                value = customEmail,
                                onValueChange = { customEmail = it },
                                label = { Text("Gmail Address", fontSize = 11.sp, color = LiquidDurationText) },
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = FrostWhite,
                                    unfocusedTextColor = FrostSilver,
                                    focusedBorderColor = LiquidAccentCyan,
                                    unfocusedBorderColor = LiquidBorderSubtle
                                ),
                                singleLine = true
                            )

                            OutlinedTextField(
                                value = customAvatar,
                                onValueChange = { customAvatar = it },
                                label = { Text("Profile Picture (URL)", fontSize = 11.sp, color = LiquidDurationText) },
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = FrostWhite,
                                    unfocusedTextColor = FrostSilver,
                                    focusedBorderColor = LiquidAccentCyan,
                                    unfocusedBorderColor = LiquidBorderSubtle
                                ),
                                singleLine = true
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(LiquidAccentGlow)
                                    .clickable(enabled = !isBusy) {
                                        handleDirectGoogleConnect(
                                            name = customName,
                                            email = customEmail,
                                            avatar = customAvatar
                                        )
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Save & Connect Account", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = FrostWhite)
                            }
                        }
                    }

                    // Cookie Login Toggle
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.Transparent)
                            .clickable { showCookieInput = !showCookieInput }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (showCookieInput) "Hide Cookie Input" else "Advanced: Connect with Cookie Token",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color(0xFF8E8E93)
                        )
                    }

                    AnimatedVisibility(visible = showCookieInput) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                Text("Submit Cookie Session", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = FrostWhite)
                            }
                        }
                    }
                }
            } else {
                // Logged In Options: Account Switcher / Edit DP / Logout
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Switch / Edit Profile Button
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(LiquidSurfaceDark)
                            .border(1.dp, LiquidBorderCrisp, RoundedCornerShape(16.dp))
                            .clickable { showCustomProfileInput = !showCustomProfileInput }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit Profile",
                                tint = LiquidAccentCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (showCustomProfileInput) "Close Editor" else "Update Display Name & Picture",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = FrostSilver
                            )
                        }
                    }

                    AnimatedVisibility(visible = showCustomProfileInput) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(LiquidSurfaceDark)
                                .border(1.dp, LiquidBorderSubtle, RoundedCornerShape(14.dp))
                                .padding(12.dp)
                        ) {
                            OutlinedTextField(
                                value = customName,
                                onValueChange = { customName = it },
                                label = { Text("Display Name", fontSize = 11.sp, color = LiquidDurationText) },
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = FrostWhite,
                                    unfocusedTextColor = FrostSilver,
                                    focusedBorderColor = LiquidAccentCyan,
                                    unfocusedBorderColor = LiquidBorderSubtle
                                ),
                                singleLine = true
                            )

                            OutlinedTextField(
                                value = customAvatar,
                                onValueChange = { customAvatar = it },
                                label = { Text("Profile Picture (URL)", fontSize = 11.sp, color = LiquidDurationText) },
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = FrostWhite,
                                    unfocusedTextColor = FrostSilver,
                                    focusedBorderColor = LiquidAccentCyan,
                                    unfocusedBorderColor = LiquidBorderSubtle
                                ),
                                singleLine = true
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(LiquidAccentGlow)
                                    .clickable(enabled = !isBusy) {
                                        handleDirectGoogleConnect(
                                            name = customName,
                                            email = session.email ?: "user@gmail.com",
                                            avatar = customAvatar
                                        )
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Save Changes & Refresh Avatar", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = FrostWhite)
                            }
                        }
                    }

                    // One-tap Disconnect / Logout Option (Preserves local downloads!)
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
                                    imageVector = Icons.Rounded.Logout,
                                    contentDescription = "Logout",
                                    tint = Color(0xFFF87171),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Disconnect & Switch to Guest Mode",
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
        }
    }
}
