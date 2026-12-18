package com.example.ui.screens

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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.UiState
import com.example.data.UserPrivateSettings
import com.example.data.UserProfile
import com.example.data.VideoPost
import com.example.ui.components.VibexAvatar
import com.example.ui.theme.CardStroke
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.theme.VibexCyan
import com.example.ui.theme.VibexError
import com.example.ui.theme.VibexPink
import com.example.util.copyMediaToAppStorage
import com.example.util.formatCompactCountAr
import com.example.util.resolveCoverModel

@Composable
fun ProfileScreen(
    profileState: UiState<UserProfile?>,
    myVideosState: UiState<List<VideoPost>>,
    privateSettings: UserPrivateSettings?,
    isBusy: Boolean,
    onUpdateProfile: (String, String, String, String?, () -> Unit) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onOpenVideoInFeed: (VideoPost) -> Unit,
    onDeleteVideo: (VideoPost) -> Unit,
    onSignOut: () -> Unit,
    onGoToUpload: () -> Unit
) {
    var showEditDialog by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<VideoPost?>(null) }

    val profile = (profileState as? UiState.Success)?.data
    val videos = (myVideosState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.statusBars),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "@${profile?.username?.ifBlank { "vibex" } ?: "vibex"}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("profile_sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                        contentDescription = stringResource(R.string.action_sign_out),
                        tint = VibexError
                    )
                }
            }
        }

        item {
            if (profileState is UiState.Loading) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = VibexPink)
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    VibexAvatar(
                        avatarUrl = profile?.avatarUrl.orEmpty(),
                        displayName = profile?.displayName ?: "VIBEX",
                        size = 96.dp,
                        showGradientRing = true
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = profile?.displayName ?: "مبدع VIBEX",
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = profile?.bio?.ifBlank { "صانع محتوى على VIBEX ✨" } ?: "صانع محتوى على VIBEX ✨",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(18.dp))

                    // Stats row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(CharcoalSurface)
                            .border(1.dp, CardStroke, RoundedCornerShape(20.dp))
                            .padding(vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        StatColumn(formatCompactCountAr(profile?.followingCount ?: 0L), stringResource(R.string.profile_following))
                        Box(Modifier.width(1.dp).height(34.dp).background(CardStroke))
                        StatColumn(formatCompactCountAr(profile?.followersCount ?: 0L), stringResource(R.string.profile_followers))
                        Box(Modifier.width(1.dp).height(34.dp).background(CardStroke))
                        StatColumn(formatCompactCountAr(profile?.likesCount ?: 0L), stringResource(R.string.profile_likes))
                    }

                    Spacer(Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { showEditDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = VibexPink),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .testTag("profile_edit_button")
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.profile_edit), fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onGoToUpload,
                            shape = RoundedCornerShape(14.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, VibexCyan.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .testTag("profile_upload_button")
                                .height(48.dp)
                        ) {
                            Text(stringResource(R.string.nav_upload), color = VibexCyan, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Notifications toggle (private settings)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(CharcoalSurface)
                            .border(1.dp, CardStroke, RoundedCornerShape(16.dp))
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.profile_settings_notifications),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                        Switch(
                            checked = privateSettings?.notificationsEnabled ?: true,
                            onCheckedChange = onToggleNotifications,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = TextPrimary,
                                checkedTrackColor = VibexPink,
                                uncheckedThumbColor = TextTertiary,
                                uncheckedTrackColor = ElevatedSurface
                            ),
                            modifier = Modifier.testTag("profile_notifications_switch")
                        )
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(20.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.VideoLibrary, contentDescription = null, tint = VibexCyan, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${stringResource(R.string.profile_tab_videos)} (${videos.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = CardStroke)
            Spacer(Modifier.height(12.dp))
        }

        if (videos.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(36.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Outlined.VideoLibrary,
                        contentDescription = null,
                        tint = TextTertiary,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.profile_empty_videos),
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            val rows = videos.chunked(3)
            items(rows) { row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    row.forEach { video ->
                        ProfileVideoTile(
                            video = video,
                            onClick = { onOpenVideoInFeed(video) },
                            onDeleteClick = { deleteCandidate = video },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(3 - row.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }

    if (showEditDialog && profile != null) {
        EditProfileDialog(
            profile = profile,
            isBusy = isBusy,
            onDismiss = { showEditDialog = false },
            onSave = { name, username, bio, avatar ->
                onUpdateProfile(name, username, bio, avatar) {
                    showEditDialog = false
                }
            }
        )
    }

    deleteCandidate?.let { video ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            containerColor = CharcoalSurface,
            title = { Text(stringResource(R.string.feed_delete_confirm_title), color = TextPrimary) },
            text = { Text(stringResource(R.string.feed_delete_confirm_body), color = TextSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteVideo(video)
                    deleteCandidate = null
                }) {
                    Text(stringResource(R.string.action_delete), color = VibexError, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) {
                    Text(stringResource(R.string.action_cancel), color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun StatColumn(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
    }
}

@Composable
private fun ProfileVideoTile(
    video: VideoPost,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .testTag("profile_video_tile_${video.id}")
            .aspectRatio(9f / 13f)
            .clip(RoundedCornerShape(12.dp))
            .background(CharcoalSurface)
            .border(0.8.dp, CardStroke, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        val coverModel = resolveCoverModel(video.coverUrl)
        if (coverModel != null) {
            AsyncImage(
                model = coverModel,
                contentDescription = video.caption,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color(0xFF1F132A), Color(0xFF0E1D24)))),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = TextTertiary)
            }
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(0.55f to Color.Transparent, 1f to ObsidianBg.copy(alpha = 0.88f)))
        )
        if (video.visibility == "private") {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = "خاص",
                tint = TextPrimary,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(16.dp)
            )
        }
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "♥ ${formatCompactCountAr(video.likesCount)}",
                style = MaterialTheme.typography.labelSmall,
                color = TextPrimary,
                maxLines = 1
            )
            Text(
                text = "حذف",
                style = MaterialTheme.typography.labelSmall,
                color = VibexError,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onDeleteClick)
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun EditProfileDialog(
    profile: UserProfile,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String?) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(profile.displayName) }
    var username by remember { mutableStateOf(profile.username) }
    var bio by remember { mutableStateOf(profile.bio) }
    var avatarUrl by remember { mutableStateOf<String?>(null) }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            avatarUrl = copyMediaToAppStorage(context, uri, "avatar", "jpg") ?: uri.toString()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CharcoalSurface,
        title = {
            Text(
                text = stringResource(R.string.profile_edit_title),
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clickable {
                            avatarPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                    contentAlignment = Alignment.BottomCenter
                ) {
                    VibexAvatar(
                        avatarUrl = avatarUrl ?: profile.avatarUrl,
                        displayName = name,
                        size = 76.dp,
                        showGradientRing = true
                    )
                }
                TextButton(onClick = {
                    avatarPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                }) {
                    Text(stringResource(R.string.profile_avatar_change), color = VibexCyan)
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 50) name = it },
                    label = { Text(stringResource(R.string.profile_name_label)) },
                    singleLine = true,
                    colors = dialogFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = username,
                    onValueChange = { if (it.length <= 32) username = it.replace(" ", "") },
                    label = { Text(stringResource(R.string.profile_username_label)) },
                    singleLine = true,
                    colors = dialogFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { if (it.length <= 200) bio = it },
                    label = { Text(stringResource(R.string.profile_bio_label)) },
                    maxLines = 3,
                    colors = dialogFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, username, bio, avatarUrl) },
                enabled = !isBusy && name.isNotBlank() && username.trim().length >= 2,
                colors = ButtonDefaults.buttonColors(containerColor = VibexPink),
                modifier = Modifier.testTag("save_profile_button")
            ) {
                if (isBusy) CircularProgressIndicator(color = TextPrimary, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                else Text(stringResource(R.string.action_save), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = TextSecondary)
            }
        }
    )
}

@Composable
fun CreatorProfileDialog(
    creator: UserProfile,
    creatorVideos: List<VideoPost>,
    isSelf: Boolean,
    isFollowing: Boolean,
    onToggleFollow: () -> Unit,
    onOpenVideo: (VideoPost) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CharcoalSurface,
        title = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                VibexAvatar(
                    avatarUrl = creator.avatarUrl,
                    displayName = creator.displayName,
                    size = 76.dp,
                    showGradientRing = true
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = creator.displayName,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "@${creator.username}",
                    style = MaterialTheme.typography.labelMedium,
                    color = VibexCyan
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (creator.bio.isNotBlank()) {
                    Text(
                        text = creator.bio,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatColumn(formatCompactCountAr(creator.followingCount), stringResource(R.string.profile_following))
                    StatColumn(formatCompactCountAr(creator.followersCount), stringResource(R.string.profile_followers))
                    StatColumn(formatCompactCountAr(creator.likesCount), stringResource(R.string.profile_likes))
                }
                if (!isSelf) {
                    Button(
                        onClick = onToggleFollow,
                        colors = ButtonDefaults.buttonColors(containerColor = if (isFollowing) ElevatedSurface else VibexPink),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(
                            text = stringResource(if (isFollowing) R.string.feed_following_btn else R.string.feed_follow),
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                if (creatorVideos.isNotEmpty()) {
                    Text(
                        text = "أحدث الفيديوهات (${creatorVideos.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        modifier = Modifier.align(Alignment.Start)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        creatorVideos.take(3).forEach { vid ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(9f / 13f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ElevatedSurface)
                                    .clickable {
                                        onDismiss()
                                        onOpenVideo(vid)
                                    }
                            ) {
                                val model = resolveCoverModel(vid.coverUrl)
                                if (model != null) {
                                    AsyncImage(
                                        model = model,
                                        contentDescription = vid.caption,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Text(
                                    text = "♥ ${formatCompactCountAr(vid.likesCount)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .background(ObsidianBg.copy(alpha = 0.65f))
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close), color = VibexCyan, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun dialogFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = VibexPink,
    unfocusedBorderColor = CardStroke,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedLabelColor = VibexCyan,
    unfocusedLabelColor = TextSecondary,
    cursorColor = VibexPink
)
