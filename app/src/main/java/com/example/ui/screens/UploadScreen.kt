package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.data.VibexSampleClips
import com.example.ui.components.GlassChip
import com.example.ui.theme.CardStroke
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.theme.VibexAmber
import com.example.ui.theme.VibexCyan
import com.example.ui.theme.VibexError
import com.example.ui.theme.VibexPink
import com.example.util.copyMediaToAppStorage
import com.example.util.createTempVideoUri
import com.example.util.parseHashtags
import com.example.util.resolveCoverModel

@Composable
fun UploadScreen(
    isBusy: Boolean,
    onPublishVideo: (
        videoUrl: String,
        coverUrl: String,
        caption: String,
        hashtags: List<String>,
        musicTitle: String,
        visibility: String,
        onSuccess: () -> Unit
    ) -> Unit
) {
    val context = LocalContext.current
    var selectedVideoUrl by remember { mutableStateOf("") }
    var selectedVideoLabel by remember { mutableStateOf("") }
    var selectedCoverUrl by remember { mutableStateOf("res://img_cover_alula") }
    var caption by remember { mutableStateOf("") }
    var hashtagsRaw by remember { mutableStateOf("") }
    var musicTitle by remember { mutableStateOf("") }
    var visibility by remember { mutableStateOf("public") }
    var localError by remember { mutableStateOf<String?>(null) }
    var pendingCaptureUri by remember { mutableStateOf<Uri?>(null) }

    val galleryVideoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val saved = copyMediaToAppStorage(context, uri, "vid", "mp4") ?: uri.toString()
            selectedVideoUrl = saved
            selectedVideoLabel = "تم اختيار فيديو من المعرض"
            localError = null
        }
    }

    val coverImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val saved = copyMediaToAppStorage(context, uri, "cover", "jpg") ?: uri.toString()
            selectedCoverUrl = saved
        }
    }

    val captureVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CaptureVideo()
    ) { success ->
        val uri = pendingCaptureUri
        if (success && uri != null) {
            val saved = copyMediaToAppStorage(context, uri, "cam", "mp4") ?: uri.toString()
            selectedVideoUrl = saved
            selectedVideoLabel = "تم تسجيل فيديو بالكاميرا"
            localError = null
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = createTempVideoUri(context)
            pendingCaptureUri = uri
            captureVideoLauncher.launch(uri)
        } else {
            localError = context.getString(R.string.upload_camera_denied)
        }
    }

    val presetCovers = listOf(
        "res://img_cover_alula" to R.drawable.img_cover_alula,
        "res://img_cover_coffee" to R.drawable.img_cover_coffee,
        "res://img_cover_music" to R.drawable.img_cover_music,
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.statusBars)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = stringResource(R.string.upload_title),
            style = MaterialTheme.typography.headlineSmall,
            color = TextPrimary,
            fontWeight = FontWeight.Bold
        )

        // Video Source Selector Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = {
                    galleryVideoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = CharcoalSurface, contentColor = TextPrimary),
                border = androidx.compose.foundation.BorderStroke(1.dp, VibexPink.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(vertical = 14.dp, horizontal = 8.dp),
                modifier = Modifier
                    .testTag("upload_gallery_button")
                    .weight(1f)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.VideoLibrary, contentDescription = null, tint = VibexPink, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.height(6.dp))
                    Text(stringResource(R.string.upload_pick_gallery), style = MaterialTheme.typography.labelMedium)
                }
            }

            Button(
                onClick = {
                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                    if (granted) {
                        val uri = createTempVideoUri(context)
                        pendingCaptureUri = uri
                        captureVideoLauncher.launch(uri)
                    } else {
                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = CharcoalSurface, contentColor = TextPrimary),
                border = androidx.compose.foundation.BorderStroke(1.dp, VibexCyan.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(vertical = 14.dp, horizontal = 8.dp),
                modifier = Modifier
                    .testTag("upload_camera_button")
                    .weight(1f)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.Videocam, contentDescription = null, tint = VibexCyan, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.height(6.dp))
                    Text(stringResource(R.string.upload_record_camera), style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // Quick clip selection (great for testing & immediate streaming)
        OutlinedButton(
            onClick = {
                val clip = VibexSampleClips.clips.random()
                selectedVideoUrl = clip.videoUrl
                selectedCoverUrl = clip.coverResKey
                if (caption.isBlank()) caption = clip.titleAr
                if (hashtagsRaw.isBlank()) hashtagsRaw = clip.hashtags.joinToString("، ")
                if (musicTitle.isBlank()) musicTitle = clip.musicTitle
                selectedVideoLabel = "تم اختيار مقطع جاهز للبث السريع"
                localError = null
            },
            shape = RoundedCornerShape(14.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, CardStroke),
            modifier = Modifier
                .testTag("upload_use_demo_button")
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Icon(Icons.Filled.PlayCircle, contentDescription = null, tint = VibexCyan, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.upload_use_demo), color = TextSecondary, style = MaterialTheme.typography.labelLarge)
        }

        if (selectedVideoUrl.isNotBlank()) {
            Surface(
                color = VibexCyan.copy(alpha = 0.12f),
                shape = RoundedCornerShape(14.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, VibexCyan.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = VibexCyan, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = selectedVideoLabel.ifBlank { "الفيديو جاهز للنشر" },
                        color = TextPrimary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        // Cover Image Selector
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.upload_pick_cover),
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
                OutlinedButton(
                    onClick = {
                        coverImagePicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = RoundedCornerShape(50),
                    border = androidx.compose.foundation.BorderStroke(1.dp, CardStroke),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier
                        .testTag("upload_cover_picker_button")
                        .height(48.dp)
                ) {
                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, tint = VibexPink, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("من المعرض", color = TextPrimary, style = MaterialTheme.typography.labelSmall)
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(presetCovers, key = { it.first }) { (key, resId) ->
                    val isSelected = selectedCoverUrl == key
                    Box(
                        modifier = Modifier
                            .width(86.dp)
                            .aspectRatio(9f / 14f)
                            .clip(RoundedCornerShape(14.dp))
                            .border(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) VibexPink else CardStroke,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { selectedCoverUrl = key }
                    ) {
                        Image(
                            painter = painterResource(id = resId),
                            contentDescription = "صورة غلاف مقترحة",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                if (!selectedCoverUrl.startsWith("res://") && selectedCoverUrl.isNotBlank()) {
                    item {
                        Box(
                            modifier = Modifier
                                .width(86.dp)
                                .aspectRatio(9f / 14f)
                                .clip(RoundedCornerShape(14.dp))
                                .border(2.5.dp, VibexCyan, RoundedCornerShape(14.dp))
                        ) {
                            AsyncImage(
                                model = resolveCoverModel(selectedCoverUrl),
                                contentDescription = "الغلاف المختار",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
        }

        // Caption, Hashtags, Music
        OutlinedTextField(
            value = caption,
            onValueChange = { if (it.length <= 300) caption = it },
            label = { Text(stringResource(R.string.upload_caption_label)) },
            placeholder = { Text(stringResource(R.string.upload_caption_hint), color = TextTertiary) },
            minLines = 3,
            maxLines = 4,
            supportingText = { Text("${caption.length}/300", color = TextTertiary) },
            shape = RoundedCornerShape(16.dp),
            colors = uploadFieldColors(),
            modifier = Modifier
                .testTag("upload_caption_input")
                .fillMaxWidth()
        )

        OutlinedTextField(
            value = hashtagsRaw,
            onValueChange = { hashtagsRaw = it },
            label = { Text(stringResource(R.string.upload_hashtags_label)) },
            placeholder = { Text(stringResource(R.string.upload_hashtags_hint), color = TextTertiary) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = uploadFieldColors(),
            modifier = Modifier
                .testTag("upload_hashtags_input")
                .fillMaxWidth()
        )

        OutlinedTextField(
            value = musicTitle,
            onValueChange = { if (it.length <= 120) musicTitle = it },
            label = { Text(stringResource(R.string.upload_music_label)) },
            placeholder = { Text(stringResource(R.string.upload_music_hint), color = TextTertiary) },
            leadingIcon = { Icon(Icons.Filled.MusicNote, contentDescription = null, tint = VibexCyan) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = uploadFieldColors(),
            modifier = Modifier
                .testTag("upload_music_input")
                .fillMaxWidth()
        )

        // Visibility selector
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = stringResource(R.string.upload_visibility_label),
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassChip(
                    label = stringResource(R.string.upload_visibility_public),
                    selected = visibility == "public",
                    onClick = { visibility = "public" }
                )
                GlassChip(
                    label = stringResource(R.string.upload_visibility_private),
                    selected = visibility == "private",
                    onClick = { visibility = "private" }
                )
            }
        }

        // Honest Cloud Storage Note
        Surface(
            color = VibexAmber.copy(alpha = 0.1f),
            shape = RoundedCornerShape(14.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, VibexAmber.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(Icons.Filled.Info, contentDescription = null, tint = VibexAmber, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.upload_storage_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        if (localError != null) {
            Text(
                text = localError.orEmpty(),
                color = VibexError,
                style = MaterialTheme.typography.bodySmall
            )
        }

        Button(
            onClick = {
                if (selectedVideoUrl.isBlank()) {
                    localError = context.getString(R.string.upload_missing_video)
                    return@Button
                }
                localError = null
                onPublishVideo(
                    selectedVideoUrl,
                    selectedCoverUrl,
                    caption,
                    parseHashtags(hashtagsRaw),
                    musicTitle,
                    visibility
                ) {
                    selectedVideoUrl = ""
                    selectedVideoLabel = ""
                    caption = ""
                    hashtagsRaw = ""
                    musicTitle = ""
                }
            },
            enabled = !isBusy,
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(containerColor = VibexPink, contentColor = TextPrimary),
            modifier = Modifier
                .testTag("upload_publish_button")
                .fillMaxWidth()
                .height(54.dp)
        ) {
            if (isBusy) {
                CircularProgressIndicator(color = TextPrimary, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
            } else {
                Text(
                    text = stringResource(R.string.action_publish),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun uploadFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = VibexPink,
    unfocusedBorderColor = CardStroke,
    focusedContainerColor = CharcoalSurface,
    unfocusedContainerColor = CharcoalSurface,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedLabelColor = VibexCyan,
    unfocusedLabelColor = TextSecondary,
    cursorColor = VibexPink
)
