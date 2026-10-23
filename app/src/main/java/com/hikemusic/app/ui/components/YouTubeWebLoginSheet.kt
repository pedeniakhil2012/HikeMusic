package com.hikemusic.app.ui.components

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.hikemusic.app.auth.UserSessionManager
import com.hikemusic.app.data.api.YouTubeAccountFetcher
import com.hikemusic.app.data.repository.AuthRepository
import com.hikemusic.app.ui.theme.FrostSilver
import com.hikemusic.app.ui.theme.LiquidAccentCyan
import com.hikemusic.app.ui.theme.LiquidCanvas
import com.hikemusic.app.ui.theme.LiquidDurationText
import com.hikemusic.app.ui.theme.LiquidSurfaceDark
import com.hikemusic.app.ui.theme.TextPureWhite
import kotlinx.coroutines.launch

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YouTubeWebLoginSheet(
    authRepository: AuthRepository,
    onSuccess: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var isLoading by remember { mutableStateOf(true) }
    var statusText by remember { mutableStateOf("Sign In to YouTube / Google Account") }
    var isAuthenticating by remember { mutableStateOf(false) }
    var webViewInstance by remember { mutableStateOf<WebView?>(null) }
    var captured by remember { mutableStateOf(false) }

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
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = statusText,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPureWhite
                    )
                    Text(
                        text = if (isAuthenticating) "Fetching official Google account name & avatar..." else "HikeMusic will extract your real account details securely.",
                        fontSize = 11.sp,
                        color = LiquidDurationText
                    )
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
                    IconButton(onClick = { webViewInstance?.reload() }) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Reload",
                            tint = FrostSilver
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = FrostSilver
                        )
                    }
                }
            }

            if (isLoading) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    color = LiquidAccentCyan,
                    trackColor = LiquidSurfaceDark
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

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
                                    checkCookies(url)
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    isLoading = false
                                    checkCookies(url)
                                }

                                private fun checkCookies(url: String?) {
                                    if (captured) return
                                    val cookieManager = CookieManager.getInstance()
                                    val youtubeCookie = cookieManager.getCookie("https://youtube.com") ?: ""
                                    val musicCookie = cookieManager.getCookie("https://music.youtube.com") ?: ""
                                    val currentCookie = url?.let { cookieManager.getCookie(it) } ?: ""

                                    val combinedCookies = listOf(youtubeCookie, musicCookie, currentCookie)
                                        .filter { it.isNotBlank() }
                                        .joinToString("; ")

                                    val hasSapisid = combinedCookies.contains("SAPISID") || combinedCookies.contains("__Secure-3PAPISID")
                                    val hasLoginInfo = combinedCookies.contains("LOGIN_INFO") || combinedCookies.contains("SSID")

                                    if (hasSapisid && hasLoginInfo) {
                                        captured = true
                                        isAuthenticating = true
                                        statusText = "Syncing Google Account..."

                                        scope.launch {
                                            // Call YouTube InnerTube API endpoint to fetch actual Google name & profile picture
                                            val profile = YouTubeAccountFetcher.fetchAccountProfile(combinedCookies)
                                            val displayName = profile?.displayName ?: "Google Account"
                                            val avatarUrl = profile?.avatarUrl
                                            val email = profile?.emailOrHandle ?: "Google Account Connected"

                                            // Save into UserSessionManager and AuthRepository
                                            UserSessionManager.getInstance(context).saveSession(
                                                displayName = displayName,
                                                avatarUrl = avatarUrl,
                                                email = email,
                                                cookie = combinedCookies
                                            )
                                            authRepository.connectWithCookie(
                                                cookieString = combinedCookies,
                                                displayName = displayName,
                                                avatarUrl = avatarUrl,
                                                email = email
                                            )

                                            onSuccess()
                                        }
                                    }
                                }
                            }
                            // 1. Open a secure full-screen WebView loading https://accounts.google.com/ServiceLogin?service=youtube
                            loadUrl("https://accounts.google.com/ServiceLogin?service=youtube")
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
