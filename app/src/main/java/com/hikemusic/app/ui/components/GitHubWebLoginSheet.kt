package com.hikemusic.app.ui.components

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.hikemusic.app.R
import com.hikemusic.app.auth.UserSessionManager
import com.hikemusic.app.data.api.GitHubAccountFetcher
import com.hikemusic.app.data.api.GitHubAccountProfile
import com.hikemusic.app.data.repository.AuthRepository
import com.hikemusic.app.data.tidb.TiDBManager
import com.hikemusic.app.ui.theme.FrostSilver
import com.hikemusic.app.ui.theme.FrostWhite
import com.hikemusic.app.ui.theme.LiquidAccentCyan
import com.hikemusic.app.ui.theme.LiquidBorderCrisp
import com.hikemusic.app.ui.theme.LiquidBorderSubtle
import com.hikemusic.app.ui.theme.LiquidCanvas
import com.hikemusic.app.ui.theme.LiquidDurationText
import com.hikemusic.app.ui.theme.LiquidSurfaceDark
import com.hikemusic.app.ui.theme.TextPureWhite
import kotlinx.coroutines.launch

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GitHubWebLoginSheet(
    authRepository: AuthRepository,
    onSuccess: (GitHubAccountProfile) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val tiDBManager = remember { TiDBManager.getInstance() }

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Web Login, 1 = Quick Connect / Token
    var isLoading by remember { mutableStateOf(true) }
    var statusText by remember { mutableStateOf("Sign In with GitHub") }
    var isAuthenticating by remember { mutableStateOf(false) }
    var webViewInstance by remember { mutableStateOf<WebView?>(null) }
    var captured by remember { mutableStateOf(false) }

    // Quick Connect state
    var manualInput by remember { mutableStateOf("") }
    var isTokenMode by remember { mutableStateOf(false) }
    var isVerifyingManual by remember { mutableStateOf(false) }
    var manualError by remember { mutableStateOf<String?>(null) }
    var verifiedProfile by remember { mutableStateOf<GitHubAccountProfile?>(null) }

    fun completeLogin(profile: GitHubAccountProfile, token: String? = null) {
        scope.launch {
            try {
                // 1. Sync / Save into TiDB Cloud Database
                tiDBManager.getOrCreateUserFromGitHub(
                    githubUsername = profile.username,
                    displayName = profile.displayName,
                    email = profile.email,
                    avatarUrl = profile.avatarUrl
                )
            } catch (_: Exception) {}

            // 2. Persist in local AuthRepository
            authRepository.connectGitHub(
                username = profile.username,
                displayName = profile.displayName,
                avatarUrl = profile.avatarUrl,
                email = profile.email,
                token = token
            )

            // 3. Update UserSessionManager
            UserSessionManager.getInstance(context).saveGitHubSession(
                username = profile.username,
                displayName = profile.displayName,
                avatarUrl = profile.avatarUrl,
                email = profile.email,
                token = token
            )

            Toast.makeText(context, "Welcome, ${profile.displayName} (@${profile.username})!", Toast.LENGTH_SHORT).show()
            onSuccess(profile)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = LiquidCanvas,
        scrimColor = Color(0xB3000000),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            // Header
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
                            .background(Color(0xFF24292F))
                            .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_github),
                            contentDescription = "GitHub",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = statusText,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPureWhite
                        )
                        Text(
                            text = if (isAuthenticating) "Linking profile & TiDB cloud..." else "Official GitHub account integration",
                            fontSize = 11.sp,
                            color = LiquidDurationText
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isAuthenticating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = LiquidAccentCyan,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    if (selectedTab == 0) {
                        IconButton(onClick = { webViewInstance?.reload() }) {
                            Icon(imageVector = Icons.Rounded.Refresh, contentDescription = "Reload", tint = FrostSilver)
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Rounded.Close, contentDescription = "Close", tint = FrostSilver)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Tab selector (Web Login vs. Quick Connect)
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = LiquidSurfaceDark,
                contentColor = LiquidAccentCyan,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = LiquidAccentCyan
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, LiquidBorderSubtle, RoundedCornerShape(12.dp))
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Web Sign-In", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Quick / Token", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                )
            }

            if (selectedTab == 0 && isLoading) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    color = LiquidAccentCyan,
                    trackColor = LiquidSurfaceDark
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (selectedTab == 0) {
                // WEB LOGIN VIEW
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White)
                ) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                webViewInstance = this
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.userAgentString =
                                    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"
                                CookieManager.getInstance().setAcceptCookie(true)
                                CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

                                webViewClient = object : WebViewClient() {
                                    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                        isLoading = true
                                        checkGitHubSession(url)
                                    }

                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        isLoading = false
                                        checkGitHubSession(url)
                                    }

                                    private fun checkGitHubSession(url: String?) {
                                        if (captured) return
                                        val cookieManager = CookieManager.getInstance()
                                        val cookies = cookieManager.getCookie("https://github.com") ?: ""

                                        val detectedUsername = GitHubAccountFetcher.extractUsernameFromCookies(cookies)
                                            ?: url?.let { GitHubAccountFetcher.extractUsernameFromUrl(it) }

                                        if (!detectedUsername.isNullOrBlank() && !detectedUsername.equals("login", ignoreCase = true) && !detectedUsername.equals("session", ignoreCase = true)) {
                                            captured = true
                                            isAuthenticating = true
                                            statusText = "Syncing @$detectedUsername..."

                                            scope.launch {
                                                val profileRes = GitHubAccountFetcher.fetchProfileByUsername(detectedUsername)
                                                profileRes.onSuccess { profile ->
                                                    completeLogin(profile)
                                                }.onFailure {
                                                    // Fallback minimal profile
                                                    val minimal = GitHubAccountProfile(
                                                        username = detectedUsername,
                                                        displayName = detectedUsername,
                                                        avatarUrl = "https://github.com/identicons/$detectedUsername.png"
                                                    )
                                                    completeLogin(minimal)
                                                }
                                            }
                                        }
                                    }
                                }
                                loadUrl("https://github.com/login")
                            }
                        }
                    )
                }
            } else {
                // QUICK CONNECT / PAT VIEW
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(LiquidSurfaceDark)
                            .border(1.dp, LiquidBorderCrisp, RoundedCornerShape(16.dp))
                            .padding(16.dp)
                    ) {
                        Column {
                            Text(
                                text = if (isTokenMode) "Personal Access Token (PAT)" else "GitHub Handle / Username",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = FrostWhite
                            )
                            Text(
                                text = if (isTokenMode) "Enter token with 'read:user' or 'user:email' scope for full private sync." else "Enter any public GitHub handle (e.g. pedeniakhil2012 or octocat) for instant login.",
                                fontSize = 11.sp,
                                color = LiquidDurationText
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            OutlinedTextField(
                                value = manualInput,
                                onValueChange = {
                                    manualInput = it
                                    manualError = null
                                    verifiedProfile = null
                                },
                                placeholder = {
                                    Text(
                                        text = if (isTokenMode) "ghp_xxxxxxxxxxxx" else "e.g. octocat",
                                        color = LiquidDurationText
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (isTokenMode) Icons.Rounded.VpnKey else Icons.Rounded.Person,
                                        contentDescription = null,
                                        tint = LiquidAccentCyan
                                    )
                                },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = LiquidAccentCyan,
                                    unfocusedBorderColor = LiquidBorderSubtle,
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    cursorColor = LiquidAccentCyan
                                ),
                                shape = RoundedCornerShape(12.dp)
                            )

                            if (manualError != null) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = manualError!!,
                                    color = Color(0xFFEF4444),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                androidx.compose.material3.TextButton(
                                    onClick = {
                                        isTokenMode = !isTokenMode
                                        manualInput = ""
                                        verifiedProfile = null
                                        manualError = null
                                    }
                                ) {
                                    Text(
                                        text = if (isTokenMode) "Switch to Username" else "Use Personal Token",
                                        fontSize = 11.sp,
                                        color = LiquidAccentCyan
                                    )
                                }

                                Button(
                                    onClick = {
                                        if (manualInput.isBlank()) {
                                            manualError = "Please enter a valid GitHub ${if (isTokenMode) "token" else "username"}"
                                            return@Button
                                        }
                                        isVerifyingManual = true
                                        manualError = null
                                        scope.launch {
                                            val res = if (isTokenMode) {
                                                GitHubAccountFetcher.fetchProfileByToken(manualInput.trim())
                                            } else {
                                                GitHubAccountFetcher.fetchProfileByUsername(manualInput.trim())
                                            }
                                            isVerifyingManual = false
                                            res.onSuccess { profile ->
                                                verifiedProfile = profile
                                            }.onFailure { err ->
                                                manualError = err.localizedMessage ?: "Unable to find GitHub user."
                                            }
                                        }
                                    },
                                    enabled = !isVerifyingManual && manualInput.isNotBlank(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = LiquidAccentCyan)
                                ) {
                                    if (isVerifyingManual) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.Black, strokeWidth = 2.dp)
                                    } else {
                                        Text("Find Profile", fontWeight = FontWeight.Bold, color = Color.Black, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }

                    // Live Verified Profile Preview Card
                    AnimatedVisibility(
                        visible = verifiedProfile != null,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        val prof = verifiedProfile
                        if (prof != null) {
                            Column(modifier = Modifier.padding(top = 16.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(Color(0xFF161B22))
                                        .border(1.dp, Color(0xFF30363D), RoundedCornerShape(18.dp))
                                        .padding(16.dp)
                                    ) {
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            AsyncImage(
                                                model = prof.avatarUrl,
                                                contentDescription = prof.displayName,
                                                modifier = Modifier
                                                    .size(56.dp)
                                                    .clip(CircleShape)
                                                    .border(1.5.dp, LiquidAccentCyan, CircleShape),
                                                contentScale = ContentScale.Crop
                                            )
                                            Spacer(modifier = Modifier.width(14.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = prof.displayName,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 16.sp,
                                                    color = Color.White
                                                )
                                                Text(
                                                    text = "@${prof.username}",
                                                    fontSize = 12.sp,
                                                    color = Color(0xFF8B949E)
                                                )
                                                if (!prof.email.isNullOrBlank()) {
                                                    Text(
                                                        text = prof.email,
                                                        fontSize = 11.sp,
                                                        color = LiquidDurationText
                                                    )
                                                }
                                            }
                                        }

                                        if (!prof.bio.isNullOrBlank()) {
                                            Spacer(modifier = Modifier.height(10.dp))
                                            Text(
                                                text = prof.bio,
                                                fontSize = 11.sp,
                                                color = Color(0xFFC9D1D9),
                                                lineHeight = 15.sp
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(12.dp))

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(Color(0xFF21262D))
                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                            ) {
                                                Text(
                                                    text = "${prof.publicRepos} Repos",
                                                    fontSize = 10.sp,
                                                    color = Color(0xFF8B949E),
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(Color(0xFF21262D))
                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                            ) {
                                                Text(
                                                    text = "${prof.followers} Followers",
                                                    fontSize = 10.sp,
                                                    color = Color(0xFF8B949E),
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(16.dp))

                                        Button(
                                            onClick = {
                                                val token = if (isTokenMode) manualInput.trim() else null
                                                completeLogin(prof, token)
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(46.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color(0xFF238636),
                                                contentColor = Color.White
                                            )
                                        ) {
                                            Icon(imageVector = Icons.Rounded.Done, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Confirm & Sign In as @${prof.username}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
