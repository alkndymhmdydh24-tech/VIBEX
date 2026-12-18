package com.example.data

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class VibexRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("يجب تسجيل الدخول عبر Google أولاً.")

    private fun <T> Flow<T>.logFirestoreErrors(
        uid: String,
        operation: OperationType,
        path: String
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operation, path)
        }
        throw error
    }

    fun observeMyProfile(uid: String): Flow<UserProfile?> = flow {
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .logFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    fun observePrivateSettings(uid: String): Flow<UserPrivateSettings?> = flow {
        val path = "users/$uid/private/settings"
        emitAll(
            db.collection("users").document(uid).collection("private").document("settings")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserPrivateSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .logFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    fun observePublicCreators(uid: String): Flow<List<UserProfile>> = flow {
        val path = "users"
        emitAll(
            db.collection("users")
                .whereEqualTo("publicProfile", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.followersCount }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observePublicVideos(uid: String): Flow<List<VideoPost>> = flow {
        val path = "videos"
        emitAll(
            db.collection("videos")
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snap ->
                    snap.toObjects(VideoPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeMyVideos(uid: String): Flow<List<VideoPost>> = flow {
        val path = "videos"
        emitAll(
            db.collection("videos")
                .whereEqualTo("ownerId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(VideoPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeFollowingIds(uid: String): Flow<Set<String>> = flow {
        val path = "follows"
        emitAll(
            db.collection("follows")
                .whereEqualTo("followerId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FollowRelation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { it.followedId }
                        .toSet()
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeNotifications(uid: String): Flow<List<ActivityNotification>> = flow {
        val path = "notifications"
        emitAll(
            db.collection("notifications")
                .whereEqualTo("recipientId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ActivityNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeComments(uid: String, videoId: String): Flow<List<VideoComment>> = flow {
        val path = "videos/$videoId/comments"
        emitAll(
            db.collection("videos").document(videoId).collection("comments")
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snap ->
                    snap.toObjects(VideoComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeIsLiked(uid: String, videoId: String): Flow<Boolean> = flow {
        val path = "videos/$videoId/likes/$uid"
        emitAll(
            db.collection("videos").document(videoId).collection("likes").document(uid)
                .snapshots()
                .map { it.exists() }
                .logFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit> {
        val uid = user.uid
        val profileRef = db.collection("users").document(uid)
        val settingsRef = profileRef.collection("private").document("settings")
        return try {
            val snap = profileRef.get().await()
            if (!snap.exists()) {
                val rawName = user.displayName?.trim().takeUnless { it.isNullOrBlank() } ?: "مبدع VIBEX"
                val safeDisplayName = rawName.take(50)
                val baseHandle = (user.email?.substringBefore("@") ?: "user_${uid.take(6)}")
                    .replace(Regex("[^a-zA-Z0-9_.]"), "")
                    .lowercase()
                    .ifBlank { "vibex_${uid.take(5)}" }
                    .take(32)
                val profilePayload = mapOf(
                    "userId" to uid,
                    "displayName" to safeDisplayName,
                    "username" to baseHandle,
                    "bio" to "صانع محتوى على VIBEX ✨",
                    "avatarUrl" to (user.photoUrl?.toString().orEmpty().take(1000)),
                    "publicProfile" to true,
                    "followersCount" to 0L,
                    "followingCount" to 0L,
                    "likesCount" to 0L,
                    "videosCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                profileRef.set(profilePayload).await()
            }
            val settingsSnap = settingsRef.get().await()
            if (!settingsSnap.exists()) {
                val settingsPayload = mapOf(
                    "ownerUid" to uid,
                    "email" to (user.email.orEmpty().take(254)),
                    "notificationsEnabled" to true,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                settingsRef.set(settingsPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, profileRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        displayName: String,
        username: String,
        bio: String,
        avatarUrl: String?
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().take(50)
            val cleanUser = username.trim().removePrefix("@").take(32)
            val cleanBio = bio.trim().take(200)
            require(cleanName.isNotEmpty()) { "الاسم المعروض مطلوب" }
            require(cleanUser.length >= 2) { "اسم المستخدم يجب أن يكون حرفين على الأقل" }

            val updates = mutableMapOf<String, Any>(
                "displayName" to cleanName,
                "username" to cleanUser,
                "bio" to cleanBio,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (avatarUrl != null) {
                updates["avatarUrl"] = avatarUrl.take(1000)
            }
            val ref = db.collection("users").document(uid)
            path = ref.path
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateNotificationsEnabled(enabled: Boolean): Result<Unit> {
        var path = "users/private/settings"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("private").document("settings")
            path = ref.path
            ref.update(
                mapOf(
                    "notificationsEnabled" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun publishVideo(
        profile: UserProfile,
        videoUrl: String,
        coverUrl: String,
        caption: String,
        hashtags: List<String>,
        musicTitle: String,
        visibility: String
    ): Result<String> {
        var path = "videos"
        return try {
            val uid = requireUserId()
            require(videoUrl.isNotBlank()) { "يرجى اختيار فيديو أولاً" }
            val safeVisibility = if (visibility == "private") "private" else "public"
            val docRef = db.collection("videos").document()
            path = docRef.path
            val payload = mapOf(
                "ownerId" to uid,
                "creatorName" to profile.displayName.ifBlank { "مبدع VIBEX" }.take(50),
                "creatorUsername" to profile.username.ifBlank { "vibex_user" }.take(32),
                "creatorAvatarUrl" to profile.avatarUrl.take(1000),
                "videoUrl" to videoUrl.take(1500),
                "coverUrl" to coverUrl.take(1500),
                "caption" to caption.trim().take(300),
                "hashtags" to hashtags.map { it.trim().removePrefix("#").take(32) }.filter { it.isNotBlank() }.take(10),
                "musicTitle" to musicTitle.trim().ifBlank { "الصوت الأصلي - ${profile.displayName.ifBlank { "VIBEX" }}" }.take(120),
                "visibility" to safeVisibility,
                "likesCount" to 0L,
                "commentsCount" to 0L,
                "sharesCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            db.collection("users").document(uid).update(
                mapOf(
                    "videosCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteVideo(video: VideoPost, currentProfile: UserProfile?): Result<Unit> {
        val path = "videos/${video.id}"
        return try {
            val uid = requireUserId()
            check(video.ownerId == uid) { "لا يمكنك حذف فيديو لمستخدم آخر" }
            db.collection("videos").document(video.id).delete().await()
            val newCount = ((currentProfile?.videosCount ?: 1L) - 1L).coerceAtLeast(0L)
            db.collection("users").document(uid).update(
                mapOf(
                    "videosCount" to newCount,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun seedStarterVideos(profile: UserProfile): Result<Unit> {
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            VibexSampleClips.clips.forEach { sample ->
                val ref = db.collection("videos").document()
                batch.set(
                    ref,
                    mapOf(
                        "ownerId" to uid,
                        "creatorName" to profile.displayName.ifBlank { "مبدع VIBEX" }.take(50),
                        "creatorUsername" to profile.username.ifBlank { "vibex_creator" }.take(32),
                        "creatorAvatarUrl" to profile.avatarUrl.take(1000),
                        "videoUrl" to sample.videoUrl,
                        "coverUrl" to sample.coverResKey,
                        "caption" to sample.titleAr,
                        "hashtags" to sample.hashtags,
                        "musicTitle" to sample.musicTitle,
                        "visibility" to "public",
                        "likesCount" to 0L,
                        "commentsCount" to 0L,
                        "sharesCount" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            val userRef = db.collection("users").document(uid)
            batch.update(
                userRef,
                mapOf(
                    "videosCount" to FieldValue.increment(VibexSampleClips.clips.size.toLong()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            // Also post a welcome activity notification so Inbox feels alive immediately
            createNotificationInternal(
                recipientId = uid,
                actorId = uid,
                actorName = "فريق VIBEX",
                actorAvatarUrl = "",
                type = NotificationType.SYSTEM,
                message = "مرحباً بك في VIBEX! تم تجهيز المقاطع المميزة في خلاصتك.",
                videoId = "",
                videoCoverUrl = "res://img_cover_alula"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "videos")
            Result.failure(e)
        }
    }

    suspend fun toggleLike(
        video: VideoPost,
        actorProfile: UserProfile,
        currentlyLiked: Boolean
    ): Result<Boolean> {
        val path = "videos/${video.id}/likes"
        return try {
            val uid = requireUserId()
            val likeRef = db.collection("videos").document(video.id).collection("likes").document(uid)
            val videoRef = db.collection("videos").document(video.id)
            val willLike = !currentlyLiked
            if (willLike) {
                likeRef.set(
                    mapOf(
                        "userId" to uid,
                        "videoId" to video.id,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                videoRef.update(
                    mapOf(
                        "likesCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                try {
                    db.collection("users").document(video.ownerId).update(
                        mapOf(
                            "likesCount" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } catch (_: Exception) { /* non-fatal if creator doc missing */ }

                if (video.ownerId != uid) {
                    createNotificationInternal(
                        recipientId = video.ownerId,
                        actorId = uid,
                        actorName = actorProfile.displayName.ifBlank { "مستخدم" },
                        actorAvatarUrl = actorProfile.avatarUrl,
                        type = NotificationType.LIKE,
                        message = "أعجب ${actorProfile.displayName.ifBlank { "مستخدم" }} بفيديوك",
                        videoId = video.id,
                        videoCoverUrl = video.coverUrl
                    )
                }
            } else {
                likeRef.delete().await()
                if (video.likesCount > 0L) {
                    videoRef.update(
                        mapOf(
                            "likesCount" to FieldValue.increment(-1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                try {
                    val ownerSnap = db.collection("users").document(video.ownerId).get().await()
                    val currentOwnerLikes = ownerSnap.getLong("likesCount") ?: 0L
                    if (currentOwnerLikes > 0L) {
                        db.collection("users").document(video.ownerId).update(
                            mapOf(
                                "likesCount" to FieldValue.increment(-1L),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                } catch (_: Exception) { /* non-fatal */ }
            }
            Result.success(willLike)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleFollow(
        targetUserId: String,
        actorProfile: UserProfile,
        currentlyFollowing: Boolean
    ): Result<Boolean> {
        var path = "follows"
        return try {
            val uid = requireUserId()
            require(targetUserId.isNotBlank() && targetUserId != uid) { "لا يمكنك متابعة نفسك" }
            val followId = "${uid}_${targetUserId}"
            val followRef = db.collection("follows").document(followId)
            path = followRef.path
            val willFollow = !currentlyFollowing
            if (willFollow) {
                followRef.set(
                    mapOf(
                        "followerId" to uid,
                        "followedId" to targetUserId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                try {
                    db.collection("users").document(targetUserId).update(
                        mapOf(
                            "followersCount" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } catch (_: Exception) { }
                db.collection("users").document(uid).update(
                    mapOf(
                        "followingCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                createNotificationInternal(
                    recipientId = targetUserId,
                    actorId = uid,
                    actorName = actorProfile.displayName.ifBlank { "مستخدم" },
                    actorAvatarUrl = actorProfile.avatarUrl,
                    type = NotificationType.FOLLOW,
                    message = "بدأ ${actorProfile.displayName.ifBlank { "مستخدم" }} بمتابعتك",
                    videoId = "",
                    videoCoverUrl = ""
                )
            } else {
                followRef.delete().await()
                try {
                    val targetSnap = db.collection("users").document(targetUserId).get().await()
                    if ((targetSnap.getLong("followersCount") ?: 0L) > 0L) {
                        db.collection("users").document(targetUserId).update(
                            mapOf(
                                "followersCount" to FieldValue.increment(-1L),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                } catch (_: Exception) { }
                if (actorProfile.followingCount > 0L) {
                    db.collection("users").document(uid).update(
                        mapOf(
                            "followingCount" to FieldValue.increment(-1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(willFollow)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addComment(
        video: VideoPost,
        actorProfile: UserProfile,
        text: String
    ): Result<Unit> {
        var path = "videos/${video.id}/comments"
        return try {
            val uid = requireUserId()
            val clean = text.trim()
            require(clean.isNotEmpty() && clean.length <= 500) { "يجب أن يكون التعليق بين 1 و500 حرف" }
            val commentRef = db.collection("videos").document(video.id).collection("comments").document()
            path = commentRef.path
            commentRef.set(
                mapOf(
                    "videoId" to video.id,
                    "authorId" to uid,
                    "authorName" to actorProfile.displayName.ifBlank { "مستخدم" }.take(50),
                    "authorUsername" to actorProfile.username.ifBlank { "vibex_user" }.take(32),
                    "authorAvatarUrl" to actorProfile.avatarUrl.take(1000),
                    "text" to clean,
                    "visibility" to "public",
                    "likesCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("videos").document(video.id).update(
                mapOf(
                    "commentsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (video.ownerId != uid) {
                createNotificationInternal(
                    recipientId = video.ownerId,
                    actorId = uid,
                    actorName = actorProfile.displayName.ifBlank { "مستخدم" },
                    actorAvatarUrl = actorProfile.avatarUrl,
                    type = NotificationType.COMMENT,
                    message = "علّق ${actorProfile.displayName.ifBlank { "مستخدم" }}: ${clean.take(80)}",
                    videoId = video.id,
                    videoCoverUrl = video.coverUrl
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteComment(video: VideoPost, commentId: String): Result<Unit> {
        val path = "videos/${video.id}/comments/$commentId"
        return try {
            requireUserId()
            db.collection("videos").document(video.id).collection("comments").document(commentId).delete().await()
            if (video.commentsCount > 0L) {
                db.collection("videos").document(video.id).update(
                    mapOf(
                        "commentsCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun incrementShareCount(videoId: String): Result<Unit> {
        val path = "videos/$videoId"
        return try {
            requireUserId()
            db.collection("videos").document(videoId).update(
                mapOf(
                    "sharesCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        val path = "notifications/$notificationId"
        return try {
            requireUserId()
            db.collection("notifications").document(notificationId)
                .update(mapOf("read" to true))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markAllNotificationsRead(unreadIds: List<String>): Result<Unit> {
        if (unreadIds.isEmpty()) return Result.success(Unit)
        return try {
            requireUserId()
            val batch = db.batch()
            unreadIds.take(100).forEach { id ->
                batch.update(db.collection("notifications").document(id), mapOf("read" to true))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "notifications")
            Result.failure(e)
        }
    }

    private suspend fun createNotificationInternal(
        recipientId: String,
        actorId: String,
        actorName: String,
        actorAvatarUrl: String,
        type: NotificationType,
        message: String,
        videoId: String,
        videoCoverUrl: String
    ) {
        try {
            val ref = db.collection("notifications").document()
            ref.set(
                mapOf(
                    "recipientId" to recipientId,
                    "actorId" to actorId,
                    "actorName" to actorName.take(50),
                    "actorAvatarUrl" to actorAvatarUrl.take(1000),
                    "type" to type.wireValue,
                    "message" to message.take(240),
                    "videoId" to videoId.take(128),
                    "videoCoverUrl" to videoCoverUrl.take(1500),
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "notifications")
        }
    }
}
