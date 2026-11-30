package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AppSettings
import com.example.model.AudioQuality
import com.example.model.PlayerStyle
import com.example.model.ThemeAccent
import com.example.model.UserProfile
import com.example.ui.components.ImageCropDialog
import com.example.ui.components.WaveArtwork
import com.example.ui.components.formatMinutesSummary
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentLavender
import com.example.ui.theme.AccentMonochrome
import com.example.ui.theme.AccentSage
import com.example.ui.theme.WaveBgTop
import com.example.ui.theme.WaveBorder
import com.example.ui.theme.WaveCard
import com.example.ui.theme.WaveCardElevated
import com.example.ui.theme.WaveDanger
import com.example.ui.theme.WaveTextMuted
import com.example.ui.theme.WaveTextPrimary
import com.example.ui.theme.WaveTextSecondary

private enum class CropTarget { AVATAR, BANNER }

@Composable
fun ProfileScreen(
    profile: UserProfile,
    settings: AppSettings,
    playlistsCount: Int,
    likedCount: Int,
    downloadsCount: Int,
    totalListeningTimeMs: Long,
    onUpdateProfile: (String, String, (Boolean, String) -> Unit) -> Unit,
    onAvatarSaved: (String) -> Unit,
    onBannerSaved: (String) -> Unit,
    onSelectPlayerStyle: (PlayerStyle) -> Unit,
    onSelectAccent: (ThemeAccent) -> Unit,
    onSelectAudioQuality: (AudioQuality) -> Unit,
    onToggleWifiOnly: (Boolean) -> Unit,
    onClearCache: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showEditDialog by remember { mutableStateOf(false) }
    var cropTarget by remember { mutableStateOf<CropTarget?>(null) }
    var pendingCropUri by remember { mutableStateOf<Uri?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) pendingCropUri = uri
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("profile_screen"),
        contentPadding = PaddingValues(bottom = 170.dp)
    ) {
        // Cover banner + overlapping circular profile avatar
        item {
            Box(modifier = Modifier.fillMaxWidth()) {
                // Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF2B2D38), Color(0xFF15151A))
                            )
                        )
                        .clickable {
                            cropTarget = CropTarget.BANNER
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                        .testTag("profile_banner")
                ) {
                    if (!profile.bannerPath.isNullOrBlank()) {
                        WaveArtwork(
                            model = profile.bannerPath,
                            contentDescription = "Profile cover banner",
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to Color.Transparent,
                                    1f to WaveBgTop.copy(alpha = 0.85f)
                                )
                            )
                    )
                    Surface(
                        onClick = {
                            cropTarget = CropTarget.BANNER
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        shape = RoundedCornerShape(50),
                        color = Color.Black.copy(alpha = 0.55f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .statusBarsPadding()
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.CameraAlt, null, tint = Color.White, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Cover", style = MaterialTheme.typography.labelMedium, color = Color.White)
                        }
                    }
                }

                // Overlapping Avatar + Edit button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(top = 138.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .clip(CircleShape)
                            .background(WaveCardElevated)
                            .border(3.dp, WaveBgTop, CircleShape)
                            .clickable {
                                cropTarget = CropTarget.AVATAR
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                            .testTag("profile_avatar"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!profile.avatarPath.isNullOrBlank()) {
                            WaveArtwork(
                                model = profile.avatarPath,
                                contentDescription = "Profile avatar",
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text(
                                text = profile.displayName.take(1).uppercase(),
                                style = MaterialTheme.typography.headlineLarge,
                                color = WaveTextPrimary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .offset(x = (-2).dp, y = (-2).dp)
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .border(2.dp, WaveBgTop, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.CameraAlt, "Change avatar", tint = Color.Black, modifier = Modifier.size(14.dp))
                        }
                    }

                    Surface(
                        onClick = { showEditDialog = true },
                        shape = RoundedCornerShape(50),
                        color = WaveCard,
                        border = androidx.compose.foundation.BorderStroke(1.dp, WaveBorder),
                        modifier = Modifier.testTag("edit_profile_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Edit, null, tint = WaveTextPrimary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Edit Profile", style = MaterialTheme.typography.labelLarge, color = WaveTextPrimary)
                        }
                    }
                }
            }

            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                Text(profile.displayName, style = MaterialTheme.typography.headlineMedium, color = WaveTextPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                Text(profile.bio, style = MaterialTheme.typography.bodyMedium, color = WaveTextSecondary)
            }
        }

        // Stats grid (Playlists, Liked Songs, Downloads, Listening Time)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatTile("Playlists", playlistsCount.toString(), Modifier.weight(1f))
                StatTile("Liked", likedCount.toString(), Modifier.weight(1f))
                StatTile("Offline", downloadsCount.toString(), Modifier.weight(1f))
                StatTile("Listened", formatMinutesSummary(totalListeningTimeMs), Modifier.weight(1f))
            }
        }

        // Player Style Switch with Live Preview
        item {
            Spacer(modifier = Modifier.height(16.dp))
            SectionHeader(title = "Player Style")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PlayerStylePreviewCard(
                    style = PlayerStyle.APPLE,
                    isSelected = settings.playerStyle == PlayerStyle.APPLE,
                    onClick = { onSelectPlayerStyle(PlayerStyle.APPLE) },
                    modifier = Modifier.weight(1f)
                )
                PlayerStylePreviewCard(
                    style = PlayerStyle.ANDROID,
                    isSelected = settings.playerStyle == PlayerStyle.ANDROID,
                    onClick = { onSelectPlayerStyle(PlayerStyle.ANDROID) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Theme Accent
        item {
            Spacer(modifier = Modifier.height(18.dp))
            SectionHeader(title = "Theme Accent")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ThemeAccent.entries.forEach { accent ->
                    val swatch = when (accent) {
                        ThemeAccent.MONOCHROME -> AccentMonochrome
                        ThemeAccent.AMBER -> AccentAmber
                        ThemeAccent.SAGE -> AccentSage
                        ThemeAccent.LAVENDER -> AccentLavender
                    }
                    val selected = settings.themeAccent == accent
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) WaveCardElevated else WaveCard)
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) swatch else WaveBorder,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable { onSelectAccent(accent) }
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(swatch)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = accent.displayName.split(" ").last(),
                            style = MaterialTheme.typography.labelSmall,
                            color = WaveTextPrimary,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Audio Quality & Offline Preferences
        item {
            Spacer(modifier = Modifier.height(18.dp))
            SectionHeader(title = "Audio & Downloads")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(WaveCard)
                    .border(1.dp, WaveBorder, RoundedCornerShape(20.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Streaming Quality", style = MaterialTheme.typography.titleSmall, color = WaveTextPrimary)
                AudioQuality.entries.forEach { q ->
                    val selected = settings.audioQuality == q
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) Color.White.copy(alpha = 0.08f) else Color.Transparent)
                            .clickable { onSelectAudioQuality(q) }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(q.label, style = MaterialTheme.typography.bodyMedium, color = WaveTextPrimary)
                            Text(q.detail, style = MaterialTheme.typography.bodySmall, color = WaveTextSecondary)
                        }
                        if (selected) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Download over Wi-Fi only", style = MaterialTheme.typography.bodyMedium, color = WaveTextPrimary)
                        Text("Prevent mobile data usage for offline tracks", style = MaterialTheme.typography.bodySmall, color = WaveTextSecondary)
                    }
                    Switch(
                        checked = settings.wifiOnlyDownloads,
                        onCheckedChange = onToggleWifiOnly,
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = Color.White),
                        modifier = Modifier.testTag("wifi_only_switch")
                    )
                }

                Surface(
                    onClick = onClearCache,
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.06f),
                    modifier = Modifier.fillMaxWidth().testTag("clear_cache_button")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Rounded.CleaningServices, null, tint = WaveTextPrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Clear Image & Temp Cache", style = MaterialTheme.typography.labelLarge, color = WaveTextPrimary)
                    }
                }
            }
        }

        // Legal Notice
        item {
            Spacer(modifier = Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.04f))
                    .border(1.dp, WaveBorder, RoundedCornerShape(16.dp))
                    .padding(14.dp)
            ) {
                Text(
                    text = stringResource(R.string.rights_notice),
                    style = MaterialTheme.typography.bodySmall,
                    color = WaveTextMuted
                )
            }
        }
    }

    if (showEditDialog) {
        EditProfileDialog(
            currentName = profile.displayName,
            currentBio = profile.bio,
            onDismiss = { showEditDialog = false },
            onSave = { name, bio ->
                onUpdateProfile(name, bio) { ok, _ ->
                    if (ok) showEditDialog = false
                }
            }
        )
    }

    val activeUri = pendingCropUri
    val activeTarget = cropTarget
    if (activeUri != null && activeTarget != null) {
        ImageCropDialog(
            sourceUri = activeUri,
            isCircular = activeTarget == CropTarget.AVATAR,
            aspectRatio = if (activeTarget == CropTarget.AVATAR) 1f else 16f / 9f,
            outputFileName = if (activeTarget == CropTarget.AVATAR) "profile_avatar" else "profile_banner",
            onDismiss = { pendingCropUri = null; cropTarget = null },
            onCropped = { path ->
                if (activeTarget == CropTarget.AVATAR) onAvatarSaved(path) else onBannerSaved(path)
                pendingCropUri = null
                cropTarget = null
            }
        )
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(WaveCard)
            .border(1.dp, WaveBorder, RoundedCornerShape(18.dp))
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = WaveTextPrimary, maxLines = 1)
        Spacer(modifier = Modifier.height(2.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = WaveTextSecondary, maxLines = 1)
    }
}

@Composable
private fun PlayerStylePreviewCard(
    style: PlayerStyle,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (isSelected) WaveCardElevated else WaveCard)
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) Color.White else WaveBorder,
                shape = RoundedCornerShape(20.dp)
            )
            .clickable(onClick = onClick)
            .padding(12.dp)
            .testTag("player_style_${style.name}")
    ) {
        // Live visual mini-preview of the player layout
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(112.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    if (style == PlayerStyle.APPLE) {
                        Brush.verticalGradient(listOf(Color(0xFF42525C), Color(0xFF16191D)))
                    } else {
                        Brush.verticalGradient(listOf(Color(0xFF332D3D), Color(0xFF131318)))
                    }
                )
                .padding(10.dp)
        ) {
            if (style == PlayerStyle.APPLE) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White.copy(alpha = 0.25f))
                    )
                    Box(modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.7f)))
                    Icon(Icons.Rounded.Pause, null, tint = Color.White, modifier = Modifier.size(18.dp))
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFC4B5FD).copy(alpha = 0.3f))
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.GraphicEq, null, tint = Color(0xFFC4B5FD), modifier = Modifier.size(16.dp))
                        Box(modifier = Modifier.weight(1f).height(3.dp).clip(RoundedCornerShape(50)).background(Color(0xFFC4B5FD)))
                    }
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFC4B5FD)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null, tint = Color.Black, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = style.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = WaveTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (isSelected) {
                Icon(Icons.Rounded.CheckCircle, "Selected", tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }
        Text(
            text = style.subtitle,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = WaveTextSecondary,
            maxLines = 2
        )
    }
}

@Composable
private fun EditProfileDialog(
    currentName: String,
    currentBio: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var name by remember { mutableStateOf(currentName) }
    var bio by remember { mutableStateOf(currentBio) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WaveCard,
        title = { Text("Edit Profile", color = WaveTextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("Display Name") },
                    singleLine = true,
                    isError = error != null
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text("Bio") },
                    maxLines = 3
                )
                if (error != null) {
                    Text(error!!, style = MaterialTheme.typography.bodySmall, color = WaveDanger)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().length < 2) {
                        error = "Display name must be at least 2 characters"
                    } else {
                        onSave(name.trim(), bio.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancel", color = WaveTextPrimary)
            }
        }
    )
}
