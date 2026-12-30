package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.BadgeUnlockCelebrationOverlay
import com.example.ui.screens.GroupHubScreen
import com.example.ui.screens.GroupSpaceScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProfileThemeStudioScreen
import com.example.ui.theme.OnceAWeekTheme
import com.example.ui.viewmodel.AppDestination
import com.example.ui.viewmodel.OnceAWeekViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: OnceAWeekViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        viewModel.handleLaunchGroupIntent(
            intent?.getStringExtra("open_group_id"),
            intent?.getBooleanExtra("open_composer", false) ?: false
        )
        viewModel.handleInviteIntent(intent?.dataString)

        setContent {
            val activeTheme by viewModel.activeTheme.collectAsStateWithLifecycle()
            val appLanguage by viewModel.appLanguage.collectAsStateWithLifecycle()
            val destination by viewModel.destination.collectAsStateWithLifecycle()
            val profile by viewModel.profile.collectAsStateWithLifecycle()
            val summaries by viewModel.groupHubSummaries.collectAsStateWithLifecycle()
            val workspace by viewModel.workspace.collectAsStateWithLifecycle()
            val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
            val serverState by viewModel.serverState.collectAsStateWithLifecycle()
            val discoveredPeers by viewModel.discoveredPeers.collectAsStateWithLifecycle()
            val pendingInviteCode by viewModel.pendingInviteCode.collectAsStateWithLifecycle()
            val myGlobalStats by viewModel.myGlobalStats.collectAsStateWithLifecycle()
            val allGroups by viewModel.allGroups.collectAsStateWithLifecycle()
            val allMembers by viewModel.allMembers.collectAsStateWithLifecycle()
            val allPosts by viewModel.allPosts.collectAsStateWithLifecycle()
            val allComments by viewModel.allComments.collectAsStateWithLifecycle()
            val allReactions by viewModel.allReactions.collectAsStateWithLifecycle()
            val allAlbums by viewModel.allAlbums.collectAsStateWithLifecycle()
            val unlockQueue by viewModel.unlockQueue.collectAsStateWithLifecycle()
            val recentUnlockedIds by viewModel.recentUnlockedIds.collectAsStateWithLifecycle()

            val snackbarHostState = remember { SnackbarHostState() }
            LaunchedEffect(Unit) {
                viewModel.snackbarMessage.collect { msg ->
                    snackbarHostState.showSnackbar(msg)
                }
            }

            val notifLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { }
            LaunchedEffect(profile?.id) {
                if (profile != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val granted = ContextCompat.checkSelfPermission(
                        this@MainActivity,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                    if (!granted) {
                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            }

            OnceAWeekTheme(themeId = activeTheme, appLanguage = appLanguage) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    Crossfade(
                        targetState = destination,
                        label = "screen_crossfade"
                    ) { screen ->
                        when (screen) {
                            AppDestination.Loading -> {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                }
                            }

                            AppDestination.Onboarding -> {
                                OnboardingScreen(
                                    selectedLanguage = appLanguage,
                                    onSelectLanguage = { lang -> viewModel.selectLanguage(lang) },
                                    onCreateProfile = { name, bio, characterId, uri ->
                                        viewModel.saveProfile(name, bio, characterId, uri, isOnboarding = true)
                                    }
                                )
                            }

                            AppDestination.GroupHub -> {
                                GroupHubScreen(
                                    profile = profile,
                                    summaries = summaries,
                                    discoveredPeers = discoveredPeers,
                                    mediaStorage = viewModel.mediaStorage,
                                    pendingInviteCode = pendingInviteCode,
                                    onClearPendingInvite = { viewModel.clearPendingInviteCode() },
                                    onOpenGroup = { gid -> viewModel.openGroup(gid) },
                                    onOpenProfileStudio = { viewModel.openProfileStudio() },
                                    onCreateGroup = { name, desc, emoji, days, hour, minute, requireAll, coverUri ->
                                        viewModel.createGroup(
                                            name, desc, emoji, days, hour, minute, requireAll, coverUri
                                        )
                                    },
                                    onJoinGroup = { code, host ->
                                        viewModel.joinWithFriendshipCode(code, host)
                                    },
                                    onTogglePin = { gid, currentlyPinned ->
                                        viewModel.togglePinGroup(gid, currentlyPinned)
                                    },
                                    onToggleArchive = { gid, currentlyArchived ->
                                        viewModel.toggleArchiveGroup(gid, currentlyArchived)
                                    },
                                    onUpdateCoverPhoto = { gid, uri ->
                                        viewModel.updateGroupCoverPhoto(gid, uri)
                                    }
                                )
                            }

                            is AppDestination.GroupSpace -> {
                                GroupSpaceScreen(
                                    initialTab = screen.initialTab,
                                    openSettingsInitially = screen.openSettingsInitially,
                                    openComposerInitially = screen.openComposerInitially,
                                    workspace = workspace,
                                    allGroups = allGroups,
                                    allMembers = allMembers,
                                    allPosts = allPosts,
                                    allComments = allComments,
                                    allReactions = allReactions,
                                    allAlbums = allAlbums,
                                    myDeviceId = profile?.deviceId,
                                    isSyncing = isSyncing,
                                    discoveredPeers = discoveredPeers,
                                    mediaStorage = viewModel.mediaStorage,
                                    friendshipCodeProvider = { g -> viewModel.buildCurrentFriendshipCode(g) },
                                    onBack = { viewModel.navigateBackToHub() },
                                    onSyncNow = { viewModel.syncGroup(screen.groupId) },
                                    onRotateCode = { viewModel.rotateInviteToken(screen.groupId) },
                                    onVoteApproval = { target, approved ->
                                        viewModel.castApprovalVote(screen.groupId, target, approved)
                                    },
                                    onAddManualEndpoint = { label, host ->
                                        viewModel.addManualEndpoint(screen.groupId, label, host)
                                    },
                                    onAddDiscoveredEndpoint = { label, host ->
                                        viewModel.addDiscoveredEndpoint(screen.groupId, label, host)
                                    },
                                    onRemoveEndpoint = { id -> viewModel.removeEndpoint(id) },
                                    onUpdateSettings = { name, desc, emoji, days, hour, minute, reqAll, coverUri, clearCover ->
                                        viewModel.updateGroupSettings(
                                            screen.groupId, name, desc, emoji, days, hour, minute, reqAll,
                                            coverUri, clearCover
                                        )
                                    },
                                    onTogglePin = { currentlyPinned ->
                                        viewModel.togglePinGroup(screen.groupId, currentlyPinned)
                                    },
                                    onToggleArchive = { currentlyArchived ->
                                        viewModel.toggleArchiveGroup(screen.groupId, currentlyArchived)
                                    },
                                    onSendTestReminder = { g -> viewModel.sendTestReminder(g) },
                                    onSendTestMomentAlert = { g -> viewModel.sendTestMomentNotification(g) },
                                    onLeaveGroup = { viewModel.leaveGroup(screen.groupId) },
                                    onPublishUri = { uri, hintIsVideo, caption, albumId, location ->
                                        viewModel.publishPostFromUri(
                                            screen.groupId, uri, hintIsVideo, caption, albumId,
                                            location?.name, location?.latitude, location?.longitude, location?.countryCode
                                        )
                                    },
                                    onPublishMultipleUris = { uris, caption, albumId, location ->
                                        viewModel.publishMultiPhotoPostFromUris(
                                            screen.groupId, uris, caption, albumId,
                                            location?.name, location?.latitude, location?.longitude, location?.countryCode
                                        )
                                    },
                                    onPublishCameraFile = { file, isVideo, caption, albumId, location ->
                                        viewModel.publishPostFromCameraFile(
                                            screen.groupId, file, isVideo, caption, albumId,
                                            location?.name, location?.latitude, location?.longitude, location?.countryCode
                                        )
                                    },
                                    onExportCollage = { title, subtitle, posts ->
                                        viewModel.shareGroupCollage(title, subtitle, posts)
                                    },
                                    onAddComment = { postId, text, parentId ->
                                        viewModel.addComment(screen.groupId, postId, text, parentId)
                                    },
                                    onTogglePostReaction = { postId, emoji ->
                                        viewModel.togglePostReaction(screen.groupId, postId, emoji)
                                    },
                                    onToggleCommentReaction = { commentId, emoji ->
                                        viewModel.toggleCommentReaction(screen.groupId, commentId, emoji)
                                    },
                                    onAssignPostToAlbum = { postId, albumId ->
                                        viewModel.assignPostToAlbum(postId, albumId)
                                    },
                                    onUpdatePostLocation = { postId, location ->
                                        viewModel.updatePostLocation(
                                            postId, location?.name, location?.latitude, location?.longitude, location?.countryCode
                                        )
                                    },
                                    onDeletePost = { post -> viewModel.deletePost(post) },
                                    onSaveAlbum = { existingId, title, desc, start, end ->
                                        viewModel.saveAlbum(screen.groupId, existingId, title, desc, start, end)
                                    },
                                    onDeleteAlbum = { albumId -> viewModel.deleteAlbum(albumId) },
                                    onMessage = { msg -> viewModel.notify(msg) }
                                )
                            }

                            AppDestination.ProfileStudio -> {
                                ProfileThemeStudioScreen(
                                    profile = profile,
                                    activeTheme = activeTheme,
                                    selectedLanguage = appLanguage,
                                    mediaStorage = viewModel.mediaStorage,
                                    globalStats = myGlobalStats,
                                    recentUnlockedBadgeIds = recentUnlockedIds,
                                    serverPort = serverState.port,
                                    serverRunning = serverState.isRunning,
                                    onBack = { viewModel.navigateBackToHub() },
                                    onSaveProfile = { name, bio, characterId, uri ->
                                        viewModel.saveProfile(name, bio, characterId, uri, isOnboarding = false)
                                    },
                                    onSaveSelectedBadges = { ids -> viewModel.saveSelectedBadges(ids) },
                                    onSelectTheme = { theme -> viewModel.selectTheme(theme) },
                                    onSelectLanguage = { lang -> viewModel.selectLanguage(lang) },
                                    onExportBackup = { uri, pw -> viewModel.exportEncryptedBackup(uri, pw) },
                                    onImportBackup = { uri, pw -> viewModel.importEncryptedBackup(uri, pw) }
                                )
                            }
                        }
                    }

                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = 16.dp, start = 16.dp, end = 16.dp)
                    )

                    BadgeUnlockCelebrationOverlay(
                        queue = unlockQueue,
                        onEquipAndNext = { badgeId -> viewModel.equipBadgeAndDismissUnlock(badgeId) },
                        onDismissCurrent = { viewModel.dismissCurrentBadgeUnlock() }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        viewModel.handleLaunchGroupIntent(
            intent.getStringExtra("open_group_id"),
            intent.getBooleanExtra("open_composer", false)
        )
        viewModel.handleInviteIntent(intent.dataString)
    }
}
