package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActivityNotification
import com.example.data.UiState
import com.example.data.UserPrivateSettings
import com.example.data.UserProfile
import com.example.data.VibexRepository
import com.example.data.VideoComment
import com.example.data.VideoPost
import com.example.data.extractFirestoreErrorMessage
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class VibexViewModel(
    private val repository: VibexRepository,
    val currentUserId: String,
    currentUser: FirebaseUser
) : ViewModel() {

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage = _toastMessage.asSharedFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy = _isBusy.asStateFlow()

    private val _selectedVideoForComments = MutableStateFlow<VideoPost?>(null)
    val selectedVideoForComments = _selectedVideoForComments.asStateFlow()

    private val _selectedCreatorProfile = MutableStateFlow<UserProfile?>(null)
    val selectedCreatorProfile = _selectedCreatorProfile.asStateFlow()

    private val _likedVideoIdsLocal = MutableStateFlow<Set<String>>(emptySet())
    val likedVideoIdsLocal = _likedVideoIdsLocal.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUser).onFailure {
                _toastMessage.tryEmit("تعذر تهيئة الملف الشخصي: ${extractFirestoreErrorMessage(it, "تحقق من الاتصال")}")
            }
        }
    }

    val myProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeMyProfile(currentUserId)
            .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
            .catch { emit(unwrapError(it, "تعذر تحميل الملف الشخصي")) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val privateSettings: StateFlow<UserPrivateSettings?> =
        repository.observePrivateSettings(currentUserId)
            .catch {
                val fe = generateSequence(it) { e -> e.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fe == null && it is CancellationException) throw it
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val publicVideosState: StateFlow<UiState<List<VideoPost>>> =
        repository.observePublicVideos(currentUserId)
            .map<List<VideoPost>, UiState<List<VideoPost>>> { UiState.Success(it) }
            .catch { emit(unwrapError(it, "تعذر تحميل الفيديوهات")) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val myVideosState: StateFlow<UiState<List<VideoPost>>> =
        repository.observeMyVideos(currentUserId)
            .map<List<VideoPost>, UiState<List<VideoPost>>> { UiState.Success(it) }
            .catch { emit(unwrapError(it, "تعذر تحميل فيديوهاتك")) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val creatorsState: StateFlow<UiState<List<UserProfile>>> =
        repository.observePublicCreators(currentUserId)
            .map<List<UserProfile>, UiState<List<UserProfile>>> { UiState.Success(it) }
            .catch { emit(unwrapError(it, "تعذر تحميل المبدعين")) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val followingIds: StateFlow<Set<String>> =
        repository.observeFollowingIds(currentUserId)
            .catch {
                val fe = generateSequence(it) { e -> e.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fe == null && it is CancellationException) throw it
                emit(emptySet())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptySet())

    val notificationsState: StateFlow<UiState<List<ActivityNotification>>> =
        repository.observeNotifications(currentUserId)
            .map<List<ActivityNotification>, UiState<List<ActivityNotification>>> { UiState.Success(it) }
            .catch { emit(unwrapError(it, "تعذر تحميل الإشعارات")) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val commentsState: StateFlow<UiState<List<VideoComment>>> =
        _selectedVideoForComments
            .flatMapLatest { video ->
                if (video == null) {
                    flowOf(UiState.Success(emptyList()))
                } else {
                    repository.observeComments(currentUserId, video.id)
                        .map<List<VideoComment>, UiState<List<VideoComment>>> { UiState.Success(it) }
                        .catch { emit(unwrapError(it, "تعذر تحميل التعليقات")) }
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Success(emptyList()))

    fun observeLikeStateFor(videoId: String): kotlinx.coroutines.flow.Flow<Boolean> =
        repository.observeIsLiked(currentUserId, videoId)
            .catch {
                val fe = generateSequence(it) { e -> e.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fe == null && it is CancellationException) throw it
                emit(false)
            }

    private fun currentProfileOrDefault(): UserProfile {
        val state = myProfileState.value
        return if (state is UiState.Success && state.data != null) state.data
        else UserProfile(userId = currentUserId, displayName = "مبدع VIBEX", username = "vibex_${currentUserId.take(5)}")
    }

    fun openComments(video: VideoPost) {
        _selectedVideoForComments.value = video
    }

    fun closeComments() {
        _selectedVideoForComments.value = null
    }

    fun openCreatorProfile(creator: UserProfile) {
        _selectedCreatorProfile.value = creator
    }

    fun closeCreatorProfile() {
        _selectedCreatorProfile.value = null
    }

    fun toggleLike(video: VideoPost, currentlyLiked: Boolean) {
        viewModelScope.launch {
            val next = !currentlyLiked
            _likedVideoIdsLocal.value = if (next) {
                _likedVideoIdsLocal.value + video.id
            } else {
                _likedVideoIdsLocal.value - video.id
            }
            repository.toggleLike(video, currentProfileOrDefault(), currentlyLiked)
                .onFailure {
                    _likedVideoIdsLocal.value = if (currentlyLiked) {
                        _likedVideoIdsLocal.value + video.id
                    } else {
                        _likedVideoIdsLocal.value - video.id
                    }
                    _toastMessage.tryEmit(extractFirestoreErrorMessage(it, "تعذر تحديث الإعجاب"))
                }
        }
    }

    fun toggleFollow(targetUserId: String, currentlyFollowing: Boolean) {
        if (targetUserId == currentUserId) return
        viewModelScope.launch {
            repository.toggleFollow(targetUserId, currentProfileOrDefault(), currentlyFollowing)
                .onFailure {
                    _toastMessage.tryEmit(extractFirestoreErrorMessage(it, "تعذر تحديث المتابعة"))
                }
        }
    }

    fun postComment(video: VideoPost, text: String, onSuccess: () -> Unit) {
        if (text.isBlank()) return
        viewModelScope.launch {
            repository.addComment(video, currentProfileOrDefault(), text)
                .onSuccess { onSuccess() }
                .onFailure {
                    _toastMessage.tryEmit(extractFirestoreErrorMessage(it, "تعذر إرسال التعليق"))
                }
        }
    }

    fun deleteComment(video: VideoPost, commentId: String) {
        viewModelScope.launch {
            repository.deleteComment(video, commentId)
                .onFailure {
                    _toastMessage.tryEmit(extractFirestoreErrorMessage(it, "تعذر حذف التعليق"))
                }
        }
    }

    fun recordShare(videoId: String) {
        viewModelScope.launch {
            repository.incrementShareCount(videoId)
        }
    }

    fun publishVideo(
        videoUrl: String,
        coverUrl: String,
        caption: String,
        hashtags: List<String>,
        musicTitle: String,
        visibility: String,
        onSuccess: () -> Unit
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.publishVideo(
                profile = currentProfileOrDefault(),
                videoUrl = videoUrl,
                coverUrl = coverUrl,
                caption = caption,
                hashtags = hashtags,
                musicTitle = musicTitle,
                visibility = visibility
            ).onSuccess {
                _toastMessage.tryEmit("تم نشر الفيديو بنجاح!")
                onSuccess()
            }.onFailure {
                _toastMessage.tryEmit(extractFirestoreErrorMessage(it, "تعذر نشر الفيديو"))
            }
            _isBusy.value = false
        }
    }

    fun deleteVideo(video: VideoPost, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.deleteVideo(video, (myProfileState.value as? UiState.Success)?.data)
                .onSuccess {
                    _toastMessage.tryEmit("تم حذف الفيديو")
                    onDeleted()
                }
                .onFailure {
                    _toastMessage.tryEmit(extractFirestoreErrorMessage(it, "تعذر حذف الفيديو"))
                }
            _isBusy.value = false
        }
    }

    fun seedStarterVideos() {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.seedStarterVideos(currentProfileOrDefault())
                .onSuccess { _toastMessage.tryEmit("تم تحميل المقاطع المميزة بنجاح!") }
                .onFailure { _toastMessage.tryEmit(extractFirestoreErrorMessage(it, "تعذر تحميل المقاطع")) }
            _isBusy.value = false
        }
    }

    fun updateProfile(
        displayName: String,
        username: String,
        bio: String,
        avatarUrl: String?,
        onSuccess: () -> Unit
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateProfile(displayName, username, bio, avatarUrl)
                .onSuccess {
                    _toastMessage.tryEmit("تم تحديث الملف الشخصي بنجاح")
                    onSuccess()
                }
                .onFailure {
                    _toastMessage.tryEmit(extractFirestoreErrorMessage(it, "تعذر تحديث الملف الشخصي"))
                }
            _isBusy.value = false
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch {
            repository.markNotificationRead(id)
        }
    }

    fun markAllNotificationsRead(notifications: List<ActivityNotification>) {
        val unread = notifications.filter { !it.read }.map { it.id }.filter { it.isNotBlank() }
        if (unread.isEmpty()) return
        viewModelScope.launch {
            repository.markAllNotificationsRead(unread)
                .onFailure { _toastMessage.tryEmit("تعذر تحديث الإشعارات") }
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateNotificationsEnabled(enabled)
                .onFailure { _toastMessage.tryEmit("تعذر حفظ الإعدادات") }
        }
    }

    private fun unwrapError(error: Throwable, fallback: String): UiState.Error {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        return UiState.Error(extractFirestoreErrorMessage(firestoreError ?: error, fallback))
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5000L
    }
}
