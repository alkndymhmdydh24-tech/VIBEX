package com.example.ui.components

import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.view.Surface
import android.view.TextureView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.ui.theme.CardStroke
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextTertiary
import com.example.ui.theme.VibexCyan
import com.example.ui.theme.VibexPink
import com.example.util.resolveCoverModel
import com.example.util.resolveRawVideoResId

enum class VibexTab(
    val routeTag: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", "الرئيسية", Icons.Filled.Home, Icons.Outlined.Home),
    DISCOVER("discover", "استكشف", Icons.Filled.Explore, Icons.Outlined.Explore),
    UPLOAD("upload", "نشر", Icons.Filled.Add, Icons.Filled.Add),
    INBOX("inbox", "الوارد", Icons.Filled.Inbox, Icons.Outlined.Inbox),
    PROFILE("profile", "حسابي", Icons.Filled.Person, Icons.Outlined.Person),
}

@Composable
fun VibexWordmark(
    fontSize: TextUnit = 32.sp,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Text(
            text = "VIBEX",
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = fontSize,
            letterSpacing = 2.sp,
            color = VibexCyan.copy(alpha = 0.85f),
            modifier = Modifier.offset(x = (-2).dp, y = (-1).dp)
        )
        Text(
            text = "VIBEX",
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = fontSize,
            letterSpacing = 2.sp,
            color = VibexPink.copy(alpha = 0.85f),
            modifier = Modifier.offset(x = 2.dp, y = 1.dp)
        )
        Text(
            text = "VIBEX",
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = fontSize,
            letterSpacing = 2.sp,
            color = TextPrimary
        )
    }
}

@Composable
fun VibexAvatar(
    avatarUrl: String,
    displayName: String,
    size: Dp = 48.dp,
    showGradientRing: Boolean = false,
    modifier: Modifier = Modifier
) {
    val ringModifier = if (showGradientRing) {
        Modifier
            .border(
                width = 2.dp,
                brush = Brush.linearGradient(listOf(VibexPink, VibexCyan)),
                shape = CircleShape
            )
            .padding(2.dp)
    } else {
        Modifier.border(1.dp, CardStroke, CircleShape)
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .then(ringModifier)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF2B1324), Color(0xFF102830))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        val model = resolveCoverModel(avatarUrl)
        if (model != null) {
            AsyncImage(
                model = model,
                contentDescription = "صورة $displayName",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val initial = displayName.trim().firstOrNull()?.toString() ?: "V"
            Text(
                text = initial,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        }
    }
}

@Composable
fun SpinningMusicDisc(
    isPlaying: Boolean,
    coverUrl: String,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "disc_spin")
    val angle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "disc_angle"
    )
    Box(
        modifier = modifier
            .size(48.dp)
            .rotate(if (isPlaying) angle else 0f)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(Color(0xFF2C2C3A), Color(0xFF0A0A0F), Color(0xFF1E1E2A))
                )
            )
            .border(2.dp, Color(0xFF323244), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        val model = resolveCoverModel(coverUrl)
        if (model != null) {
            AsyncImage(
                model = model,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
            )
        } else {
            Icon(
                imageVector = Icons.Filled.MusicNote,
                contentDescription = null,
                tint = VibexCyan,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun DoubleTapHeartBurst(
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (visible) 1.25f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "heart_scale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (visible) 0.95f else 0f,
        animationSpec = tween(durationMillis = if (visible) 140 else 280),
        label = "heart_alpha"
    )
    if (alpha > 0.01f) {
        Icon(
            imageVector = Icons.Filled.Favorite,
            contentDescription = null,
            tint = VibexPink,
            modifier = modifier
                .size(104.dp)
                .scale(scale)
                .alpha(alpha)
        )
    }
}

@Composable
fun VibexVideoPlayerSurface(
    videoUrl: String,
    coverUrl: String,
    isActive: Boolean,
    isPlaying: Boolean,
    isMuted: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var isAppForeground by remember { mutableStateOf(true) }
    var isVideoReady by remember(videoUrl) { mutableStateOf(false) }
    var mediaPlayerRef by remember(videoUrl) { mutableStateOf<MediaPlayer?>(null) }
    var surfaceRef by remember(videoUrl) { mutableStateOf<Surface?>(null) }
    var videoWidth by remember(videoUrl) { mutableIntStateOf(0) }
    var videoHeight by remember(videoUrl) { mutableIntStateOf(0) }
    var textureViewRef by remember(videoUrl) { mutableStateOf<TextureView?>(null) }

    fun releasePlayer() {
        isVideoReady = false
        mediaPlayerRef?.let { mp ->
            try {
                mp.setOnPreparedListener(null)
                mp.setOnErrorListener(null)
                mp.setOnVideoSizeChangedListener(null)
                mp.reset()
            } catch (_: Exception) { }
            try {
                mp.release()
            } catch (_: Exception) { }
        }
        mediaPlayerRef = null
        surfaceRef?.let { s ->
            try {
                s.release()
            } catch (_: Exception) { }
        }
        surfaceRef = null
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isAppForeground = true
                Lifecycle.Event.ON_PAUSE -> {
                    isAppForeground = false
                    try {
                        mediaPlayerRef?.pause()
                    } catch (_: Exception) { }
                }
                Lifecycle.Event.ON_STOP -> {
                    isAppForeground = false
                    releasePlayer()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun applyCenterCrop(view: TextureView?, vw: Int, vh: Int) {
        if (view == null || vw <= 0 || vh <= 0) return
        val viewWidth = view.width.toFloat()
        val viewHeight = view.height.toFloat()
        if (viewWidth <= 0f || viewHeight <= 0f) return
        val videoRatio = vw.toFloat() / vh.toFloat()
        val viewRatio = viewWidth / viewHeight
        val scaleX: Float
        val scaleY: Float
        if (videoRatio > viewRatio) {
            scaleX = videoRatio / viewRatio
            scaleY = 1f
        } else {
            scaleX = 1f
            scaleY = viewRatio / videoRatio
        }
        val matrix = Matrix()
        matrix.setScale(scaleX, scaleY, viewWidth / 2f, viewHeight / 2f)
        view.setTransform(matrix)
    }

    LaunchedEffect(isActive, isPlaying, isMuted, isVideoReady, isAppForeground) {
        val mp = mediaPlayerRef ?: return@LaunchedEffect
        try {
            val vol = if (isMuted) 0f else 1f
            mp.setVolume(vol, vol)
            if (isActive && isPlaying && isVideoReady && isAppForeground) {
                if (!mp.isPlaying) mp.start()
            } else {
                if (mp.isPlaying) mp.pause()
            }
        } catch (_: IllegalStateException) {
            // Player was released during fast scroll
        }
    }

    DisposableEffect(videoUrl, isActive) {
        if (!isActive) {
            releasePlayer()
        }
        onDispose {
            releasePlayer()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        // Cover art underneath ensures zero black flash while buffering or if offline
        val coverModel = resolveCoverModel(coverUrl)
        if (coverModel != null) {
            AsyncImage(
                model = coverModel,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF151226), Color(0xFF0A0A12), Color(0xFF1D101B))
                        )
                    )
            )
        }

        // Only mount TextureView & MediaPlayer on the active page (lazy load + low memory)
        if (isActive && videoUrl.isNotBlank()) {
            AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(if (isVideoReady) 1f else 0f),
                factory = { ctx ->
                    TextureView(ctx).apply {
                        val textureView = this
                        textureViewRef = this
                        surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                            override fun onSurfaceTextureAvailable(
                                surfaceTexture: SurfaceTexture,
                                width: Int,
                                height: Int
                            ) {
                                releasePlayer()
                                try {
                                    val renderSurface = Surface(surfaceTexture)
                                    surfaceRef = renderSurface
                                    val mp = MediaPlayer().apply {
                                        setAudioAttributes(
                                            AudioAttributes.Builder()
                                                .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                                .build()
                                        )
                                        val rawResId = resolveRawVideoResId(videoUrl)
                                        if (rawResId != null) {
                                            ctx.resources.openRawResourceFd(rawResId)?.use { afd ->
                                                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                                            } ?: throw IllegalStateException("Missing raw video asset")
                                        } else {
                                            setDataSource(ctx, Uri.parse(videoUrl))
                                        }
                                        setSurface(renderSurface)
                                        isLooping = true
                                        val vol = if (isMuted) 0f else 1f
                                        setVolume(vol, vol)
                                        setOnVideoSizeChangedListener { _, vw, vh ->
                                            videoWidth = vw
                                            videoHeight = vh
                                            applyCenterCrop(textureView, vw, vh)
                                        }
                                        setOnPreparedListener { prepared ->
                                            isVideoReady = true
                                            applyCenterCrop(textureView, videoWidth, videoHeight)
                                            if (isActive && isPlaying && isAppForeground) {
                                                try {
                                                    prepared.start()
                                                } catch (_: Exception) { }
                                            }
                                        }
                                        setOnErrorListener { _, _, _ ->
                                            releasePlayer()
                                            true
                                        }
                                        prepareAsync()
                                    }
                                    mediaPlayerRef = mp
                                } catch (_: Exception) {
                                    releasePlayer()
                                }
                            }

                            override fun onSurfaceTextureSizeChanged(
                                surface: SurfaceTexture,
                                width: Int,
                                height: Int
                            ) {
                                applyCenterCrop(textureView, videoWidth, videoHeight)
                            }

                            override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                                releasePlayer()
                                return true
                            }

                            override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
                        }
                    }
                },
                update = { view ->
                    if (videoWidth > 0 && videoHeight > 0) {
                        applyCenterCrop(view, videoWidth, videoHeight)
                    }
                }
            )
        }
    }
}

@Composable
fun VibexBottomBar(
    currentTab: VibexTab,
    unreadCount: Int,
    onSelectTab: (VibexTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(ObsidianBg.copy(alpha = 0.88f), ObsidianBg)
                )
            )
            .border(width = 0.5.dp, color = CardStroke.copy(alpha = 0.7f))
            .windowInsetsPadding(WindowInsets.navigationBars)
            .height(64.dp)
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically
    ) {
        VibexTab.entries.forEach { tab ->
            val selected = currentTab == tab
            if (tab == VibexTab.UPLOAD) {
                Box(
                    modifier = Modifier
                        .testTag("nav_tab_${tab.routeTag}")
                        .size(width = 56.dp, height = 48.dp)
                        .clickable { onSelectTab(tab) },
                    contentAlignment = Alignment.Center
                ) {
                    // Iconic dual-chromatic VIBEX create button
                    Box(
                        modifier = Modifier
                            .offset(x = (-3).dp)
                            .size(width = 44.dp, height = 30.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(VibexCyan)
                    )
                    Box(
                        modifier = Modifier
                            .offset(x = 3.dp)
                            .size(width = 44.dp, height = 30.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(VibexPink)
                    )
                    Box(
                        modifier = Modifier
                            .size(width = 44.dp, height = 30.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(TextPrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = tab.label,
                            tint = ObsidianBg,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .testTag("nav_tab_${tab.routeTag}")
                        .weight(1f)
                        .height(56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectTab(tab) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(contentAlignment = Alignment.TopEnd) {
                        Icon(
                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = tab.label,
                            tint = if (selected) TextPrimary else TextTertiary,
                            modifier = Modifier.size(24.dp)
                        )
                        if (tab == VibexTab.INBOX && unreadCount > 0) {
                            Box(
                                modifier = Modifier
                                    .offset(x = 4.dp, y = (-2).dp)
                                    .clip(CircleShape)
                                    .background(VibexPink)
                                    .padding(horizontal = 4.dp, vertical = 1.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (unreadCount > 9) "9+" else unreadCount.toString(),
                                    color = TextPrimary,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 10.sp
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) TextPrimary else TextTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (selected) {
                        Spacer(Modifier.height(2.dp))
                        Box(
                            modifier = Modifier
                                .width(16.dp)
                                .height(2.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(listOf(VibexPink, VibexCyan))
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GlassChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(48.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(
                    if (selected) Brush.horizontalGradient(listOf(VibexPink, VibexPink.copy(alpha = 0.85f)))
                    else Brush.horizontalGradient(listOf(ElevatedSurface, ElevatedSurface))
                )
                .border(
                    width = 1.dp,
                    color = if (selected) Color.Transparent else CardStroke,
                    shape = RoundedCornerShape(50)
                )
                .padding(horizontal = 16.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) TextPrimary else TextTertiary,
                maxLines = 1
            )
        }
    }
}
