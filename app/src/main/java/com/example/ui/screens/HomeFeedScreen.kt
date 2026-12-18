package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.UiState
import com.example.data.VideoPost
import com.example.ui.components.DoubleTapHeartBurst
import com.example.ui.components.SpinningMusicDisc
import com.example.ui.components.VibexAvatar
import com.example.ui.components.VibexVideoPlayerSurface
import com.example.ui.theme.CardStroke
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VibexCyan
import com.example.ui.theme.VibexError
import com.example.ui.theme.VibexPink
import com.example.util.formatCompactCountAr
import com.example.util.shareVideoIntent
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow

@Composable
fun HomeFeedScreen(
    videosState: UiState<List<VideoPost>>,
    followingIds: Set<String>,
    currentUserId: String,
    isBusy: Boolean,
    initialVideoIndex: Int = 0,
    isGuest: Boolean = false,
    onRequestSignIn: (() -> Unit)? = null,
    observeLikeState: (String) -> Flow<Boolean>,
    onToggleLike: (VideoPost, Boolean) -> Unit,
    onToggleFollow: (String, Boolean) -> Unit,
    onOpenComments: (VideoPost) -> Unit,
    onShareVideo: (VideoPost) -> Unit,
    onDeleteVideo: (VideoPost) -> Unit,
    onSeedVideos: () -> Unit,
    onGoToUpload: () -> Unit,
    onGoToDiscover: (String) -> Unit,
    onOpenCreator: (String) -> Unit
) {
    var feedMode by remember { mutableStateOf(0) } // 0 = For You (لك), 1 = Following (أتابعهم)
    var isMuted by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<VideoPost?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        when (videosState) {
            UiState.Loading -> {
                CircularProgressIndicator(
                    color = VibexPink,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            is UiState.Error -> {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = videosState.message,
                        color = VibexError,
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center
                    )
                }
            }
            is UiState.Success -> {
                val filtered = remember(videosState.data, feedMode, followingIds) {
                    if (feedMode == 1) {
                        videosState.data.filter { followingIds.contains(it.ownerId) }
                    } else {
                        videosState.data
                    }
                }

                if (filtered.isEmpty()) {
                    EmptyFeedState(
                        isFollowingTab = feedMode == 1,
                        isBusy = isBusy,
                        onSeedVideos = onSeedVideos,
                        onGoToUpload = onGoToUpload,
                        onSwitchToForYou = { feedMode = 0 }
                    )
                } else {
                    val safeInitial = initialVideoIndex.coerceIn(0, (filtered.size - 1).coerceAtLeast(0))
                    val pagerState = rememberPagerState(
                        initialPage = safeInitial,
                        pageCount = { filtered.size }
                    )
                    LaunchedEffect(initialVideoIndex, filtered.size) {
                        if (filtered.isNotEmpty()) {
                            val target = initialVideoIndex.coerceIn(0, filtered.size - 1)
                            if (pagerState.currentPage != target) {
                                pagerState.scrollToPage(target)
                            }
                        }
                    }
                    VerticalPager(
                        state = pagerState,
                        beyondViewportPageCount = 0,
                        modifier = Modifier
                            .testTag("home_vertical_pager")
                            .fillMaxSize(),
                        key = { index -> filtered[index].id.ifBlank { index.toString() } }
                    ) { page ->
                        val video = filtered[page]
                        val isActive = pagerState.currentPage == page
                        val isLiked by observeLikeState(video.id)
                            .collectAsStateWithLifecycle(initialValue = false)
                        val isFollowing = followingIds.contains(video.ownerId)

                        FeedVideoPage(
                            video = video,
                            isActive = isActive,
                            isMuted = isMuted,
                            isLiked = isLiked,
                            isFollowing = isFollowing,
                            isOwner = video.ownerId == currentUserId,
                            onToggleLike = { onToggleLike(video, isLiked) },
                            onToggleFollow = { onToggleFollow(video.ownerId, isFollowing) },
                            onOpenComments = { onOpenComments(video) },
                            onShare = { onShareVideo(video) },
                            onRequestDelete = { deleteCandidate = video },
                            onHashtagClick = { tag -> onGoToDiscover("#$tag") },
                            onCreatorClick = { onOpenCreator(video.ownerId) }
                        )
                    }
                }
            }
        }

        // Floating top bar (For You / Following + Search + Mute)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = { isMuted = !isMuted },
                modifier = Modifier
                    .testTag("feed_mute_button")
                    .clip(CircleShape)
                    .background(ObsidianBg.copy(alpha = 0.45f))
            ) {
                Icon(
                    imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = if (isMuted) "تشغيل الصوت" else "كتم الصوت",
                    tint = TextPrimary
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FeedTabLabel(
                    title = stringResource(R.string.feed_following),
                    selected = feedMode == 1,
                    testTag = "feed_tab_following",
                    onClick = { feedMode = 1 }
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(14.dp)
                        .background(TextSecondary.copy(alpha = 0.5f))
                )
                FeedTabLabel(
                    title = stringResource(R.string.feed_for_you),
                    selected = feedMode == 0,
                    testTag = "feed_tab_for_you",
                    onClick = { feedMode = 0 }
                )
            }

            if (isGuest && onRequestSignIn != null) {
                Box(
                    modifier = Modifier
                        .testTag("feed_guest_sign_in_chip")
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .background(VibexPink)
                        .clickable(onClick = onRequestSignIn)
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "دخول",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                IconButton(
                    onClick = { onGoToDiscover("") },
                    modifier = Modifier
                        .testTag("feed_search_button")
                        .clip(CircleShape)
                        .background(ObsidianBg.copy(alpha = 0.45f))
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = "البحث",
                        tint = TextPrimary
                    )
                }
            }
        }
    }

    deleteCandidate?.let { video ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            containerColor = CharcoalSurface,
            title = { Text(stringResource(R.string.feed_delete_confirm_title), color = TextPrimary) },
            text = { Text(stringResource(R.string.feed_delete_confirm_body), color = TextSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteVideo(video)
                        deleteCandidate = null
                    },
                    modifier = Modifier.testTag("confirm_delete_video_button")
                ) {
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FeedVideoPage(
    video: VideoPost,
    isActive: Boolean,
    isMuted: Boolean,
    isLiked: Boolean,
    isFollowing: Boolean,
    isOwner: Boolean,
    onToggleLike: () -> Unit,
    onToggleFollow: () -> Unit,
    onOpenComments: () -> Unit,
    onShare: () -> Unit,
    onRequestDelete: () -> Unit,
    onHashtagClick: (String) -> Unit,
    onCreatorClick: () -> Unit
) {
    val context = LocalContext.current
    var isPlaying by remember { mutableStateOf(true) }
    var showHeartBurst by remember { mutableStateOf(false) }

    LaunchedEffect(showHeartBurst) {
        if (showHeartBurst) {
            delay(750)
            showHeartBurst = false
        }
    }

    val likeScale by animateFloatAsState(
        targetValue = if (isLiked) 1.2f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "like_bounce"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(video.id, isLiked) {
                detectTapGestures(
                    onTap = { isPlaying = !isPlaying },
                    onDoubleTap = {
                        showHeartBurst = true
                        if (!isLiked) onToggleLike()
                    }
                )
            }
    ) {
        VibexVideoPlayerSurface(
            videoUrl = video.videoUrl,
            coverUrl = video.coverUrl,
            isActive = isActive,
            isPlaying = isPlaying,
            isMuted = isMuted
        )

        // Top & bottom cinematic readability gradients
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(listOf(ObsidianBg.copy(alpha = 0.72f), Color.Transparent))
                )
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(290.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, ObsidianBg.copy(alpha = 0.65f), ObsidianBg.copy(alpha = 0.92f))
                    )
                )
        )

        // Paused indicator
        AnimatedVisibility(
            visible = !isPlaying,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(ObsidianBg.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "تشغيل الفيديو",
                    tint = TextPrimary.copy(alpha = 0.92f),
                    modifier = Modifier.size(44.dp)
                )
            }
        }

        // Double tap heart burst
        DoubleTapHeartBurst(
            visible = showHeartBurst,
            modifier = Modifier.align(Alignment.Center)
        )

        // Main overlay content (RTL: metadata sits on Start/right, action rail on End/left)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 14.dp, vertical = 18.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            // Creator info, caption, hashtags, music
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.clickable(onClick = onCreatorClick)
                ) {
                    Text(
                        text = "@${video.creatorUsername.ifBlank { "vibex" }}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!isOwner) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .background(if (isFollowing) Color.White.copy(alpha = 0.16f) else VibexPink)
                                .clickable(onClick = onToggleFollow)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = stringResource(if (isFollowing) R.string.feed_following_btn else R.string.feed_follow),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (video.caption.isNotBlank()) {
                    Text(
                        text = video.caption,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary.copy(alpha = 0.95f),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (video.hashtags.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        video.hashtags.take(5).forEach { tag ->
                            Text(
                                text = "#$tag",
                                style = MaterialTheme.typography.labelMedium,
                                color = VibexCyan,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable { onHashtagClick(tag) }
                            )
                        }
                    }
                }

                // Music / sound info pill
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.12f))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.MusicNote,
                        contentDescription = null,
                        tint = VibexCyan,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = video.musicTitle.ifBlank { "الصوت الأصلي" },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Action rail (Avatar + Follow badge, Like, Comment, Share, Delete, Vinyl disc)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    contentAlignment = Alignment.BottomCenter,
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    VibexAvatar(
                        avatarUrl = video.creatorAvatarUrl,
                        displayName = video.creatorName,
                        size = 50.dp,
                        showGradientRing = true,
                        modifier = Modifier
                            .testTag("feed_creator_avatar_${video.id}")
                            .clickable(onClick = onCreatorClick)
                    )
                    if (!isOwner) {
                        Box(
                            modifier = Modifier
                                .testTag("feed_follow_badge_${video.id}")
                                .minimumInteractiveComponentSize()
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(if (isFollowing) VibexCyan else VibexPink)
                                .border(1.5.dp, ObsidianBg, CircleShape)
                                .clickable(onClick = onToggleFollow),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isFollowing) Icons.Filled.Check else Icons.Filled.Add,
                                contentDescription = if (isFollowing) "إلغاء المتابعة" else "متابعة",
                                tint = if (isFollowing) ObsidianBg else TextPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                FeedActionIcon(
                    icon = Icons.Filled.Favorite,
                    label = formatCompactCountAr(video.likesCount),
                    tint = if (isLiked) VibexPink else TextPrimary,
                    iconModifier = Modifier.scale(likeScale),
                    contentDescription = if (isLiked) "إلغاء الإعجاب" else "إعجاب",
                    testTag = "feed_like_button_${video.id}",
                    onClick = onToggleLike
                )

                FeedActionIcon(
                    icon = Icons.Filled.ChatBubble,
                    label = formatCompactCountAr(video.commentsCount),
                    tint = TextPrimary,
                    contentDescription = "التعليقات",
                    testTag = "feed_comment_button_${video.id}",
                    onClick = onOpenComments
                )

                FeedActionIcon(
                    icon = Icons.Filled.Share,
                    label = formatCompactCountAr(video.sharesCount),
                    tint = TextPrimary,
                    contentDescription = "مشاركة",
                    testTag = "feed_share_button_${video.id}",
                    onClick = {
                        shareVideoIntent(context, video.creatorUsername, video.caption, video.videoUrl)
                        onShare()
                    }
                )

                if (isOwner) {
                    IconButton(
                        onClick = onRequestDelete,
                        modifier = Modifier.testTag("feed_delete_button_${video.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = stringResource(R.string.feed_delete_video),
                            tint = VibexError,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                SpinningMusicDisc(
                    isPlaying = isActive && isPlaying,
                    coverUrl = video.coverUrl
                )
            }
        }
    }
}

@Composable
private fun FeedActionIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit,
    iconModifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .testTag(testTag)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = iconModifier.size(32.dp)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextPrimary,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun FeedTabLabel(
    title: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .testTag(testTag)
            .height(48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) TextPrimary else TextPrimary.copy(alpha = 0.65f)
        )
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .width(if (selected) 26.dp else 0.dp)
                .height(3.dp)
                .clip(CircleShape)
                .background(if (selected) VibexPink else Color.Transparent)
        )
    }
}

@Composable
private fun EmptyFeedState(
    isFollowingTab: Boolean,
    isBusy: Boolean,
    onSeedVideos: () -> Unit,
    onGoToUpload: () -> Unit,
    onSwitchToForYou: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(88.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(listOf(VibexPink.copy(alpha = 0.25f), VibexCyan.copy(alpha = 0.2f)))
                )
                .border(1.dp, CardStroke, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.VideoLibrary,
                contentDescription = null,
                tint = VibexCyan,
                modifier = Modifier.size(40.dp)
            )
        }
        Spacer(Modifier.height(20.dp))
        Text(
            text = if (isFollowingTab) stringResource(R.string.feed_empty_following) else stringResource(R.string.feed_empty_title),
            style = MaterialTheme.typography.headlineSmall,
            color = TextPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = if (isFollowingTab) "تصفّح قسم «لك» لاكتشاف أفضل المبدعين العرب" else "ابدأ بنشر أول فيديو لك أو حمّل مجموعة مقاطع مميزة للاستكشاف فوراً",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(26.dp))
        if (isFollowingTab) {
            Button(
                onClick = onSwitchToForYou,
                colors = ButtonDefaults.buttonColors(containerColor = VibexPink),
                shape = RoundedCornerShape(50),
                modifier = Modifier.height(50.dp)
            ) {
                Text(stringResource(R.string.feed_for_you), color = TextPrimary, fontWeight = FontWeight.Bold)
            }
        } else {
            Button(
                onClick = onSeedVideos,
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = VibexPink),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .testTag("seed_videos_button")
                    .fillMaxWidth(0.85f)
                    .height(52.dp)
            ) {
                if (isBusy) {
                    CircularProgressIndicator(color = TextPrimary, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                } else {
                    Text(stringResource(R.string.feed_seed_button), color = TextPrimary, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = onGoToUpload,
                shape = RoundedCornerShape(50),
                border = androidx.compose.foundation.BorderStroke(1.dp, VibexCyan.copy(alpha = 0.7f)),
                modifier = Modifier
                    .testTag("empty_upload_button")
                    .fillMaxWidth(0.85f)
                    .height(52.dp)
            ) {
                Text(stringResource(R.string.feed_empty_action), color = VibexCyan, fontWeight = FontWeight.Bold)
            }
        }
    }
}
