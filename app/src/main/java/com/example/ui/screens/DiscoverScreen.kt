package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VideoPost
import com.example.ui.components.GlassChip
import com.example.ui.components.VibexAvatar
import com.example.ui.theme.CardStroke
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.theme.VibexCyan
import com.example.ui.theme.VibexPink
import com.example.util.formatCompactCountAr
import com.example.util.resolveCoverModel

@Composable
fun DiscoverScreen(
    videosState: UiState<List<VideoPost>>,
    creatorsState: UiState<List<UserProfile>>,
    followingIds: Set<String>,
    currentUserId: String,
    initialQuery: String,
    onClearInitialQuery: () -> Unit,
    onToggleFollow: (String, Boolean) -> Unit,
    onOpenVideoInFeed: (VideoPost) -> Unit,
    onOpenCreator: (UserProfile) -> Unit
) {
    var searchQuery by remember { mutableStateOf(initialQuery) }
    var selectedTag by remember { mutableStateOf("") }

    LaunchedEffect(initialQuery) {
        if (initialQuery.isNotBlank()) {
            searchQuery = initialQuery.removePrefix("#")
            selectedTag = initialQuery.removePrefix("#")
            onClearInitialQuery()
        }
    }

    val allVideos = (videosState as? UiState.Success)?.data.orEmpty()
    val allCreators = (creatorsState as? UiState.Success)?.data.orEmpty()

    val trendingHashtags = remember(allVideos) {
        val dynamicTags = allVideos.flatMap { it.hashtags }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { it.key }
        if (dynamicTags.isNotEmpty()) dynamicTags.take(12)
        else listOf("العلا", "السعودية", "دبي", "قهوة", "موسيقى", "سفر", "تقنية", "ترند")
    }

    val cleanQuery = searchQuery.trim().lowercase().removePrefix("#")
    val filteredCreators = remember(allCreators, cleanQuery, currentUserId) {
        allCreators.filter { creator ->
            if (cleanQuery.isBlank()) true
            else creator.displayName.lowercase().contains(cleanQuery) ||
                creator.username.lowercase().contains(cleanQuery) ||
                creator.bio.lowercase().contains(cleanQuery)
        }
    }

    val filteredVideos = remember(allVideos, cleanQuery, selectedTag) {
        allVideos.filter { video ->
            val matchesTag = selectedTag.isBlank() || video.hashtags.any { it.equals(selectedTag, ignoreCase = true) }
            val matchesQuery = cleanQuery.isBlank() ||
                video.caption.lowercase().contains(cleanQuery) ||
                video.creatorName.lowercase().contains(cleanQuery) ||
                video.creatorUsername.lowercase().contains(cleanQuery) ||
                video.musicTitle.lowercase().contains(cleanQuery) ||
                video.hashtags.any { it.lowercase().contains(cleanQuery) }
            matchesTag && matchesQuery
        }.sortedByDescending { it.likesCount + it.commentsCount + it.sharesCount }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.statusBars),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text(
                    text = stringResource(R.string.nav_discover),
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = {
                        searchQuery = it
                        if (it.isBlank()) selectedTag = ""
                    },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.discover_search_hint),
                            color = TextTertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = VibexCyan
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty() || selectedTag.isNotEmpty()) {
                            IconButton(onClick = {
                                searchQuery = ""
                                selectedTag = ""
                            }) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "مسح البحث",
                                    tint = TextSecondary
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = VibexPink,
                        unfocusedBorderColor = CardStroke,
                        focusedContainerColor = CharcoalSurface,
                        unfocusedContainerColor = CharcoalSurface,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = VibexPink
                    ),
                    modifier = Modifier
                        .testTag("discover_search_input")
                        .fillMaxWidth()
                )
            }
        }

        // Trending Hashtags
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(
                    icon = Icons.Filled.Tag,
                    title = stringResource(R.string.discover_trending_hashtags),
                    accentColor = VibexCyan
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        GlassChip(
                            label = stringResource(R.string.discover_all),
                            selected = selectedTag.isBlank(),
                            onClick = { selectedTag = "" }
                        )
                    }
                    items(trendingHashtags, key = { it }) { tag ->
                        GlassChip(
                            label = "#$tag",
                            selected = selectedTag.equals(tag, ignoreCase = true),
                            onClick = {
                                selectedTag = if (selectedTag.equals(tag, ignoreCase = true)) "" else tag
                            }
                        )
                    }
                }
            }
        }

        // Suggested Creators
        if (filteredCreators.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        icon = Icons.Filled.Search,
                        title = stringResource(R.string.discover_creators),
                        accentColor = VibexPink
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filteredCreators.take(15), key = { it.userId.ifBlank { it.id } }) { creator ->
                            val isSelf = creator.userId == currentUserId
                            val isFollowing = followingIds.contains(creator.userId)
                            CreatorCard(
                                creator = creator,
                                isSelf = isSelf,
                                isFollowing = isFollowing,
                                onCardClick = { onOpenCreator(creator) },
                                onFollowClick = { onToggleFollow(creator.userId, isFollowing) }
                            )
                        }
                    }
                }
            }
        }

        // Popular Videos Header
        item {
            SectionHeader(
                icon = Icons.Filled.LocalFireDepartment,
                title = stringResource(R.string.discover_popular_videos),
                accentColor = VibexPink
            )
        }

        if (filteredVideos.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.discover_no_results),
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
        } else {
            val rows = filteredVideos.chunked(2)
            items(rows) { pair ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { video ->
                        DiscoverVideoCard(
                            video = video,
                            onClick = { onOpenVideoInFeed(video) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    accentColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )
    }
}

@Composable
private fun CreatorCard(
    creator: UserProfile,
    isSelf: Boolean,
    isFollowing: Boolean,
    onCardClick: () -> Unit,
    onFollowClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .testTag("discover_creator_card_${creator.userId}")
            .width(142.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(CharcoalSurface)
            .border(1.dp, CardStroke, RoundedCornerShape(20.dp))
            .clickable(onClick = onCardClick)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        VibexAvatar(
            avatarUrl = creator.avatarUrl,
            displayName = creator.displayName,
            size = 58.dp,
            showGradientRing = true
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = creator.displayName,
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "@${creator.username}",
            style = MaterialTheme.typography.labelSmall,
            color = TextTertiary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "${formatCompactCountAr(creator.followersCount)} متابع",
            style = MaterialTheme.typography.labelSmall,
            color = VibexCyan
        )
        Spacer(Modifier.height(8.dp))
        if (!isSelf) {
            Button(
                onClick = onFollowClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isFollowing) ElevatedSurface else VibexPink,
                    contentColor = TextPrimary
                ),
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier
                    .testTag("discover_follow_btn_${creator.userId}")
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(
                    text = stringResource(if (isFollowing) R.string.feed_following_btn else R.string.feed_follow),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun DiscoverVideoCard(
    video: VideoPost,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .testTag("discover_video_card_${video.id}")
            .aspectRatio(9f / 14f)
            .clip(RoundedCornerShape(18.dp))
            .background(CharcoalSurface)
            .border(1.dp, CardStroke, RoundedCornerShape(18.dp))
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
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(listOf(Color(0xFF20132C), Color(0xFF0E1D24)))
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = TextTertiary,
                    modifier = Modifier.size(36.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.4f to Color.Transparent,
                        1f to ObsidianBg.copy(alpha = 0.92f)
                    )
                )
        )

        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
                .clip(RoundedCornerShape(50))
                .background(ObsidianBg.copy(alpha = 0.55f))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Favorite,
                contentDescription = null,
                tint = VibexPink,
                modifier = Modifier.size(13.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = formatCompactCountAr(video.likesCount),
                style = MaterialTheme.typography.labelSmall,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = video.caption.ifBlank { "#VIBEX" },
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "@${video.creatorUsername}",
                style = MaterialTheme.typography.labelSmall,
                color = VibexCyan,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
