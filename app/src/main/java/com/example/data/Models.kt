package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class NotificationType(val wireValue: String) {
    LIKE("LIKE"),
    COMMENT("COMMENT"),
    FOLLOW("FOLLOW"),
    SYSTEM("SYSTEM");

    companion object {
        fun fromRaw(raw: String?): NotificationType =
            entries.firstOrNull { it.wireValue == raw } ?: SYSTEM
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val username: String = "",
    val bio: String = "",
    val avatarUrl: String = "",
    val publicProfile: Boolean = true,
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val likesCount: Long = 0L,
    val videosCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserPrivateSettings(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val email: String = "",
    val notificationsEnabled: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VideoPost(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val creatorName: String = "",
    val creatorUsername: String = "",
    val creatorAvatarUrl: String = "",
    val videoUrl: String = "",
    val coverUrl: String = "",
    val caption: String = "",
    val hashtags: List<String> = emptyList(),
    val musicTitle: String = "",
    val visibility: String = "public",
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val sharesCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VideoLike(
    @DocumentId val id: String = "",
    val userId: String = "",
    val videoId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VideoComment(
    @DocumentId val id: String = "",
    val videoId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorUsername: String = "",
    val authorAvatarUrl: String = "",
    val text: String = "",
    val visibility: String = "public",
    val likesCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FollowRelation(
    @DocumentId val id: String = "",
    val followerId: String = "",
    val followedId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ActivityNotification(
    @DocumentId val id: String = "",
    val recipientId: String = "",
    val actorId: String = "",
    val actorName: String = "",
    val actorAvatarUrl: String = "",
    val type: String = "SYSTEM",
    val message: String = "",
    val videoId: String = "",
    val videoCoverUrl: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class SampleClipOption(
    val id: String,
    val titleAr: String,
    val videoUrl: String,
    val coverResKey: String,
    val musicTitle: String,
    val hashtags: List<String>
)

object VibexSampleClips {
    val clips: List<SampleClipOption> = listOf(
        SampleClipOption(
            id = "alula_sunset",
            titleAr = "سحر غروب العلا بين الجبال والرمال الذهبية ✨",
            videoUrl = "raw://vid_alula",
            coverResKey = "res://img_cover_alula",
            musicTitle = "إيقاعات الصحراء - أصلية",
            hashtags = listOf("العلا", "السعودية", "سفر", "تصوير")
        ),
        SampleClipOption(
            id = "coffee_night",
            titleAr = "طقوس القهوة المختصة في أجواء الليل الهادئة ☕",
            videoUrl = "raw://vid_coffee",
            coverResKey = "res://img_cover_coffee",
            musicTitle = "لوفي ليلي - VIBEX Sound",
            hashtags = listOf("قهوة", "دبي", "لايف_ستايل")
        ),
        SampleClipOption(
            id = "studio_beats",
            titleAr = "صناعة لحن إلكتروني جديد داخل الاستوديو 🎹",
            videoUrl = "raw://vid_music",
            coverResKey = "res://img_cover_music",
            musicTitle = "نبض نيون - إنتاج أصلي",
            hashtags = listOf("موسيقى", "إبداع", "تقنية", "فن")
        ),
        SampleClipOption(
            id = "city_drive",
            titleAr = "جولة سينمائية سريعة وسط أضواء المدينة 🌃",
            videoUrl = "raw://vid_alula",
            coverResKey = "res://img_cover_alula",
            musicTitle = "طريق الأضواء - ريمكس",
            hashtags = listOf("ترند", "مغامرة", "سيارات")
        ),
        SampleClipOption(
            id = "art_flow",
            titleAr = "تفاصيل دقيقة تصنع فرقاً في كل مشهد 🎬",
            videoUrl = "raw://vid_coffee",
            coverResKey = "res://img_cover_coffee",
            musicTitle = "الصوت الأصلي - مبدع VIBEX",
            hashtags = listOf("مونتاج", "تصوير", "صناع_المحتوى")
        )
    )
}
