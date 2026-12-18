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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ActivityNotification
import com.example.data.NotificationType
import com.example.data.UiState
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
import com.example.ui.theme.VibexError
import com.example.ui.theme.VibexPink
import com.example.util.formatRelativeTimeAr
import com.example.util.resolveCoverModel

@Composable
fun InboxScreen(
    notificationsState: UiState<List<ActivityNotification>>,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: (List<ActivityNotification>) -> Unit,
    onOpenNotificationVideo: (String) -> Unit
) {
    var filter by remember { mutableStateOf("ALL") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.inbox_title),
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
            val allList = (notificationsState as? UiState.Success)?.data.orEmpty()
            if (allList.any { !it.read }) {
                TextButton(
                    onClick = { onMarkAllRead(allList) },
                    modifier = Modifier.testTag("inbox_mark_all_read")
                ) {
                    Icon(
                        imageVector = Icons.Filled.DoneAll,
                        contentDescription = null,
                        tint = VibexCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.inbox_mark_all),
                        color = VibexCyan,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item { GlassChip(stringResource(R.string.inbox_filter_all), filter == "ALL", { filter = "ALL" }) }
            item { GlassChip(stringResource(R.string.inbox_filter_likes), filter == "LIKE", { filter = "LIKE" }) }
            item { GlassChip(stringResource(R.string.inbox_filter_comments), filter == "COMMENT", { filter = "COMMENT" }) }
            item { GlassChip(stringResource(R.string.inbox_filter_follows), filter == "FOLLOW", { filter = "FOLLOW" }) }
        }

        Spacer(Modifier.height(10.dp))

        when (notificationsState) {
            UiState.Loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = VibexPink)
                }
            }
            is UiState.Error -> {
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(notificationsState.message, color = VibexError, textAlign = TextAlign.Center)
                }
            }
            is UiState.Success -> {
                val filtered = remember(notificationsState.data, filter) {
                    if (filter == "ALL") notificationsState.data
                    else notificationsState.data.filter { it.type == filter }
                }
                if (filtered.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsNone,
                            contentDescription = null,
                            tint = TextTertiary,
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = stringResource(R.string.inbox_empty_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.inbox_empty_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filtered, key = { it.id.ifBlank { it.hashCode().toString() } }) { item ->
                            NotificationCard(
                                notification = item,
                                onClick = {
                                    if (!item.read && item.id.isNotBlank()) onMarkRead(item.id)
                                    if (item.videoId.isNotBlank()) onOpenNotificationVideo(item.videoId)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationCard(
    notification: ActivityNotification,
    onClick: () -> Unit
) {
    val type = NotificationType.fromRaw(notification.type)
    val badgeIcon = when (type) {
        NotificationType.LIKE -> Icons.Filled.Favorite
        NotificationType.COMMENT -> Icons.Filled.ChatBubble
        NotificationType.FOLLOW -> Icons.Filled.PersonAdd
        NotificationType.SYSTEM -> Icons.Filled.Notifications
    }
    val badgeTint = when (type) {
        NotificationType.LIKE -> VibexPink
        NotificationType.COMMENT -> VibexCyan
        NotificationType.FOLLOW -> VibexPink
        NotificationType.SYSTEM -> VibexCyan
    }

    Row(
        modifier = Modifier
            .testTag("notification_card_${notification.id}")
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (notification.read) CharcoalSurface else ElevatedSurface)
            .border(
                width = 1.dp,
                color = if (notification.read) CardStroke else VibexPink.copy(alpha = 0.45f),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(contentAlignment = Alignment.BottomEnd) {
            VibexAvatar(
                avatarUrl = notification.actorAvatarUrl,
                displayName = notification.actorName,
                size = 46.dp
            )
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(badgeTint)
                    .border(1.5.dp, ObsidianBg, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = badgeIcon,
                    contentDescription = null,
                    tint = ObsidianBg,
                    modifier = Modifier.size(11.dp)
                )
            }
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = notification.message,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (notification.read) FontWeight.Normal else FontWeight.SemiBold,
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = formatRelativeTimeAr(notification.createdAt),
                style = MaterialTheme.typography.labelSmall,
                color = TextTertiary
            )
        }

        if (!notification.read) {
            Box(
                modifier = Modifier
                    .padding(horizontal = 6.dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(VibexPink)
            )
        }

        val coverModel = resolveCoverModel(notification.videoCoverUrl)
        if (coverModel != null) {
            AsyncImage(
                model = coverModel,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(width = 44.dp, height = 58.dp)
                    .clip(RoundedCornerShape(8.dp))
            )
        }
    }
}
