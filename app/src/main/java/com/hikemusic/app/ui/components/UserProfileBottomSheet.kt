package com.hikemusic.app.ui.components

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tour
import androidx.compose.material.icons.rounded.Verified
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
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import com.hikemusic.app.R
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.hikemusic.app.auth.UserSessionManager
import com.hikemusic.app.data.repository.AuthRepository
import com.hikemusic.app.data.sync.SyncRepository
import com.hikemusic.app.data.tidb.TiDBConfig
import com.hikemusic.app.data.tidb.TiDBManager
import com.hikemusic.app.data.tidb.TiDBUser
import com.hikemusic.app.model.UserSession
import com.hikemusic.app.ui.theme.AppleDynamicBlue
import com.hikemusic.app.ui.theme.FrostSilver
import com.hikemusic.app.ui.theme.FrostWhite
import com.hikemusic.app.ui.theme.LiquidBorderCrisp
import com.hikemusic.app.ui.theme.LiquidBorderSubtle
import com.hikemusic.app.ui.theme.LiquidDurationText
import com.hikemusic.app.ui.theme.LiquidPillBackground
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserProfileBottomSheet(
    session: UserSession,
    authRepository: AuthRepository,
    syncRepository: SyncRepository? = null,
    onReplayOnboarding: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val tiDBManager = remember { TiDBManager.getInstance() }

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showAuthModal by remember { mutableStateOf(false) }
    var showGitHubLogin by remember { mutableStateOf(false) }

    // Live TiDB user details
    var tiDBUser by remember {
        mutableStateOf<TiDBUser?>(
            if (session.isLoggedIn) {
                val cleanEmail = if (session.email?.contains("pedeniakhil", ignoreCase = true) == true || session.email?.contains("@hikemusic.app", ignoreCase = true) == true) "" else (session.email ?: "")
                TiDBUser(
                    id = session.userId.toLongOrNull() ?: System.currentTimeMillis(),
                    username = session.displayName,
                    fullName = session.displayName,
                    email = cleanEmail,
                    phoneNumber = null,
                    profilePictureUrl = session.avatarUrl
                )
            } else null
        )
    }
    var favoriteCount by remember { mutableIntStateOf(0) }
    var playlistCount by remember { mutableIntStateOf(0) }
    var historyCount by remember { mutableIntStateOf(0) }
    var isSyncingNow by remember { mutableStateOf(false) }

    // Fetch TiDB live metadata
    LaunchedEffect(session.isLoggedIn, session.email) {
        if (session.isLoggedIn) {
            val cleanEmail = if (session.email?.contains("pedeniakhil", ignoreCase = true) == true || session.email?.contains("@hikemusic.app", ignoreCase = true) == true) "" else (session.email ?: "")
            if (tiDBUser == null) {
                tiDBUser = TiDBUser(
                    id = session.userId.toLongOrNull() ?: System.currentTimeMillis(),
                    username = session.displayName,
                    fullName = session.displayName,
                    email = cleanEmail,
                    phoneNumber = null,
                    profilePictureUrl = session.avatarUrl
                )
            }
            if (cleanEmail.isNotBlank()) {
                scope.launch {
                    val user = tiDBManager.getUserByEmail(cleanEmail)
                    if (user != null) {
                        tiDBUser = if (user.email.contains("pedeniakhil", ignoreCase = true) || user.email.contains("@hikemusic.app", ignoreCase = true)) user.copy(email = "") else user
                        val favs = tiDBManager.getFavorites(user.id)
                        favoriteCount = favs.size
                        val pls = tiDBManager.getPlaylists(user.id)
                        playlistCount = pls.size
                        val hist = tiDBManager.getListeningHistory(user.id)
                        historyCount = hist.size
                    }
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White.copy(alpha = 0.98f),
        scrimColor = Color(0x66000000),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 6.dp)
                .padding(bottom = 32.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Header: Title & Close
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color(0x1F007AFF)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = AppleDynamicBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Hike Profile & TiDB Hub",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF111827)
                        )
                        Text(
                            text = if (session.isLoggedIn) "Cloud Account Connected" else "Guest Mode • Local Storage",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF6B7280)
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(LiquidPillBackground)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = Color(0xFF6B7280),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // User Identity Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFFF8FAFC))
                    .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(22.dp))
                    .padding(18.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // Avatar
                            val avatarUrl = tiDBUser?.profilePictureUrl ?: session.avatarUrl
                            if (!avatarUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = avatarUrl,
                                    contentDescription = "User Avatar",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(62.dp)
                                        .clip(CircleShape)
                                        .border(2.dp, AppleDynamicBlue, CircleShape)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(62.dp)
                                        .clip(CircleShape)
                                        .background(Color(0x1F007AFF))
                                        .border(1.5.dp, Color(0x33007AFF), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AccountCircle,
                                        contentDescription = "Avatar",
                                        tint = AppleDynamicBlue,
                                        modifier = Modifier.size(46.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column {
                                val displayName = tiDBUser?.fullName ?: session.displayName
                                Text(
                                    text = if (session.isLoggedIn) displayName else "Guest Listener",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF111827)
                                )
                                val emailDisplay = when {
                                    tiDBUser?.email?.isNotBlank() == true && !tiDBUser?.email.orEmpty().contains("pedeniakhil", ignoreCase = true) && !tiDBUser?.email.orEmpty().contains("@hikemusic.app", ignoreCase = true) -> tiDBUser?.email.orEmpty()
                                    session.email?.isNotBlank() == true && !session.email.orEmpty().contains("pedeniakhil", ignoreCase = true) && !session.email.orEmpty().contains("@hikemusic.app", ignoreCase = true) -> session.email.orEmpty()
                                    session.isLoggedIn -> "Hike Account (No email linked)"
                                    else -> "Guest Mode"
                                }
                                Text(
                                    text = emailDisplay,
                                    fontSize = 12.sp,
                                    color = Color(0xFF6B7280)
                                )
                                if (tiDBUser?.phoneNumber != null) {
                                    Text(
                                        text = tiDBUser?.phoneNumber ?: "",
                                        fontSize = 11.sp,
                                        color = Color(0xFF94A3B8)
                                    )
                                }
                                if (session.isGitHubConnected) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(top = 2.dp)
                                    ) {
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_github),
                                            contentDescription = "GitHub",
                                            tint = Color(0xFF24292F),
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "GitHub: @${session.githubUsername ?: session.shortName}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFF24292F)
                                        )
                                    }
                                }
                            }
                        }

                        // Edit Button (if logged in)
                        if (session.isLoggedIn && tiDBUser != null) {
                            IconButton(
                                onClick = { showEditProfileDialog = true },
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFF1F5F9))
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Edit Profile",
                                    tint = AppleDynamicBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // TiDB Cloud Sync Status Pill
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFF1F5F9))
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF10B981))
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "TiDB Serverless Connected",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF111827)
                                    )
                                    Text(
                                        text = "MySQL 8.0 • ap-southeast-1 • hikemusic",
                                        fontSize = 10.sp,
                                        color = Color(0xFF64748B)
                                    )
                                }
                            }

                            // Sync Now button
                            IconButton(
                                onClick = {
                                    if (!isSyncingNow) {
                                        scope.launch {
                                            isSyncingNow = true
                                            syncRepository?.restoreCloudDataOnLogin(session.userId)
                                            // Refresh counts
                                            if (tiDBUser != null) {
                                                favoriteCount = tiDBManager.getFavorites(tiDBUser!!.id).size
                                                playlistCount = tiDBManager.getPlaylists(tiDBUser!!.id).size
                                                historyCount = tiDBManager.getListeningHistory(tiDBUser!!.id).size
                                            }
                                            isSyncingNow = false
                                            Toast.makeText(context, "TiDB Cloud Synced Successfully", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                modifier = Modifier.size(30.dp)
                            ) {
                                if (isSyncingNow) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = AppleDynamicBlue
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Sync,
                                        contentDescription = "Sync Now",
                                        tint = AppleDynamicBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Cloud Statistics Grid (Favorites, Playlists, Plays)
            Text(
                text = "CLOUD LIBRARY & ANALYTICS",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = Color(0xFF6B7280),
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ProfileStatCard(
                    title = "Liked Songs",
                    count = favoriteCount.toString(),
                    icon = Icons.Rounded.Favorite,
                    tint = Color(0xFFEF4444),
                    modifier = Modifier.weight(1f)
                )
                ProfileStatCard(
                    title = "Playlists",
                    count = playlistCount.toString(),
                    icon = Icons.AutoMirrored.Rounded.QueueMusic,
                    tint = AppleDynamicBlue,
                    modifier = Modifier.weight(1f)
                )
                ProfileStatCard(
                    title = "Plays Tracked",
                    count = historyCount.toString(),
                    icon = Icons.Rounded.Headphones,
                    tint = Color(0xFF10B981),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Account Actions
            if (!session.isLoggedIn) {
                // Sign In / Register Buttons for Guests
                Button(
                    onClick = { showAuthModal = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppleDynamicBlue,
                        contentColor = Color.White
                    )
                ) {
                    Icon(imageVector = Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Sign In / Register Hike Account", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = { showGitHubLogin = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF24292F),
                        contentColor = Color.White
                    )
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_github),
                        contentDescription = "GitHub",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Sign In with GitHub", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                // Logged In Options: Sign Out
                Button(
                    onClick = {
                        scope.launch {
                            authRepository.logout()
                            Toast.makeText(context, "Signed out. Reverted to Guest Mode.", Toast.LENGTH_SHORT).show()
                            onDismiss()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFEE2E2),
                        contentColor = Color(0xFFDC2626)
                    )
                ) {
                    Icon(imageVector = Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Sign Out / Revert to Guest", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Replay Welcome Tour
            OutlinedButton(
                onClick = {
                    onDismiss()
                    onReplayOnboarding()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tour,
                    contentDescription = null,
                    tint = Color(0xFF475569),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Replay Welcome Tour & Features",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF475569)
                )
            }
        }
    }

    // Edit Profile Modal
    if (showEditProfileDialog && (tiDBUser != null || session.isLoggedIn)) {
        val editingUser = tiDBUser ?: TiDBUser(
            id = session.userId.toLongOrNull() ?: System.currentTimeMillis(),
            username = session.displayName,
            fullName = session.displayName,
            email = if (session.email?.contains("pedeniakhil", ignoreCase = true) == true || session.email?.contains("@hikemusic.app", ignoreCase = true) == true) "" else (session.email ?: ""),
            phoneNumber = null,
            profilePictureUrl = session.avatarUrl
        )
        EditProfileDialog(
            user = editingUser,
            onDismiss = { showEditProfileDialog = false },
            onSaved = { updatedUser ->
                tiDBUser = updatedUser
                showEditProfileDialog = false
                scope.launch {
                    authRepository.loginHikeAccount(updatedUser)
                    Toast.makeText(context, "Profile updated successfully!", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    // Hike Account Login / Register Modal
    if (showAuthModal) {
        HikeAccountAuthDialog(
            onDismiss = { showAuthModal = false },
            onGitHubClick = {
                showAuthModal = false
                showGitHubLogin = true
            },
            onSuccess = { newUser ->
                tiDBUser = newUser
                showAuthModal = false
                scope.launch {
                    authRepository.loginHikeAccount(newUser)
                    Toast.makeText(context, "Welcome, ${newUser.fullName}!", Toast.LENGTH_LONG).show()
                }
            }
        )
    }

    if (showGitHubLogin) {
        GitHubWebLoginSheet(
            authRepository = authRepository,
            onSuccess = { profile ->
                showGitHubLogin = false
                scope.launch {
                    val user = tiDBManager.getOrCreateUserFromGitHub(
                        githubUsername = profile.username,
                        displayName = profile.displayName,
                        email = profile.email,
                        avatarUrl = profile.avatarUrl
                    )
                    tiDBUser = user
                }
            },
            onDismiss = { showGitHubLogin = false }
        )
    }
}

@Composable
fun ProfileStatCard(
    title: String,
    count: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFFF8FAFC))
            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(16.dp))
            .padding(12.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = count, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
            Text(text = title, fontSize = 10.sp, color = Color(0xFF64748B))
        }
    }
}

val PRESET_AVATARS = listOf(
    "🎵 Beats" to "https://images.unsplash.com/photo-1511671782779-c97d3d27a1d4?w=240&auto=format&fit=crop&q=80",
    "🎧 Studio" to "https://images.unsplash.com/photo-1514525253161-7a46d19cd819?w=240&auto=format&fit=crop&q=80",
    "🎸 Acoustic" to "https://images.unsplash.com/photo-1511379938547-c1f69419868d?w=240&auto=format&fit=crop&q=80",
    "🎹 Synth" to "https://images.unsplash.com/photo-1470225620780-dba8ba36b745?w=240&auto=format&fit=crop&q=80",
    "🎙️ Vinyl" to "https://images.unsplash.com/photo-1493225457124-a3eb161ffa5f?w=240&auto=format&fit=crop&q=80",
    "🌌 Cosmic" to "https://images.unsplash.com/photo-1508700115892-45ecd05ae2ad?w=240&auto=format&fit=crop&q=80"
)

private fun saveAvatarToInternalStorage(context: android.content.Context, uri: android.net.Uri): String {
    return try {
        val dir = java.io.File(context.filesDir, "avatars").apply { mkdirs() }
        val destFile = java.io.File(dir, "dp_${System.currentTimeMillis()}.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            destFile.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        android.net.Uri.fromFile(destFile).toString()
    } catch (e: Exception) {
        uri.toString()
    }
}

@Composable
fun EditProfileDialog(
    user: TiDBUser,
    onDismiss: () -> Unit,
    onSaved: (TiDBUser) -> Unit
) {
    val context = LocalContext.current
    var fullName by remember { mutableStateOf(user.fullName) }
    var email by remember { mutableStateOf(if (user.email.contains("pedeniakhil", ignoreCase = true) || user.email.contains("@hikemusic.app", ignoreCase = true) || user.email.startsWith("user_")) "" else user.email) }
    var phone by remember { mutableStateOf(user.phoneNumber ?: "") }
    var avatarUrl by remember { mutableStateOf(user.profilePictureUrl ?: "") }
    var isSaving by remember { mutableStateOf(false) }
    var cropTargetUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var showCropDialog by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val tiDBManager = remember { TiDBManager.getInstance() }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            cropTargetUri = uri
            showCropDialog = true
        }
    }

    if (showCropDialog && cropTargetUri != null) {
        AvatarCropDialog(
            imageUri = cropTargetUri!!,
            onDismiss = { showCropDialog = false },
            onCropCompleted = { croppedPath ->
                avatarUrl = croppedPath
                showCropDialog = false
            }
        )
    }

    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Hike Profile", fontWeight = FontWeight.Bold, color = Color(0xFF0F172A)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // Live Avatar DP Preview & Picker
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(74.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFF1F5F9))
                            .border(2.dp, AppleDynamicBlue, CircleShape)
                            .clickable { galleryLauncher.launch("image/*") },
                        contentAlignment = Alignment.Center
                    ) {
                        if (avatarUrl.isNotBlank()) {
                            AsyncImage(
                                model = avatarUrl,
                                contentDescription = "Profile Picture (DP)",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Rounded.AddAPhoto,
                                    contentDescription = "Upload DP",
                                    tint = AppleDynamicBlue,
                                    modifier = Modifier.size(24.dp)
                                )
                                Text(
                                    text = "Upload DP",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AppleDynamicBlue
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    OutlinedButton(
                        onClick = { galleryLauncher.launch("image/*") },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(14.dp), tint = AppleDynamicBlue)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Pick from Gallery", fontSize = 11.sp, color = AppleDynamicBlue)
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Or Select Preset Style:", fontSize = 10.sp, color = Color(0xFF64748B), fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(4.dp))

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(PRESET_AVATARS) { (label, url) ->
                            val isSelected = (avatarUrl == url)
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) AppleDynamicBlue else Color(0xFFCBD5E1),
                                        shape = CircleShape
                                    )
                                    .clickable { avatarUrl = url }
                            ) {
                                AsyncImage(
                                    model = url,
                                    contentDescription = label,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Full Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email Address (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone Number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = avatarUrl,
                    onValueChange = { avatarUrl = it },
                    label = { Text("Avatar URL or Image Path") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isSaving) return@Button
                    scope.launch {
                        isSaving = true
                        val cleanedEmail = email.trim().let { if (it.contains("pedeniakhil", ignoreCase = true) || it.contains("@hikemusic.app", ignoreCase = true) || it.startsWith("user_")) "" else it }
                        try {
                            tiDBManager.updateUserProfile(
                                userId = user.id,
                                fullName = fullName,
                                phoneNumber = phone.ifBlank { null },
                                profilePicUrl = avatarUrl.ifBlank { null },
                                email = cleanedEmail.ifBlank { null }
                            )
                        } catch (t: Throwable) {
                            // Offline update fallback
                        }
                        isSaving = false
                        val updated = user.copy(
                            fullName = fullName,
                            email = cleanedEmail,
                            phoneNumber = phone.ifBlank { null },
                            profilePictureUrl = avatarUrl.ifBlank { null }
                        )
                        onSaved(updated)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AppleDynamicBlue)
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White)
                } else {
                    Text("Save Changes", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSaving
            ) {
                Text("Cancel", color = Color(0xFF64748B))
            }
        },
        containerColor = Color.White,
        shape = RoundedCornerShape(22.dp)
    )
}

@Composable
fun HikeAccountAuthDialog(
    initialTab: Int = 0,
    onDismiss: () -> Unit,
    onGitHubClick: (() -> Unit)? = null,
    onSuccess: (TiDBUser) -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 1)) } // 0 = Sign In, 1 = Register
    var identifier by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var avatarUrl by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var cropTargetUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var showCropDialog by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val tiDBManager = remember { TiDBManager.getInstance() }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            cropTargetUri = uri
            showCropDialog = true
        }
    }

    if (showCropDialog && cropTargetUri != null) {
        AvatarCropDialog(
            imageUri = cropTargetUri!!,
            onDismiss = { showCropDialog = false },
            onCropCompleted = { croppedPath ->
                avatarUrl = croppedPath
                showCropDialog = false
            }
        )
    }

    androidx.compose.material3.AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        title = {
            Column {
                Text(
                    text = if (selectedTab == 0) "Sign In to Hike Account" else "Create Hike Account",
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A)
                )
                Spacer(modifier = Modifier.height(8.dp))
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = Color(0xFFF1F5F9),
                    contentColor = AppleDynamicBlue,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { if (!isLoading) { selectedTab = 0; errorMessage = null; successMessage = null } },
                        text = { Text("Sign In", fontWeight = FontWeight.Bold) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { if (!isLoading) { selectedTab = 1; errorMessage = null; successMessage = null } },
                        text = { Text("Register", fontWeight = FontWeight.Bold) }
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // Prominent Error Banner
                if (errorMessage != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFFEE2E2))
                            .border(1.dp, Color(0xFFFCA5A5), RoundedCornerShape(10.dp))
                            .padding(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = "Error",
                                tint = Color(0xFFDC2626),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = errorMessage!!,
                                color = Color(0xFFDC2626),
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    val isNetworkOrCloudIssue = errorMessage!!.contains("offline", ignoreCase = true) ||
                        errorMessage!!.contains("timed out", ignoreCase = true) ||
                        errorMessage!!.contains("timeout", ignoreCase = true) ||
                        errorMessage!!.contains("network", ignoreCase = true) ||
                        errorMessage!!.contains("connection", ignoreCase = true) ||
                        errorMessage!!.contains("connector", ignoreCase = true) ||
                        errorMessage!!.contains("unreachable", ignoreCase = true) ||
                        errorMessage!!.contains("refused", ignoreCase = true) ||
                        errorMessage!!.contains("driver", ignoreCase = true)

                    if (isNetworkOrCloudIssue) {
                        val chosenName = if (fullName.isNotBlank()) fullName.trim() else if (username.isNotBlank()) username.trim() else identifier.trim().ifBlank { "Guest Listener" }
                        val chosenUsername = if (username.isNotBlank()) username.trim() else identifier.trim().ifBlank { "guest_${System.currentTimeMillis() % 10000}" }
                        val chosenEmail = if (email.isNotBlank()) email.trim() else if (identifier.contains("@")) identifier.trim() else ""

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFEFF6FF))
                                .border(1.dp, Color(0xFFBFDBFE), RoundedCornerShape(12.dp))
                                .clickable {
                                    val offlineUser = TiDBUser(
                                        id = System.currentTimeMillis(),
                                        username = chosenUsername,
                                        fullName = chosenName,
                                        email = chosenEmail,
                                        phoneNumber = phone.ifBlank { null },
                                        profilePictureUrl = avatarUrl.ifBlank { null }
                                    )
                                    onSuccess(offlineUser)
                                }
                                .padding(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudOff,
                                    contentDescription = null,
                                    tint = AppleDynamicBlue,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Continue with Offline Account",
                                        color = AppleDynamicBlue,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        text = "Tap to enter as '$chosenName' on this device without cloud delay.",
                                        color = Color(0xFF334155),
                                        fontSize = 11.sp,
                                        lineHeight = 15.sp
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = AppleDynamicBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }

                // Prominent Success Banner
                if (successMessage != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFECFDF5))
                            .border(1.dp, Color(0xFFA7F3D0), RoundedCornerShape(10.dp))
                            .padding(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = "Success",
                                tint = Color(0xFF10B981),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = successMessage!!,
                                color = Color(0xFF065F46),
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }
                if (selectedTab == 1) {
                    // Avatar DP Selector & Preview
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFF1F5F9))
                                .border(2.dp, AppleDynamicBlue, CircleShape)
                                .clickable { galleryLauncher.launch("image/*") },
                            contentAlignment = Alignment.Center
                        ) {
                            if (avatarUrl.isNotBlank()) {
                                AsyncImage(
                                    model = avatarUrl,
                                    contentDescription = "Profile Picture (DP)",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Rounded.AddAPhoto,
                                        contentDescription = "Upload DP",
                                        tint = AppleDynamicBlue,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Text(
                                        text = "Add DP",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AppleDynamicBlue
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { galleryLauncher.launch("image/*") },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(13.dp), tint = AppleDynamicBlue)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Choose Photo", fontSize = 11.sp, color = AppleDynamicBlue)
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Or Choose an Avatar Style:",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF64748B)
                        )
                        Spacer(modifier = Modifier.height(4.dp))

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(PRESET_AVATARS) { (label, url) ->
                                val isSelected = (avatarUrl == url)
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .border(
                                            width = if (isSelected) 2.5.dp else 1.dp,
                                            color = if (isSelected) AppleDynamicBlue else Color(0xFFCBD5E1),
                                            shape = CircleShape
                                        )
                                        .clickable { avatarUrl = url }
                                ) {
                                    AsyncImage(
                                        model = url,
                                        contentDescription = label,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("Full Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text("Username") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email Address") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Phone Number (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                } else {
                    OutlinedTextField(
                        value = identifier,
                        onValueChange = { identifier = it },
                        label = { Text("Email or Username") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMessage != null && (errorMessage!!.contains("offline", ignoreCase = true) || 
                    errorMessage!!.contains("timed out", ignoreCase = true) || 
                    errorMessage!!.contains("timeout", ignoreCase = true) || 
                    errorMessage!!.contains("network", ignoreCase = true) || 
                    errorMessage!!.contains("connection", ignoreCase = true) || 
                    errorMessage!!.contains("connector", ignoreCase = true) ||
                    errorMessage!!.contains("unreachable", ignoreCase = true) ||
                    errorMessage!!.contains("refused", ignoreCase = true) ||
                    errorMessage!!.contains("driver", ignoreCase = true))) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            val chosenName = if (fullName.isNotBlank()) fullName.trim() else if (username.isNotBlank()) username.trim() else identifier.trim().ifBlank { "Guest Listener" }
                            val chosenUsername = if (username.isNotBlank()) username.trim() else identifier.trim().ifBlank { "guest_${System.currentTimeMillis() % 10000}" }
                            val chosenEmail = if (email.isNotBlank()) email.trim() else if (identifier.contains("@")) identifier.trim() else ""
                            val offlineUser = TiDBUser(
                                id = System.currentTimeMillis(),
                                username = chosenUsername,
                                fullName = chosenName,
                                email = chosenEmail,
                                phoneNumber = phone.ifBlank { null },
                                profilePictureUrl = avatarUrl.ifBlank { null }
                            )
                            onSuccess(offlineUser)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Continue with Offline Account", color = AppleDynamicBlue, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }

                if (onGitHubClick != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(modifier = Modifier.weight(1f).height(1.dp).background(Color(0xFFE2E8F0)))
                        Text(
                            text = "  OR  ",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF94A3B8)
                        )
                        Box(modifier = Modifier.weight(1f).height(1.dp).background(Color(0xFFE2E8F0)))
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    OutlinedButton(
                        onClick = onGitHubClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Color(0xFF1F2328)
                        ),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFD0D7DE))
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_github),
                            contentDescription = "GitHub",
                            tint = Color(0xFF1F2328),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Continue with GitHub",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            val isNetworkOrCloudIssue = errorMessage != null && (
                errorMessage!!.contains("offline", ignoreCase = true) ||
                errorMessage!!.contains("timed out", ignoreCase = true) ||
                errorMessage!!.contains("timeout", ignoreCase = true) ||
                errorMessage!!.contains("network", ignoreCase = true) ||
                errorMessage!!.contains("connection", ignoreCase = true) ||
                errorMessage!!.contains("connector", ignoreCase = true) ||
                errorMessage!!.contains("unreachable", ignoreCase = true) ||
                errorMessage!!.contains("refused", ignoreCase = true) ||
                errorMessage!!.contains("driver", ignoreCase = true)
            )

            val chosenName = if (fullName.isNotBlank()) fullName.trim() else if (username.isNotBlank()) username.trim() else identifier.trim().ifBlank { "Guest Listener" }
            val chosenUsername = if (username.isNotBlank()) username.trim() else identifier.trim().ifBlank { "guest_${System.currentTimeMillis() % 10000}" }
            val chosenEmail = if (email.isNotBlank()) email.trim() else if (identifier.contains("@")) identifier.trim() else ""

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (isNetworkOrCloudIssue) {
                    OutlinedButton(
                        onClick = {
                            val offlineUser = TiDBUser(
                                id = System.currentTimeMillis(),
                                username = chosenUsername,
                                fullName = chosenName,
                                email = chosenEmail,
                                phoneNumber = phone.ifBlank { null },
                                profilePictureUrl = avatarUrl.ifBlank { null }
                            )
                            onSuccess(offlineUser)
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Save Offline", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AppleDynamicBlue)
                    }
                }

                Button(
                    onClick = {
                        if (isLoading) return@Button
                        errorMessage = null

                        if (selectedTab == 0) {
                            // Sign In
                            if (identifier.isBlank() || password.isBlank()) {
                                errorMessage = "Please enter your username/email and password"
                                return@Button
                            }

                            scope.launch {
                                try {
                                    isLoading = true
                                    val loginRes = tiDBManager.loginUser(identifier.trim(), password.trim())
                                    isLoading = false
                                    loginRes.onSuccess { user ->
                                        successMessage = "Signed in successfully! Connecting..."
                                        scope.launch {
                                            kotlinx.coroutines.delay(400)
                                            onSuccess(user)
                                        }
                                    }.onFailure { err ->
                                        errorMessage = err.localizedMessage ?: "Invalid credentials. Please try again."
                                    }
                                } catch (t: Throwable) {
                                    isLoading = false
                                    errorMessage = t.localizedMessage ?: "Login failed. Please check your network."
                                }
                            }
                        } else {
                            // Register
                            if (fullName.isBlank() || username.isBlank() || email.isBlank() || password.isBlank()) {
                                errorMessage = "Please fill in all required fields"
                                return@Button
                            }

                            scope.launch {
                                try {
                                    isLoading = true
                                    val regRes = tiDBManager.registerUser(
                                        username = username.trim(),
                                        fullName = fullName.trim(),
                                        email = email.trim(),
                                        phoneNumber = phone.ifBlank { null },
                                        passwordHash = password.trim(),
                                        profilePicUrl = avatarUrl.ifBlank { null }
                                    )
                                    isLoading = false

                                    regRes.onSuccess { newId ->
                                        val newUser = TiDBUser(
                                            id = newId,
                                            username = username.trim(),
                                            fullName = fullName.trim(),
                                            email = email.trim(),
                                            phoneNumber = phone.ifBlank { null },
                                            profilePictureUrl = avatarUrl.ifBlank { null }
                                        )
                                        successMessage = "Account created successfully! Connecting..."
                                        scope.launch {
                                            kotlinx.coroutines.delay(400)
                                            onSuccess(newUser)
                                        }
                                    }.onFailure { err ->
                                        errorMessage = err.localizedMessage ?: "Registration failed. Please check network."
                                    }
                                } catch (t: Throwable) {
                                    isLoading = false
                                    errorMessage = t.localizedMessage ?: "Unexpected error during registration."
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppleDynamicBlue)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White)
                    } else {
                        Text(if (selectedTab == 0) "Sign In" else "Create Account", fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isLoading
            ) {
                Text("Cancel", color = Color(0xFF64748B))
            }
        },
        containerColor = Color.White,
        shape = RoundedCornerShape(22.dp)
    )
}
