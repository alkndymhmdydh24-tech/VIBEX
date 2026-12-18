package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.attemptAutoSignIn
import com.example.auth.signOut
import com.example.data.UiState
import com.example.data.VibexRepository
import com.example.data.VibexSampleClips
import com.example.data.VideoPost
import com.example.ui.VibexViewModel
import com.example.ui.components.VibexBottomBar
import com.example.ui.components.VibexTab
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CommentsBottomSheet
import com.example.ui.screens.CreatorProfileDialog
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.HomeFeedScreen
import com.example.ui.screens.InboxScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.UploadScreen
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.VibexTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.flowOf

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.parseColor("#08080D"))
        )
        setContent {
            VibexTheme {
                VibexAppRoot()
            }
        }
    }
}

@Composable
private fun VibexAppRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        // Launch directly into the full-screen vertical video feed (zero unauthenticated Firestore calls).
        // Google Sign-In opens seamlessly when user taps Like, Comment, Follow, Upload, Inbox, Profile, or Login.
        VibexGuestFeedShell(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        key(user.uid) {
            VibexAuthenticatedShell(currentUser = user)
        }
    }
}

@Composable
private fun VibexGuestFeedShell(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var showSignInOverlay by remember { mutableStateOf(false) }

    // Silently restore previously authorized Google account without blocking first frame
    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = { /* Keep playing full-screen guest feed */ },
            scope = scope
        )
    }

    // Bundled local showcase feed — zero Firestore reads before sign-in
    val guestFeedVideos = remember {
        val names = listOf(
            "سارة العتيبي" to "sara_vb",
            "عمر الدوسري" to "omar_reels",
            "نورة الحربي" to "noura_studio",
            "فيصل الشمري" to "faisal_v",
            "لينا السالم" to "lina_art"
        )
        UiState.Success(
            VibexSampleClips.clips.mapIndexed { idx, clip ->
                val (name, handle) = names[idx % names.size]
                VideoPost(
                    id = "preview_${clip.id}",
                    ownerId = "preview_creator_$idx",
                    creatorName = name,
                    creatorUsername = handle,
                    creatorAvatarUrl = "",
                    videoUrl = clip.videoUrl,
                    coverUrl = clip.coverResKey,
                    caption = clip.titleAr,
                    hashtags = clip.hashtags,
                    musicTitle = clip.musicTitle,
                    visibility = "public",
                    likesCount = (1280L + idx * 430L),
                    commentsCount = (94L + idx * 27L),
                    sharesCount = (32L + idx * 14L)
                )
            }
        )
    }

    BackHandler(enabled = showSignInOverlay) {
        showSignInOverlay = false
    }

    Box(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        Scaffold(
            modifier = Modifier.fillMaxSize().background(ObsidianBg),
            containerColor = ObsidianBg,
            bottomBar = {
                VibexBottomBar(
                    currentTab = VibexTab.HOME,
                    unreadCount = 0,
                    onSelectTab = { tab ->
                        if (tab != VibexTab.HOME) showSignInOverlay = true
                    }
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = innerPadding.calculateBottomPadding())
            ) {
                HomeFeedScreen(
                    videosState = guestFeedVideos,
                    followingIds = emptySet(),
                    currentUserId = "",
                    isBusy = false,
                    isGuest = true,
                    onRequestSignIn = { showSignInOverlay = true },
                    observeLikeState = { flowOf(false) },
                    onToggleLike = { _, _ -> showSignInOverlay = true },
                    onToggleFollow = { _, _ -> showSignInOverlay = true },
                    onOpenComments = { showSignInOverlay = true },
                    onShareVideo = { /* OS share sheet already launched */ },
                    onDeleteVideo = { },
                    onSeedVideos = { showSignInOverlay = true },
                    onGoToUpload = { showSignInOverlay = true },
                    onGoToDiscover = { showSignInOverlay = true },
                    onOpenCreator = { showSignInOverlay = true }
                )
            }
        }

        AnimatedVisibility(
            visible = showSignInOverlay,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            AuthScreen(
                onAuthSuccess = {
                    showSignInOverlay = false
                    onAuthSuccess()
                },
                onDismiss = { showSignInOverlay = false },
                runAutoSignIn = false
            )
        }
    }
}

@Composable
private fun VibexAuthenticatedShell(currentUser: FirebaseUser) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val vm: VibexViewModel = viewModel(
        key = currentUser.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                VibexViewModel(
                    repository = VibexRepository(db, Firebase.auth),
                    currentUserId = currentUser.uid,
                    currentUser = currentUser
                )
            }
        }
    )

    val myProfileState by vm.myProfileState.collectAsStateWithLifecycle()
    val privateSettings by vm.privateSettings.collectAsStateWithLifecycle()
    val publicVideosState by vm.publicVideosState.collectAsStateWithLifecycle()
    val myVideosState by vm.myVideosState.collectAsStateWithLifecycle()
    val creatorsState by vm.creatorsState.collectAsStateWithLifecycle()
    val followingIds by vm.followingIds.collectAsStateWithLifecycle()
    val notificationsState by vm.notificationsState.collectAsStateWithLifecycle()
    val commentsState by vm.commentsState.collectAsStateWithLifecycle()
    val selectedVideoForComments by vm.selectedVideoForComments.collectAsStateWithLifecycle()
    val selectedCreatorProfile by vm.selectedCreatorProfile.collectAsStateWithLifecycle()
    val isBusy by vm.isBusy.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(VibexTab.HOME) }
    var discoverInitialQuery by remember { mutableStateOf("") }
    var feedStartIndex by remember { mutableIntStateOf(0) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(vm) {
        vm.toastMessage.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val unreadCount = remember(notificationsState) {
        (notificationsState as? UiState.Success)?.data?.count { !it.read } ?: 0
    }

    BackHandler(enabled = currentTab != VibexTab.HOME) {
        currentTab = VibexTab.HOME
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        containerColor = ObsidianBg,
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = ElevatedSurface,
                    contentColor = TextPrimary,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
        },
        bottomBar = {
            VibexBottomBar(
                currentTab = currentTab,
                unreadCount = unreadCount,
                onSelectTab = { currentTab = it }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            Crossfade(targetState = currentTab, label = "tab_transition") { tab ->
                when (tab) {
                    VibexTab.HOME -> {
                        HomeFeedScreen(
                            videosState = publicVideosState,
                            followingIds = followingIds,
                            currentUserId = currentUser.uid,
                            isBusy = isBusy,
                            initialVideoIndex = feedStartIndex,
                            observeLikeState = { videoId -> vm.observeLikeStateFor(videoId) },
                            onToggleLike = { video, liked -> vm.toggleLike(video, liked) },
                            onToggleFollow = { creatorId, following -> vm.toggleFollow(creatorId, following) },
                            onOpenComments = { video -> vm.openComments(video) },
                            onShareVideo = { video -> vm.recordShare(video.id) },
                            onDeleteVideo = { video -> vm.deleteVideo(video) },
                            onSeedVideos = { vm.seedStarterVideos() },
                            onGoToUpload = { currentTab = VibexTab.UPLOAD },
                            onGoToDiscover = { query ->
                                discoverInitialQuery = query
                                currentTab = VibexTab.DISCOVER
                            },
                            onOpenCreator = { ownerId ->
                                val creator = (creatorsState as? UiState.Success)?.data
                                    ?.firstOrNull { it.userId == ownerId }
                                if (creator != null) {
                                    vm.openCreatorProfile(creator)
                                } else {
                                    currentTab = if (ownerId == currentUser.uid) VibexTab.PROFILE else VibexTab.DISCOVER
                                }
                            }
                        )
                    }

                    VibexTab.DISCOVER -> {
                        DiscoverScreen(
                            videosState = publicVideosState,
                            creatorsState = creatorsState,
                            followingIds = followingIds,
                            currentUserId = currentUser.uid,
                            initialQuery = discoverInitialQuery,
                            onClearInitialQuery = { discoverInitialQuery = "" },
                            onToggleFollow = { creatorId, following -> vm.toggleFollow(creatorId, following) },
                            onOpenVideoInFeed = { targetVideo ->
                                val list = (publicVideosState as? UiState.Success)?.data.orEmpty()
                                val idx = list.indexOfFirst { it.id == targetVideo.id }
                                feedStartIndex = if (idx >= 0) idx else 0
                                currentTab = VibexTab.HOME
                            },
                            onOpenCreator = { creator -> vm.openCreatorProfile(creator) }
                        )
                    }

                    VibexTab.UPLOAD -> {
                        UploadScreen(
                            isBusy = isBusy,
                            onPublishVideo = { videoUrl, coverUrl, caption, hashtags, music, visibility, onSuccess ->
                                vm.publishVideo(
                                    videoUrl = videoUrl,
                                    coverUrl = coverUrl,
                                    caption = caption,
                                    hashtags = hashtags,
                                    musicTitle = music,
                                    visibility = visibility,
                                    onSuccess = {
                                        onSuccess()
                                        feedStartIndex = 0
                                        currentTab = VibexTab.HOME
                                    }
                                )
                            }
                        )
                    }

                    VibexTab.INBOX -> {
                        InboxScreen(
                            notificationsState = notificationsState,
                            onMarkRead = { id -> vm.markNotificationRead(id) },
                            onMarkAllRead = { list -> vm.markAllNotificationsRead(list) },
                            onOpenNotificationVideo = { videoId ->
                                val list = (publicVideosState as? UiState.Success)?.data.orEmpty()
                                val idx = list.indexOfFirst { it.id == videoId }
                                if (idx >= 0) {
                                    feedStartIndex = idx
                                    currentTab = VibexTab.HOME
                                }
                            }
                        )
                    }

                    VibexTab.PROFILE -> {
                        ProfileScreen(
                            profileState = myProfileState,
                            myVideosState = myVideosState,
                            privateSettings = privateSettings,
                            isBusy = isBusy,
                            onUpdateProfile = { name, username, bio, avatar, onDone ->
                                vm.updateProfile(name, username, bio, avatar, onDone)
                            },
                            onToggleNotifications = { enabled -> vm.setNotificationsEnabled(enabled) },
                            onOpenVideoInFeed = { targetVideo ->
                                val list = (publicVideosState as? UiState.Success)?.data.orEmpty()
                                val idx = list.indexOfFirst { it.id == targetVideo.id }
                                if (idx >= 0) {
                                    feedStartIndex = idx
                                    currentTab = VibexTab.HOME
                                }
                            },
                            onDeleteVideo = { video -> vm.deleteVideo(video) },
                            onSignOut = {
                                signOut(
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onBeforeSignOut = {
                                        vm.closeComments()
                                        vm.closeCreatorProfile()
                                    }
                                )
                            },
                            onGoToUpload = { currentTab = VibexTab.UPLOAD }
                        )
                    }
                }
            }
        }
    }

    selectedVideoForComments?.let { video ->
        CommentsBottomSheet(
            video = video,
            commentsState = commentsState,
            currentUserId = currentUser.uid,
            onDismiss = { vm.closeComments() },
            onSendComment = { text, onSent -> vm.postComment(video, text, onSent) },
            onDeleteComment = { comment -> vm.deleteComment(video, comment.id) }
        )
    }

    selectedCreatorProfile?.let { creator ->
        val creatorVideos = remember(publicVideosState, creator.userId) {
            (publicVideosState as? UiState.Success)?.data
                ?.filter { it.ownerId == creator.userId }
                .orEmpty()
        }
        CreatorProfileDialog(
            creator = creator,
            creatorVideos = creatorVideos,
            isSelf = creator.userId == currentUser.uid,
            isFollowing = followingIds.contains(creator.userId),
            onToggleFollow = { vm.toggleFollow(creator.userId, followingIds.contains(creator.userId)) },
            onOpenVideo = { vid ->
                val list = (publicVideosState as? UiState.Success)?.data.orEmpty()
                val idx = list.indexOfFirst { it.id == vid.id }
                feedStartIndex = if (idx >= 0) idx else 0
                currentTab = VibexTab.HOME
            },
            onDismiss = { vm.closeCreatorProfile() }
        )
    }
}
