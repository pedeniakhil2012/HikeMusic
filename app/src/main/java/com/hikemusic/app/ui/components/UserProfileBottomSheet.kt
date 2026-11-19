package com.hikemusic.app.ui.components

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Tour
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.hikemusic.app.data.repository.AuthRepository
import com.hikemusic.app.data.sync.SyncRepository
import com.hikemusic.app.model.UserSession
import com.hikemusic.app.ui.theme.AppleDynamicBlue
import com.hikemusic.app.ui.theme.FrostSilver
import com.hikemusic.app.ui.theme.FrostWhite
import com.hikemusic.app.ui.theme.LiquidBorderCrisp
import com.hikemusic.app.ui.theme.LiquidDurationText
import com.hikemusic.app.ui.theme.LiquidPillBackground
import com.hikemusic.app.ui.theme.LiquidSurfaceDark
import kotlinx.coroutines.launch

private data class PresetAvatar(
    val name: String,
    val imageUrl: String,
    val gradient: List<Color>
)

private val PRESET_AVATARS = listOf(
    PresetAvatar(
        name = "Acoustic",
        imageUrl = "https://images.unsplash.com/photo-1511671782779-c97d3d27a1d4?w=256&h=256&fit=crop",
        gradient = listOf(Color(0xFFFF9966), Color(0xFFFF5E62))
    ),
    PresetAvatar(
        name = "DJ Beats",
        imageUrl = "https://images.unsplash.com/photo-1514525253161-7a46d19cd819?w=256&h=256&fit=crop",
        gradient = listOf(Color(0xFF7F00FF), Color(0xFFE100FF))
    ),
    PresetAvatar(
        name = "Electronic",
        imageUrl = "https://images.unsplash.com/photo-1470225620780-dba8ba36b745?w=256&h=256&fit=crop",
        gradient = listOf(Color(0xFF00C9FF), Color(0xFF92FE9D))
    ),
    PresetAvatar(
        name = "Neon Vinyl",
        imageUrl = "https://images.unsplash.com/photo-1518609878373-06d740f60d8b?w=256&h=256&fit=crop",
        gradient = listOf(Color(0xFFFC466B), Color(0xFF3F5EFB))
    ),
    PresetAvatar(
        name = "Headphones",
        imageUrl = "https://images.unsplash.com/photo-1508700115892-45ecd05ae2ad?w=256&h=256&fit=crop",
        gradient = listOf(Color(0xFF3A1C71), Color(0xFFD76D77))
    ),
    PresetAvatar(
        name = "Studio Mic",
        imageUrl = "https://images.unsplash.com/photo-1493225457124-a3eb161ffa5f?w=256&h=256&fit=crop",
        gradient = listOf(Color(0xFF11998E), Color(0xFF38EF7D))
    )
)

/**
 * Modern Apple Liquid Glass Profile Editor.
 * Allows entering custom display name and uploading/cropping/selecting a custom profile avatar.
 * Completely eliminates third-party logins, credentials, and complex auth flows.
 */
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

    val initialName = if (session.displayName.isNotBlank() && session.displayName != "Guest User") {
        session.displayName
    } else {
        ""
    }
    var nameInput by remember { mutableStateOf(initialName) }
    var avatarUrl by remember { mutableStateOf(session.avatarUrl ?: "") }
    var selectedImageUriForCrop by remember { mutableStateOf<Uri?>(null) }
    var showCropDialog by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }

    // System gallery picker for custom avatar photo
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedImageUriForCrop = uri
            showCropDialog = true
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = com.hikemusic.app.ui.theme.HikeTheme.colors.canvasElevated,
        scrimColor = Color(0x80000000),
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
                            .background(Color(0x330067D9))
                            .border(1.dp, Color(0x660067D9), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Your Profile",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = com.hikemusic.app.ui.theme.HikeTheme.colors.textPrimary
                        )
                        Text(
                            text = "Personalize your name and profile photo",
                            style = MaterialTheme.typography.bodySmall,
                            color = com.hikemusic.app.ui.theme.HikeTheme.colors.textSecondary
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(com.hikemusic.app.ui.theme.HikeTheme.colors.cardBackground)
                        .border(1.dp, com.hikemusic.app.ui.theme.HikeTheme.colors.cardBorder, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = com.hikemusic.app.ui.theme.HikeTheme.colors.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Avatar Preview & Upload Section (Glassy UI Panel)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(com.hikemusic.app.ui.theme.HikeTheme.colors.cardBackground)
                    .border(
                        1.dp,
                        com.hikemusic.app.ui.theme.HikeTheme.colors.cardBorder,
                        RoundedCornerShape(22.dp)
                    )
                    .padding(vertical = 20.dp, horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Circular Avatar with Clickable Camera Badge
                    Box(
                        modifier = Modifier.size(96.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (avatarUrl.isNotBlank()) {
                            AsyncImage(
                                model = avatarUrl,
                                contentDescription = "Profile Avatar",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(96.dp)
                                    .clip(CircleShape)
                                    .border(2.5.dp, AppleDynamicBlue, CircleShape)
                            )
                        } else {
                            val initial = nameInput.trim().firstOrNull()?.uppercase()
                            Box(
                                modifier = Modifier
                                    .size(96.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                Color(0x4D0067D9),
                                                Color(0x3310B981)
                                            )
                                        )
                                    )
                                    .border(2.dp, Color(0x660067D9), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!initial.isNullOrBlank()) {
                                    Text(
                                        text = initial,
                                        fontSize = 36.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.AccountCircle,
                                        contentDescription = "Avatar",
                                        tint = Color.White,
                                        modifier = Modifier.size(64.dp)
                                    )
                                }
                            }
                        }

                        // Camera badge button to upload custom photo
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .align(Alignment.BottomEnd)
                                .clip(CircleShape)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xFF0D7EFA), Color(0xFF0067D9))
                                    )
                                )
                                .border(1.5.dp, Color.White, CircleShape)
                                .clickable { photoPickerLauncher.launch("image/*") },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoCamera,
                                contentDescription = "Upload Photo",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Buttons to Upload or Remove custom photo
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { photoPickerLauncher.launch("image/*") },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF0067D9),
                                contentColor = Color.White
                            ),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                Brush.verticalGradient(
                                    listOf(Color.White.copy(alpha = 0.45f), Color.Transparent)
                                )
                            ),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                horizontal = 14.dp,
                                vertical = 8.dp
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoCamera,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = "Upload Photo", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        if (avatarUrl.isNotBlank()) {
                            OutlinedButton(
                                onClick = { avatarUrl = "" },
                                shape = RoundedCornerShape(12.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x40FF5C7A)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = Color(0xFFFF5C7A)
                                ),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                    horizontal = 12.dp,
                                    vertical = 8.dp
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = null,
                                    tint = Color(0xFFFF5C7A),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Remove",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFFFF5C7A)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Quick Preset Avatars
                    Text(
                        text = "OR CHOOSE A PRESET AVATAR",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        color = com.hikemusic.app.ui.theme.HikeTheme.colors.textSecondary,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp)
                    ) {
                        items(PRESET_AVATARS) { preset ->
                            val isSelected = avatarUrl == preset.imageUrl
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable { avatarUrl = preset.imageUrl }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(CircleShape)
                                        .border(
                                            width = if (isSelected) 2.5.dp else 1.dp,
                                            color = if (isSelected) Color(0xFF0067D9) else com.hikemusic.app.ui.theme.HikeTheme.colors.cardBorder,
                                            shape = CircleShape
                                        )
                                ) {
                                    AsyncImage(
                                        model = preset.imageUrl,
                                        contentDescription = preset.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = preset.name,
                                    fontSize = 10.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) Color(0xFF0067D9) else com.hikemusic.app.ui.theme.HikeTheme.colors.textSecondary
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Display Name Input Field
            Text(
                text = "DISPLAY NAME",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = com.hikemusic.app.ui.theme.HikeTheme.colors.textSecondary,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
            )

            OutlinedTextField(
                value = nameInput,
                onValueChange = { nameInput = it },
                placeholder = { Text("Enter your name", color = com.hikemusic.app.ui.theme.HikeTheme.colors.textTertiary, fontSize = 14.sp) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = AppleDynamicBlue,
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailingIcon = {
                    if (nameInput.isNotBlank()) {
                        IconButton(onClick = { nameInput = "" }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear",
                                tint = com.hikemusic.app.ui.theme.HikeTheme.colors.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AppleDynamicBlue,
                    unfocusedBorderColor = com.hikemusic.app.ui.theme.HikeTheme.colors.cardBorder,
                    focusedContainerColor = com.hikemusic.app.ui.theme.HikeTheme.colors.cardBackground,
                    unfocusedContainerColor = if (com.hikemusic.app.ui.theme.HikeTheme.colors.isLight) Color(0x0C000000) else Color(0x18FFFFFF),
                    focusedTextColor = com.hikemusic.app.ui.theme.HikeTheme.colors.textPrimary,
                    unfocusedTextColor = com.hikemusic.app.ui.theme.HikeTheme.colors.textPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Primary Save Profile Button (Glassy UI Prominent Blue Button)
            Button(
                onClick = {
                    val cleanName = nameInput.trim().ifBlank { "User" }
                    isSaving = true
                    scope.launch {
                        authRepository.updateCustomProfile(
                            name = cleanName,
                            avatarUrl = avatarUrl.takeIf { it.isNotBlank() }
                        )
                        isSaving = false
                        Toast.makeText(context, "Profile updated: $cleanName", Toast.LENGTH_SHORT).show()
                        onDismiss()
                    }
                },
                enabled = !isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.5f), Color.Transparent)
                    )
                ),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF0067D9),
                    contentColor = Color.White
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isSaving) "Saving..." else "Save Profile",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Subtle Reset Profile to Default (if customized)
            if (session.isLoggedIn) {
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TextButton(
                        onClick = {
                            scope.launch {
                                authRepository.logout()
                                nameInput = ""
                                avatarUrl = ""
                                Toast.makeText(context, "Profile reset to default", Toast.LENGTH_SHORT).show()
                                onDismiss()
                            }
                        }
                    ) {
                        Text(
                            text = "Reset Profile to Default",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFEF4444)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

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

    // Avatar Crop Dialog when a photo is selected from gallery
    if (showCropDialog && selectedImageUriForCrop != null) {
        AvatarCropDialog(
            imageUri = selectedImageUriForCrop!!,
            onDismiss = { showCropDialog = false },
            onCropCompleted = { croppedPath ->
                avatarUrl = croppedPath
                showCropDialog = false
                Toast.makeText(context, "Photo ready! Click Save Profile to apply.", Toast.LENGTH_SHORT).show()
            }
        )
    }
}
