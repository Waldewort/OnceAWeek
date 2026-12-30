package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BadgeCatalog
import com.example.data.GlobalMemberStats
import com.example.data.local.AlbumEntity
import com.example.data.local.CommentEntity
import com.example.data.local.GroupEntity
import com.example.data.local.GroupMemberEntity
import com.example.data.local.MemberRole
import com.example.data.local.MomentPostEntity
import com.example.data.local.ReactionEntity
import com.example.data.location.PlaceSelection
import com.example.data.media.MediaStorageManager
import com.example.network.DiscoveredPeer
import com.example.ui.viewmodel.GroupWorkspaceState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupSpaceScreen(
    initialTab: Int = 0,
    openSettingsInitially: Boolean = false,
    openComposerInitially: Boolean = false,
    workspace: GroupWorkspaceState,
    allGroups: List<GroupEntity> = emptyList(),
    allMembers: List<GroupMemberEntity> = emptyList(),
    allPosts: List<MomentPostEntity> = emptyList(),
    allComments: List<CommentEntity> = emptyList(),
    allReactions: List<ReactionEntity> = emptyList(),
    allAlbums: List<AlbumEntity> = emptyList(),
    myDeviceId: String?,
    isSyncing: Boolean,
    discoveredPeers: List<DiscoveredPeer> = emptyList(),
    mediaStorage: MediaStorageManager,
    friendshipCodeProvider: (GroupEntity) -> String,
    onBack: () -> Unit,
    onSyncNow: () -> Unit,
    onRotateCode: () -> Unit,
    onVoteApproval: (targetDeviceId: String, approved: Boolean) -> Unit,
    onAddManualEndpoint: (label: String, hostPort: String) -> Unit,
    onAddDiscoveredEndpoint: (label: String, hostPort: String) -> Unit = { _, _ -> },
    onRemoveEndpoint: (endpointId: String) -> Unit,
    onUpdateSettings: (
        name: String,
        description: String,
        coverEmoji: String,
        days: Set<Int>,
        hour: Int,
        minute: Int,
        requireAllApprovals: Boolean,
        coverPhotoUri: Uri?,
        clearCoverPhoto: Boolean
    ) -> Unit,
    onTogglePin: (currentlyPinned: Boolean) -> Unit,
    onToggleArchive: (currentlyArchived: Boolean) -> Unit,
    onSendTestReminder: (GroupEntity) -> Unit,
    onSendTestMomentAlert: (GroupEntity) -> Unit = {},
    onLeaveGroup: () -> Unit,
    onPublishUri: (uri: Uri, hintIsVideo: Boolean?, caption: String, albumId: String?, location: PlaceSelection?) -> Unit,
    onPublishMultipleUris: (uris: List<Uri>, caption: String, albumId: String?, location: PlaceSelection?) -> Unit = { _, _, _, _ -> },
    onPublishCameraFile: (file: java.io.File, isVideo: Boolean, caption: String, albumId: String?, location: PlaceSelection?) -> Unit,
    onExportCollage: (title: String, subtitle: String, posts: List<MomentPostEntity>) -> Unit = { _, _, _ -> },
    onAddComment: (postId: String, text: String, parentCommentId: String?) -> Unit,
    onTogglePostReaction: (postId: String, emoji: String) -> Unit,
    onToggleCommentReaction: (commentId: String, emoji: String) -> Unit,
    onAssignPostToAlbum: (postId: String, albumId: String?) -> Unit,
    onUpdatePostLocation: (postId: String, location: PlaceSelection?) -> Unit,
    onDeletePost: (MomentPostEntity) -> Unit,
    onSaveAlbum: (existingId: String?, title: String, desc: String, startDay: Long?, endDay: Long?) -> Unit,
    onDeleteAlbum: (albumId: String) -> Unit,
    onMessage: (String) -> Unit
) {
    val group = workspace.group
    var currentTab by remember(group?.id, initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 3)) }
    var showSettings by remember(group?.id, openSettingsInitially) { mutableStateOf(openSettingsInitially) }
    var showComposer by remember(group?.id, openComposerInitially) { mutableStateOf(openComposerInitially) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var focusedMapPostId by remember { mutableStateOf<String?>(null) }
    var focusedCalendarEpochDay by remember { mutableStateOf<Long?>(null) }
    var focusedCalendarPostId by remember { mutableStateOf<String?>(null) }

    BackHandler(onBack = {
        if (showSettings) showSettings = false else onBack()
    })

    val pendingApprovals = workspace.members.count {
        it.role == MemberRole.PENDING_APPROVAL && !it.isLocalSelf
    }

    val effectiveGroups = remember(allGroups, workspace.group) {
        if (allGroups.isNotEmpty()) allGroups else listOfNotNull(workspace.group)
    }
    val effectiveMembers = remember(allMembers, workspace.members) {
        if (allMembers.isNotEmpty()) allMembers else workspace.members
    }
    val effectivePosts = remember(allPosts, workspace.posts) {
        if (allPosts.isNotEmpty()) allPosts else workspace.posts
    }
    val effectiveComments = remember(allComments, workspace.comments) {
        if (allComments.isNotEmpty()) allComments else workspace.comments
    }
    val effectiveReactions = remember(allReactions, workspace.reactions) {
        if (allReactions.isNotEmpty()) allReactions else workspace.reactions
    }
    val effectiveAlbums = remember(allAlbums, workspace.albums) {
        if (allAlbums.isNotEmpty()) allAlbums else workspace.albums
    }
    val globalStatsByDevice: Map<String, GlobalMemberStats> = remember(
        effectiveGroups, effectiveMembers, effectivePosts, effectiveComments, effectiveReactions, effectiveAlbums,
        workspace.members, workspace.posts
    ) {
        val deviceIds = (workspace.members.map { it.deviceId } + workspace.posts.map { it.authorDeviceId }).toSet()
        deviceIds.associateWith { deviceId ->
            BadgeCatalog.computeGlobalStatsForDevice(
                deviceId = deviceId,
                groups = effectiveGroups,
                allMembers = effectiveMembers,
                allPosts = effectivePosts,
                allComments = effectiveComments,
                allReactions = effectiveReactions,
                allAlbums = effectiveAlbums
            )
        }
    }

    if (showSettings) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.navigationBars,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    ),
                    navigationIcon = {
                        IconButton(
                            onClick = { showSettings = false },
                            modifier = Modifier.testTag("settings_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.content_desc_back)
                            )
                        }
                    },
                    title = {
                        Text(
                            text = com.example.ui.i18n.LocalSettingsStrings.current.settingsTitle,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    actions = {
                        IconButton(
                            onClick = { showHelpDialog = true },
                            modifier = Modifier.testTag("settings_help_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                                contentDescription = com.example.ui.i18n.LocalSettingsStrings.current.helpDesc,
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                )
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.TopCenter
            ) {
                GroupCircleTab(
                    workspace = workspace,
                    globalStatsByDevice = globalStatsByDevice,
                    discoveredPeers = discoveredPeers,
                    myDeviceId = myDeviceId,
                    isSyncing = isSyncing,
                    mediaStorage = mediaStorage,
                    friendshipCode = group?.let(friendshipCodeProvider).orEmpty(),
                    onSyncNow = onSyncNow,
                    onRotateCode = onRotateCode,
                    onVoteApproval = onVoteApproval,
                    onAddManualEndpoint = onAddManualEndpoint,
                    onAddDiscoveredEndpoint = onAddDiscoveredEndpoint,
                    onRemoveEndpoint = onRemoveEndpoint,
                    onUpdateSettings = onUpdateSettings,
                    onTogglePin = { if (group != null) onTogglePin(group.isPinned) },
                    onToggleArchive = { if (group != null) onToggleArchive(group.isArchived) },
                    onOpenHelp = { showHelpDialog = true },
                    onSendTestReminder = onSendTestReminder,
                    onSendTestMomentAlert = onSendTestMomentAlert,
                    onLeaveGroup = onLeaveGroup,
                    onCopyFeedback = onMessage
                )
            }
        }
    } else {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 700.dp

            val tabContent: @Composable () -> Unit = {
                when (currentTab) {
                    0 -> GroupFeedTab(
                        workspace = workspace,
                        globalStatsByDevice = globalStatsByDevice,
                        myDeviceId = myDeviceId,
                        mediaStorage = mediaStorage,
                        onOpenComposer = { showComposer = true },
                        onOpenPostOnMap = { post ->
                            focusedMapPostId = post.id
                            currentTab = 2
                        },
                        onAddComment = onAddComment,
                        onTogglePostReaction = onTogglePostReaction,
                        onToggleCommentReaction = onToggleCommentReaction,
                        onAssignPostToAlbum = onAssignPostToAlbum,
                        onUpdatePostLocation = onUpdatePostLocation,
                        onDeletePost = onDeletePost,
                        onMessage = onMessage
                    )
                    1 -> GroupCalendarTab(
                        workspace = workspace,
                        mediaStorage = mediaStorage,
                        focusedEpochDay = focusedCalendarEpochDay,
                        focusedPostId = focusedCalendarPostId,
                        onClearFocus = {
                            focusedCalendarEpochDay = null
                            focusedCalendarPostId = null
                        }
                    )
                    2 -> GroupMapTab(
                        workspace = workspace,
                        mediaStorage = mediaStorage,
                        focusedPostId = focusedMapPostId,
                        onClearFocusedPost = { focusedMapPostId = null },
                        onOpenPostInCalendar = { post ->
                            focusedCalendarEpochDay = post.cycleDateEpochDay
                            focusedCalendarPostId = post.id
                            currentTab = 1
                        }
                    )
                    3 -> GroupYearAndAlbumsTab(
                        workspace = workspace,
                        globalStatsByDevice = globalStatsByDevice,
                        myDeviceId = myDeviceId,
                        mediaStorage = mediaStorage,
                        onExportCollage = onExportCollage,
                        onSaveAlbum = onSaveAlbum,
                        onDeleteAlbum = onDeleteAlbum
                    )
                }
            }

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.navigationBars,
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background
                        ),
                        navigationIcon = {
                            IconButton(onClick = onBack, modifier = Modifier.testTag("group_back_button")) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(R.string.content_desc_back)
                                )
                            }
                        },
                        title = {
                            Text(
                                text = if (group != null) "${group.coverEmoji} ${group.name}" else com.example.ui.i18n.LocalAppStrings.current.tabMembers,
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        actions = {
                            IconButton(
                                onClick = onSyncNow,
                                enabled = !isSyncing,
                                modifier = Modifier.testTag("group_topbar_sync_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Sync,
                                    contentDescription = com.example.ui.i18n.LocalSettingsStrings.current.syncDesc,
                                    tint = if (isSyncing) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onBackground
                                )
                            }
                            IconButton(
                                onClick = { showSettings = true },
                                modifier = Modifier.testTag("group_topbar_settings_button")
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (pendingApprovals > 0) {
                                            Badge { Text(pendingApprovals.toString()) }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = com.example.ui.i18n.LocalSettingsStrings.current.settingsTitle,
                                        tint = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                            }
                        }
                    )
                },
                floatingActionButton = {
                    if (currentTab == 0 && group?.pendingJoinState == "JOINED") {
                        ExtendedFloatingActionButton(
                            onClick = { showComposer = true },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.AddAPhoto,
                                    contentDescription = com.example.ui.i18n.LocalSettingsStrings.current.shareFab,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            text = { Text(com.example.ui.i18n.LocalSettingsStrings.current.shareFab, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.testTag("group_add_moment_fab")
                        )
                    }
                },
                bottomBar = {
                    if (!useNavRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            NavigationBarItem(
                                selected = currentTab == 0,
                                onClick = { currentTab = 0 },
                                icon = {
                                    Icon(
                                        if (currentTab == 0) Icons.Rounded.PhotoLibrary else Icons.Outlined.PhotoLibrary,
                                        contentDescription = com.example.ui.i18n.LocalAppStrings.current.tabFeed
                                    )
                                },
                                label = { Text(com.example.ui.i18n.LocalAppStrings.current.tabFeed, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag("tab_feed")
                            )
                            NavigationBarItem(
                                selected = currentTab == 1,
                                onClick = { currentTab = 1 },
                                icon = {
                                    Icon(
                                        if (currentTab == 1) Icons.Rounded.CalendarMonth else Icons.Outlined.CalendarMonth,
                                        contentDescription = com.example.ui.i18n.LocalAppStrings.current.tabCalendar
                                    )
                                },
                                label = { Text(com.example.ui.i18n.LocalAppStrings.current.tabCalendar, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag("tab_calendar")
                            )
                            NavigationBarItem(
                                selected = currentTab == 2,
                                onClick = { currentTab = 2 },
                                icon = {
                                    Icon(
                                        if (currentTab == 2) Icons.Rounded.Map else Icons.Outlined.Map,
                                        contentDescription = com.example.ui.i18n.LocalAppStrings.current.tabMap
                                    )
                                },
                                label = { Text(com.example.ui.i18n.LocalAppStrings.current.tabMap, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag("tab_map")
                            )
                            NavigationBarItem(
                                selected = currentTab == 3,
                                onClick = { currentTab = 3 },
                                icon = {
                                    Icon(
                                        if (currentTab == 3) Icons.Rounded.CollectionsBookmark else Icons.Outlined.CollectionsBookmark,
                                        contentDescription = com.example.ui.i18n.LocalAppStrings.current.album
                                    )
                                },
                                label = { Text(com.example.ui.i18n.LocalAppStrings.current.album, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag("tab_albums")
                            )
                        }
                    }
                }
            ) { padding ->
                if (useNavRail) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                    ) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxHeight()
                                .windowInsetsPadding(WindowInsets.navigationBars)
                        ) {
                            Spacer(modifier = Modifier.weight(1f))
                            NavigationRailItem(
                                selected = currentTab == 0,
                                onClick = { currentTab = 0 },
                                icon = {
                                    Icon(
                                        if (currentTab == 0) Icons.Rounded.PhotoLibrary else Icons.Outlined.PhotoLibrary,
                                        contentDescription = com.example.ui.i18n.LocalAppStrings.current.tabFeed
                                    )
                                },
                                label = { Text(com.example.ui.i18n.LocalAppStrings.current.tabFeed, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag("tab_feed")
                            )
                            NavigationRailItem(
                                selected = currentTab == 1,
                                onClick = { currentTab = 1 },
                                icon = {
                                    Icon(
                                        if (currentTab == 1) Icons.Rounded.CalendarMonth else Icons.Outlined.CalendarMonth,
                                        contentDescription = com.example.ui.i18n.LocalAppStrings.current.tabCalendar
                                    )
                                },
                                label = { Text(com.example.ui.i18n.LocalAppStrings.current.tabCalendar, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag("tab_calendar")
                            )
                            NavigationRailItem(
                                selected = currentTab == 2,
                                onClick = { currentTab = 2 },
                                icon = {
                                    Icon(
                                        if (currentTab == 2) Icons.Rounded.Map else Icons.Outlined.Map,
                                        contentDescription = com.example.ui.i18n.LocalAppStrings.current.tabMap
                                    )
                                },
                                label = { Text(com.example.ui.i18n.LocalAppStrings.current.tabMap, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag("tab_map")
                            )
                            NavigationRailItem(
                                selected = currentTab == 3,
                                onClick = { currentTab = 3 },
                                icon = {
                                    Icon(
                                        if (currentTab == 3) Icons.Rounded.CollectionsBookmark else Icons.Outlined.CollectionsBookmark,
                                        contentDescription = com.example.ui.i18n.LocalAppStrings.current.album
                                    )
                                },
                                label = { Text(com.example.ui.i18n.LocalAppStrings.current.album, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag("tab_albums")
                            )
                            Spacer(modifier = Modifier.weight(1f))
                        }
                        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            tabContent()
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        tabContent()
                    }
                }
            }
        }
    }

    if (showComposer) {
        MediaComposerSheet(
            albums = workspace.albums,
            mediaStorage = mediaStorage,
            onDismiss = { showComposer = false },
            onPublishUri = onPublishUri,
            onPublishMultipleUris = onPublishMultipleUris,
            onPublishCameraFile = onPublishCameraFile,
            onError = onMessage
        )
    }

    if (showHelpDialog) {
        HelpGuideDialog(onDismiss = { showHelpDialog = false })
    }
}
