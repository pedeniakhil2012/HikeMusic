package com.hikemusic.app.ui.components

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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Link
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hikemusic.app.data.repository.MusicRepository
import com.hikemusic.app.model.Playlist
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
fun CreatePlaylistBottomSheet(
    repository: MusicRepository,
    onPlaylistCreated: (Playlist) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    var isImportMode by remember { mutableStateOf(false) }
    var playlistTitle by remember { mutableStateOf("") }
    var youtubeUrl by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun executeCreate() {
        if (isImportMode) {
            if (youtubeUrl.isBlank()) {
                errorMessage = "Please enter a valid YouTube link or ID"
                return
            }
            isLoading = true
            errorMessage = null
            scope.launch {
                val res = repository.importYouTubePlaylist(youtubeUrl)
                isLoading = false
                res.onSuccess { pl ->
                    onPlaylistCreated(pl)
                    onDismiss()
                }.onFailure { err ->
                    errorMessage = err.localizedMessage ?: "Failed to import playlist"
                }
            }
        } else {
            if (playlistTitle.isBlank()) {
                errorMessage = "Please enter a playlist name"
                return
            }
            val newPl = Playlist(
                id = "custom_${System.currentTimeMillis()}",
                title = playlistTitle.trim(),
                description = "Created in HikeMusic",
                coverUrl = "https://images.unsplash.com/photo-1511671782779-c97d3d27a1d4?w=400&q=80",
                trackCount = 0,
                tracks = emptyList()
            )
            scope.launch {
                repository.savePlaylist(newPl)
                onPlaylistCreated(newPl)
                onDismiss()
            }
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(LiquidAccentGlow)
                            .border(1.dp, LiquidBorderCrisp, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isImportMode) Icons.Rounded.Link else Icons.Rounded.Add,
                            contentDescription = null,
                            tint = LiquidAccentCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = if (isImportMode) "Import YouTube Playlist" else "Create New Playlist",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPureWhite
                        )
                        Text(
                            text = if (isImportMode) "Sync existing playlist by URL" else "Organize your favorite music",
                            fontSize = 12.sp,
                            color = LiquidDurationText
                        )
                    }
                }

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

            // Switch Mode Tabs (Create New vs Import YouTube)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(LiquidPillBackground)
                    .padding(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (!isImportMode) LiquidAccentGlow else Color.Transparent)
                        .clickable {
                            isImportMode = false
                            errorMessage = null
                        }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "New Playlist",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (!isImportMode) FrostWhite else LiquidDurationText
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isImportMode) LiquidAccentGlow else Color.Transparent)
                        .clickable {
                            isImportMode = true
                            errorMessage = null
                        }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Import YouTube",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isImportMode) FrostWhite else LiquidDurationText
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            if (!isImportMode) {
                OutlinedTextField(
                    value = playlistTitle,
                    onValueChange = {
                        playlistTitle = it
                        errorMessage = null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp)),
                    placeholder = {
                        Text("Playlist Name (e.g., Midnight Vibes)", color = LiquidDurationText, fontSize = 13.sp)
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = FrostWhite,
                        unfocusedTextColor = FrostSilver,
                        focusedContainerColor = LiquidSurfaceDark,
                        unfocusedContainerColor = LiquidSurfaceDark,
                        focusedBorderColor = LiquidAccentCyan,
                        unfocusedBorderColor = LiquidBorderSubtle
                    ),
                    singleLine = true
                )
            } else {
                OutlinedTextField(
                    value = youtubeUrl,
                    onValueChange = {
                        youtubeUrl = it
                        errorMessage = null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp)),
                    placeholder = {
                        Text("Paste YouTube playlist URL or ID...", color = LiquidDurationText, fontSize = 13.sp)
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = FrostWhite,
                        unfocusedTextColor = FrostSilver,
                        focusedContainerColor = LiquidSurfaceDark,
                        unfocusedContainerColor = LiquidSurfaceDark,
                        focusedBorderColor = LiquidAccentCyan,
                        unfocusedBorderColor = LiquidBorderSubtle
                    ),
                    singleLine = true
                )
            }

            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = errorMessage!!,
                    color = Color(0xFFF87171),
                    fontSize = 12.sp
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Action Button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(LiquidAccentGlow)
                    .border(1.dp, LiquidAccentCyan.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                    .clickable(enabled = !isLoading) { executeCreate() }
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = FrostWhite,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Text(
                        text = if (isImportMode) "Import Playlist" else "Create Playlist",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = FrostWhite
                    )
                }
            }
        }
    }
}
