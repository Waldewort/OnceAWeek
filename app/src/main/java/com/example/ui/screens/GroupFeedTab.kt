package com.example.ui.screens

import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.DateScheduleUtils
import com.example.data.GlobalMemberStats
import com.example.data.local.AlbumEntity
import com.example.data.local.CommentEntity
import com.example.data.local.GroupEntity
import com.example.data.local.MediaKind
import com.example.data.local.MomentPostEntity
import com.example.data.local.ReactionEntity
import com.example.data.local.ReactionTarget
import com.example.data.local.allStackMedia
import com.example.data.location.PlaceSelection
import com.example.data.media.MediaStorageManager
import com.example.ui.components.EmojiAvatar
import com.example.ui.components.MemberProfileSheet
import com.example.ui.components.MemoryPointsBadge
import com.example.ui.components.MomentMediaThumbnail
import com.example.ui.components.PolaroidPaperCard
import com.example.ui.components.ReactionChip
import com.example.ui.components.StatusPill
import com.example.ui.components.quickReactionEmojis
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalUiStrings
import com.example.ui.viewmodel.GroupWorkspaceState
import kotlinx.coroutines.delay

private enum class FeedFilter {
    ALL,
    PHOTOS,
    VIDEOS,
    WITH_PLACE
}

@Composable
fun GroupFeedTab(
    workspace: GroupWorkspaceState,
    globalStatsByDevice: Map<String, GlobalMemberStats> = emptyMap(),
    myDeviceId: String?,
    mediaStorage: MediaStorageManager,
    onOpenComposer: () -> Unit,
    onOpenPostOnMap: (MomentPostEntity) -> Unit,
    onAddComment: (postId: String, text: String, parentCommentId: String?) -> Unit,
    onTogglePostReaction: (postId: String, emoji: String) -> Unit,
    onToggleCommentReaction: (commentId: String, emoji: String) -> Unit,
    onAssignPostToAlbum: (postId: String, albumId: String?) -> Unit,
    onUpdatePostLocation: (postId: String, location: PlaceSelection?) -> Unit,
    onDeletePost: (MomentPostEntity) -> Unit,
    onMessage: (String) -> Unit
) {
    val group = workspace.group ?: return
    val ui = LocalUiStrings.current
    val appStrings = LocalAppStrings.current
    var fullscreenPost by remember { mutableStateOf<MomentPostEntity?>(null) }
    var albumAssignPost by remember { mutableStateOf<MomentPostEntity?>(null) }
    var locationEditPost by remember { mutableStateOf<MomentPostEntity?>(null) }
    var selectedAuthorDeviceId by remember { mutableStateOf<String?>(null) }
    var activeFilter by remember { mutableStateOf(FeedFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }

    val today = DateScheduleUtils.todayEpochDay()
    val isDueToday = DateScheduleUtils.isDueToday(group.scheduleDaysCsv)
    val userPostedToday = myDeviceId != null && workspace.posts.any {
        it.authorDeviceId == myDeviceId && it.cycleDateEpochDay == today
    }

    val albumMap = remember(workspace.albums) { workspace.albums.associateBy { it.id } }
    val memberMap = remember(workspace.members) { workspace.members.associateBy { it.deviceId } }
    val streakByDevice = remember(workspace.posts, group.scheduleDaysCsv, globalStatsByDevice) {
        val localMap = workspace.posts
            .groupBy { it.authorDeviceId }
            .mapValues { (_, posts) ->
                DateScheduleUtils.calculateMemberRhythm(
                    scheduleDaysCsv = group.scheduleDaysCsv,
                    postedEpochDays = posts.map { it.cycleDateEpochDay }.toSet()
                ).currentStreak
            }
        val allIds = localMap.keys + globalStatsByDevice.keys
        allIds.associateWith { id ->
            maxOf(localMap[id] ?: 0, globalStatsByDevice[id]?.currentBestStreak ?: 0)
        }
    }

    val filteredPosts = remember(workspace.posts, activeFilter, searchQuery, albumMap) {
        val q = searchQuery.trim().lowercase()
        workspace.posts.filter { post ->
            val filterOk = when (activeFilter) {
                FeedFilter.ALL -> true
                FeedFilter.PHOTOS -> post.mediaType == MediaKind.IMAGE
                FeedFilter.VIDEOS -> post.mediaType == MediaKind.VIDEO
                FeedFilter.WITH_PLACE -> !post.locationName.isNullOrBlank()
            }
            if (!filterOk) return@filter false
            if (q.isEmpty()) return@filter true
            val albumTitle = post.albumId?.let { albumMap[it]?.title.orEmpty() }.orEmpty()
            post.caption.lowercase().contains(q) ||
                post.locationName.orEmpty().lowercase().contains(q) ||
                post.authorName.lowercase().contains(q) ||
                albumTitle.lowercase().contains(q)
        }
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val useTwoColumns = maxWidth >= 900.dp
        val maxContentWidth = if (useTwoColumns) 1040.dp else 600.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = maxContentWidth),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                CyclePromptBanner(
                    group = group,
                    isDueToday = isDueToday,
                    userPostedToday = userPostedToday,
                    onOpenComposer = onOpenComposer
                )
            }

            if (group.pendingJoinState == "WAITING_APPROVAL") {
                item {
                    PolaroidPaperCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(text = "🔐", fontSize = 28.sp)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = ui.waitingApproval,
                                style = MaterialTheme.typography.titleMedium,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            StatusPill(
                                label = group.pendingVerificationCode ?: "------",
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            if (workspace.posts.isNotEmpty()) {
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(ui.feedSearchPlaceholder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = ui.clear, modifier = Modifier.size(18.dp))
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("feed_search_input")
                    )
                }
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FeedFilter.entries.forEach { filter ->
                            val filterLabel = when (filter) {
                                FeedFilter.ALL -> ui.filterAll
                                FeedFilter.PHOTOS -> ui.filterPhotos
                                FeedFilter.VIDEOS -> ui.filterVideos
                                FeedFilter.WITH_PLACE -> ui.filterWithPlace
                            }
                            FilterChip(
                                selected = activeFilter == filter,
                                onClick = { activeFilter = filter },
                                label = { Text(filterLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag("feed_filter_${filter.name}")
                            )
                        }
                    }
                }
            }

            if (workspace.posts.isEmpty()) {
                item {
                    PolaroidPaperCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(68.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PhotoCamera,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = ui.noMomentsYet,
                                style = MaterialTheme.typography.titleLarge,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = onOpenComposer,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("empty_feed_post_button")
                            ) {
                                Icon(Icons.Rounded.PhotoCamera, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(ui.share, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            } else if (filteredPosts.isEmpty()) {
                item {
                    PolaroidPaperCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = ui.noMatches,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp)
                        )
                    }
                }
            } else if (useTwoColumns) {
                val postPairs = filteredPosts.chunked(2)
                items(postPairs.size, key = { idx -> "feed_row_${postPairs[idx].first().id}" }) { rowIdx ->
                    val commentReactions = remember(workspace.reactions) {
                        workspace.reactions.filter { it.targetType == ReactionTarget.COMMENT }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        postPairs[rowIdx].forEach { post ->
                            val postComments = remember(workspace.comments, post.id) {
                                workspace.comments.filter { it.postId == post.id }
                            }
                            val postReactions = remember(workspace.reactions, post.id) {
                                workspace.reactions.filter {
                                    it.targetType == ReactionTarget.POST && it.targetId == post.id
                                }
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                MomentPolaroidCard(
                                    post = post,
                                    album = post.albumId?.let { albumMap[it] },
                                    comments = postComments,
                                    postReactions = postReactions,
                                    allCommentReactions = commentReactions,
                                    streakByDevice = streakByDevice,
                                    myDeviceId = myDeviceId,
                                    mediaStorage = mediaStorage,
                                    onOpenAuthorProfile = { deviceId -> selectedAuthorDeviceId = deviceId },
                                    onOpenFullscreen = { fullscreenPost = post },
                                    onOpenLocation = { onOpenPostOnMap(post) },
                                    onTogglePostReaction = { emoji -> onTogglePostReaction(post.id, emoji) },
                                    onToggleCommentReaction = onToggleCommentReaction,
                                    onAddComment = { text, parentId -> onAddComment(post.id, text, parentId) },
                                    onOpenAlbumPicker = { albumAssignPost = post },
                                    onOpenLocationPicker = { locationEditPost = post },
                                    onDeletePost = { onDeletePost(post) }
                                )
                            }
                        }
                        if (postPairs[rowIdx].size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            } else {
                items(filteredPosts, key = { it.id }) { post ->
                    val postComments = remember(workspace.comments, post.id) {
                        workspace.comments.filter { it.postId == post.id }
                    }
                    val postReactions = remember(workspace.reactions, post.id) {
                        workspace.reactions.filter {
                            it.targetType == ReactionTarget.POST && it.targetId == post.id
                        }
                    }
                    val commentReactions = remember(workspace.reactions) {
                        workspace.reactions.filter { it.targetType == ReactionTarget.COMMENT }
                    }
                    MomentPolaroidCard(
                        post = post,
                        album = post.albumId?.let { albumMap[it] },
                        comments = postComments,
                        postReactions = postReactions,
                        allCommentReactions = commentReactions,
                        streakByDevice = streakByDevice,
                        myDeviceId = myDeviceId,
                        mediaStorage = mediaStorage,
                        onOpenAuthorProfile = { deviceId -> selectedAuthorDeviceId = deviceId },
                        onOpenFullscreen = { fullscreenPost = post },
                        onOpenLocation = { onOpenPostOnMap(post) },
                        onTogglePostReaction = { emoji -> onTogglePostReaction(post.id, emoji) },
                        onToggleCommentReaction = onToggleCommentReaction,
                        onAddComment = { text, parentId -> onAddComment(post.id, text, parentId) },
                        onOpenAlbumPicker = { albumAssignPost = post },
                        onOpenLocationPicker = { locationEditPost = post },
                        onDeletePost = { onDeletePost(post) }
                    )
                }
            }
        }
    }

    fullscreenPost?.let { post ->
        FullscreenMediaDialog(
            post = post,
            mediaStorage = mediaStorage,
            onDismiss = { fullscreenPost = null }
        )
    }

    albumAssignPost?.let { post ->
        AssignAlbumDialog(
            albums = workspace.albums,
            currentAlbumId = post.albumId,
            onDismiss = { albumAssignPost = null },
            onSelect = { albumId ->
                onAssignPostToAlbum(post.id, albumId)
                albumAssignPost = null
            }
        )
    }

    locationEditPost?.let { post ->
        LocationPickerDialog(
            initialPlace = if (!post.locationName.isNullOrBlank()) {
                PlaceSelection(
                    name = post.locationName,
                    latitude = post.latitude,
                    longitude = post.longitude,
                    countryCode = post.countryCode
                )
            } else null,
            onDismiss = { locationEditPost = null },
            onSelect = { place ->
                onUpdatePostLocation(post.id, place)
                locationEditPost = null
            },
            onMessage = onMessage
        )
    }

    selectedAuthorDeviceId?.let { deviceId ->
        val member = memberMap[deviceId]
        val authorPosts = workspace.posts.filter { it.authorDeviceId == deviceId }
        val fallbackPost = authorPosts.maxByOrNull { it.createdAt }
        val stats = DateScheduleUtils.calculateMemberRhythm(
            scheduleDaysCsv = group.scheduleDaysCsv,
            postedEpochDays = authorPosts.map { it.cycleDateEpochDay }.toSet()
        )
        val gStats = globalStatsByDevice[deviceId] ?: GlobalMemberStats(
            currentBestStreak = stats.currentStreak,
            longestBestStreak = stats.longestStreak,
            memoryPoints = authorPosts.size,
            totalMoments = authorPosts.size,
            groupCount = 1,
            joinedAtMillis = member?.joinedAt ?: 0L
        )
        MemberProfileSheet(
            displayName = member?.displayName ?: fallbackPost?.authorName ?: ui.member,
            avatarEmoji = member?.avatarEmoji ?: fallbackPost?.authorEmoji ?: "char_hiker",
            avatarFile = null,
            bio = member?.bio.orEmpty(),
            isSelf = member?.isLocalSelf == true || deviceId == myDeviceId,
            joinedAtMillis = member?.joinedAt,
            totalMomentsInGroup = authorPosts.size,
            rhythmStats = stats,
            globalStats = gStats,
            onDismiss = { selectedAuthorDeviceId = null }
        )
    }
}

@Composable
private fun CyclePromptBanner(
    group: GroupEntity,
    isDueToday: Boolean,
    userPostedToday: Boolean,
    onOpenComposer: () -> Unit
) {
    val ui = LocalUiStrings.current
    val lang = LocalAppLanguage.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = when {
            isDueToday && !userPostedToday -> MaterialTheme.colorScheme.primaryContainer
            userPostedToday -> MaterialTheme.colorScheme.secondaryContainer
            else -> MaterialTheme.colorScheme.surfaceContainerLow
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = when {
                    isDueToday && !userPostedToday -> ui.dueToday
                    userPostedToday -> ui.doneToday
                    else -> DateScheduleUtils.formatScheduleSummary(
                        group.scheduleDaysCsv,
                        group.scheduleHour,
                        group.scheduleMinute,
                        language = lang
                    )
                },
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (!userPostedToday && group.pendingJoinState == "JOINED") {
                Button(
                    onClick = onOpenComposer,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("cycle_banner_post_button")
                ) {
                    Text(ui.share, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MomentPolaroidCard(
    post: MomentPostEntity,
    album: AlbumEntity?,
    comments: List<CommentEntity>,
    postReactions: List<ReactionEntity>,
    allCommentReactions: List<ReactionEntity>,
    streakByDevice: Map<String, Int>,
    myDeviceId: String?,
    mediaStorage: MediaStorageManager,
    onOpenAuthorProfile: (String) -> Unit,
    onOpenFullscreen: () -> Unit,
    onOpenLocation: () -> Unit,
    onTogglePostReaction: (String) -> Unit,
    onToggleCommentReaction: (commentId: String, emoji: String) -> Unit,
    onAddComment: (text: String, parentCommentId: String?) -> Unit,
    onOpenAlbumPicker: () -> Unit,
    onOpenLocationPicker: () -> Unit,
    onDeletePost: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    var commentsExpanded by remember { mutableStateOf(comments.isNotEmpty()) }
    var commentDraft by remember { mutableStateOf("") }
    var replyTarget by remember { mutableStateOf<CommentEntity?>(null) }
    var showHeartBurst by remember { mutableStateOf(false) }
    val ui = LocalUiStrings.current
    val appStrings = LocalAppStrings.current
    val lang = LocalAppLanguage.current

    LaunchedEffect(showHeartBurst) {
        if (showHeartBurst) {
            delay(650)
            showHeartBurst = false
        }
    }

    val heartScale by animateFloatAsState(
        targetValue = if (showHeartBurst) 1.2f else 0.4f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "heart_burst"
    )

    PolaroidPaperCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Author + Takt-Siegel + optional location row (tappable to open profile)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onOpenAuthorProfile(post.authorDeviceId) }
                ) {
                    EmojiAvatar(emoji = post.authorEmoji, size = 38.dp)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onOpenAuthorProfile(post.authorDeviceId) }
                    ) {
                        Text(
                            text = post.authorName,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        MemoryPointsBadge(
                            points = streakByDevice[post.authorDeviceId] ?: 0,
                            compact = true
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = DateScheduleUtils.formatRelativeDay(post.createdAt, language = lang),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false
                        )
                        if (!post.locationName.isNullOrBlank()) {
                            Text(
                                text = "·",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable {
                                        if (post.latitude != null && post.longitude != null) {
                                            onOpenLocation()
                                        }
                                    }
                                    .padding(horizontal = 2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = post.locationName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                if (album != null) {
                    Box(modifier = Modifier.widthIn(max = 120.dp)) {
                        StatusPill(
                            label = album.title,
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = ui.options)
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = if (post.locationName.isNullOrBlank()) com.example.ui.i18n.LocalAppStrings.current.addLocation
                                    else com.example.ui.i18n.LocalAppStrings.current.editLocation,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.AddLocationAlt,
                                    null,
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onOpenLocationPicker()
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = com.example.ui.i18n.LocalAppStrings.current.album,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.CollectionsBookmark,
                                    null,
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onOpenAlbumPicker()
                            }
                        )
                        if (post.authorDeviceId == myDeviceId) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = com.example.ui.i18n.LocalAppStrings.current.delete,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onDeletePost()
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Polaroid Media Frame with tap fullscreen + double-tap heart burst
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 4.2f)
                    .clip(RoundedCornerShape(10.dp))
                    .pointerInput(post.id) {
                        detectTapGestures(
                            onTap = { onOpenFullscreen() },
                            onDoubleTap = {
                                showHeartBurst = true
                                val alreadyHearted = postReactions.any {
                                    it.authorDeviceId == myDeviceId && it.emoji == "❤️"
                                }
                                if (!alreadyHearted) {
                                    onTogglePostReaction("❤️")
                                }
                            }
                        )
                    }
            ) {
                val stackItems = remember(post.id, post.extraMediaJson) { post.allStackMedia() }
                if (stackItems.size > 1) {
                    val pagerState = rememberPagerState(pageCount = { stackItems.size })
                    Box(modifier = Modifier.fillMaxSize()) {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxSize()
                        ) { page ->
                            val item = stackItems[page]
                            val file = remember(item.fileName, item.mediaType) {
                                runCatching { mediaStorage.getMediaFile(item.mediaType, item.fileName) }.getOrNull()
                                    ?.takeIf { it.exists() }
                            }
                            if (file != null) {
                                AsyncImage(
                                    model = file,
                                    contentDescription = ui.photoXofY(page + 1, stackItems.size),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(ui.loading, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.Black.copy(alpha = 0.58f),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                        ) {
                            Text(
                                text = "${pagerState.currentPage + 1} / ${stackItems.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(stackItems.size) { dotIdx ->
                                val active = dotIdx == pagerState.currentPage
                                Box(
                                    modifier = Modifier
                                        .size(if (active) 8.dp else 6.dp)
                                        .clip(CircleShape)
                                        .background(if (active) Color.White else Color.White.copy(alpha = 0.45f))
                                )
                            }
                        }
                    }
                } else {
                    MomentMediaThumbnail(
                        post = post,
                        mediaStorage = mediaStorage,
                        useFullImage = true,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                androidx.compose.animation.AnimatedVisibility(
                    visible = showHeartBurst,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.92f),
                        modifier = Modifier
                            .size(84.dp)
                            .scale(heartScale)
                    )
                }
            }

            if (post.caption.isNotBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = post.caption,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Normal),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Wrapping emoji reactions row
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickReactionEmojis.forEach { emoji ->
                    val matching = postReactions.filter { it.emoji == emoji }
                    val mine = matching.any { it.authorDeviceId == myDeviceId }
                    ReactionChip(
                        emoji = emoji,
                        count = matching.size,
                        selected = mine,
                        onClick = { onTogglePostReaction(emoji) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

            // Dedicated non-overlapping comment action bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(
                    onClick = { commentsExpanded = !commentsExpanded },
                    modifier = Modifier.testTag("toggle_comments_${post.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = ui.commentsTitle,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when (comments.size) {
                            0 -> ui.commentButton
                            1 -> ui.oneComment
                            else -> ui.manyComments(comments.size)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            AnimatedVisibility(visible = commentsExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val topLevel = comments.filter { it.parentCommentId == null }
                    val repliesByParent = comments.filter { it.parentCommentId != null }
                        .groupBy { it.parentCommentId!! }

                    topLevel.forEach { comment ->
                        CommentTreeNode(
                            comment = comment,
                            repliesByParent = repliesByParent,
                            allCommentReactions = allCommentReactions,
                            streakByDevice = streakByDevice,
                            myDeviceId = myDeviceId,
                            depth = 0,
                            onOpenAuthorProfile = onOpenAuthorProfile,
                            onReply = { replyTarget = it },
                            onToggleReaction = onToggleCommentReaction
                        )
                    }

                    if (replyTarget != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = ui.replyingTo(replyTarget!!.authorName),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { replyTarget = null }) {
                                Icon(Icons.Rounded.Close, contentDescription = appStrings.cancel, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = commentDraft,
                            onValueChange = { commentDraft = it },
                            placeholder = {
                                Text(
                                    if (replyTarget != null) ui.replyPlaceholder else ui.commentPlaceholder,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("comment_input_${post.id}")
                        )
                        IconButton(
                            onClick = {
                                if (commentDraft.isNotBlank()) {
                                    onAddComment(commentDraft, replyTarget?.id)
                                    commentDraft = ""
                                    replyTarget = null
                                }
                            },
                            enabled = commentDraft.isNotBlank(),
                            modifier = Modifier.testTag("send_comment_${post.id}")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = ui.send,
                                tint = if (commentDraft.isNotBlank()) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CommentTreeNode(
    comment: CommentEntity,
    repliesByParent: Map<String, List<CommentEntity>>,
    allCommentReactions: List<ReactionEntity>,
    streakByDevice: Map<String, Int>,
    myDeviceId: String?,
    depth: Int,
    onOpenAuthorProfile: (String) -> Unit,
    onReply: (CommentEntity) -> Unit,
    onToggleReaction: (commentId: String, emoji: String) -> Unit
) {
    val indentDp = (depth.coerceAtMost(3) * 16).dp
    val reactions = allCommentReactions.filter { it.targetId == comment.id }
    val ui = LocalUiStrings.current
    val lang = LocalAppLanguage.current
    Column(modifier = Modifier.padding(start = indentDp)) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (depth == 0) MaterialTheme.colorScheme.surfaceContainerLow
            else MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onOpenAuthorProfile(comment.authorDeviceId) }
                ) {
                    EmojiAvatar(emoji = comment.authorEmoji, size = 24.dp)
                    Text(
                        text = comment.authorName,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    MemoryPointsBadge(
                        points = streakByDevice[comment.authorDeviceId] ?: 0,
                        compact = true
                    )
                    Text(
                        text = "· ${DateScheduleUtils.formatRelativeDay(comment.createdAt, language = lang)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = comment.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("❤️", "😂", "✨").forEach { emoji ->
                        val matching = reactions.filter { it.emoji == emoji }
                        val mine = matching.any { it.authorDeviceId == myDeviceId }
                        ReactionChip(
                            emoji = emoji,
                            count = matching.size,
                            selected = mine,
                            onClick = { onToggleReaction(comment.id, emoji) }
                        )
                    }
                    TextButton(
                        onClick = { onReply(comment) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Reply,
                            contentDescription = ui.replyButton,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(ui.replyButton, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        val children = repliesByParent[comment.id].orEmpty()
        if (children.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                children.forEach { reply ->
                    CommentTreeNode(
                        comment = reply,
                        repliesByParent = repliesByParent,
                        allCommentReactions = allCommentReactions,
                        streakByDevice = streakByDevice,
                        myDeviceId = myDeviceId,
                        depth = depth + 1,
                        onOpenAuthorProfile = onOpenAuthorProfile,
                        onReply = onReply,
                        onToggleReaction = onToggleReaction
                    )
                }
            }
        }
    }
}

@Composable
fun FullscreenMediaDialog(
    post: MomentPostEntity,
    mediaStorage: MediaStorageManager,
    onDismiss: () -> Unit
) {
    val file = runCatching { mediaStorage.getMediaFile(post.mediaType, post.mediaFileName) }.getOrNull()
    val ui = LocalUiStrings.current
    val lang = LocalAppLanguage.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.94f))
                .imePadding()
        ) {
            if (file != null && file.exists()) {
                if (post.mediaType == MediaKind.VIDEO) {
                    AndroidView(
                        factory = { ctx ->
                            VideoView(ctx).apply {
                                val controller = MediaController(ctx)
                                controller.setAnchorView(this)
                                setMediaController(controller)
                                setVideoURI(Uri.fromFile(file))
                                setOnPreparedListener { mp ->
                                    mp.isLooping = true
                                    start()
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.Center)
                    )
                } else {
                val stackItems = remember(post.id, post.extraMediaJson) { post.allStackMedia() }
                if (stackItems.size > 1) {
                    val pagerState = rememberPagerState(pageCount = { stackItems.size })
                    Box(modifier = Modifier.fillMaxSize()) {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxSize()
                        ) { page ->
                            val item = stackItems[page]
                            val pageFile = remember(item.fileName, item.mediaType) {
                                runCatching { mediaStorage.getMediaFile(item.mediaType, item.fileName) }.getOrNull()
                                    ?.takeIf { it.exists() }
                            }
                            if (pageFile != null) {
                                AsyncImage(
                                    model = pageFile,
                                    contentDescription = ui.photoXofY(page + 1, stackItems.size),
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(vertical = 56.dp)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.Black.copy(alpha = 0.6f),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .statusBarsPadding()
                                .padding(top = 12.dp, start = 16.dp)
                        ) {
                            Text(
                                text = "${pagerState.currentPage + 1} / ${stackItems.size}",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                } else {
                    AsyncImage(
                        model = file,
                        contentDescription = post.caption.ifBlank { ui.fullscreenDesc },
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 56.dp)
                    )
                }
                }
            } else {
                Text(
                    text = ui.notLoadedYet,
                    color = Color.White,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 8.dp, end = 16.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.5f))
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.content_desc_close),
                    tint = Color.White
                )
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.58f))
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EmojiAvatar(emoji = post.authorEmoji, size = 28.dp)
                    Text(
                        text = "${post.authorName} · ${DateScheduleUtils.formatDateTime(post.createdAt, language = lang)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (!post.locationName.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = post.locationName,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                }
                if (post.caption.isNotBlank()) {
                    Text(
                        text = post.caption,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                }
            }
        }
    }
}

@Composable
private fun AssignAlbumDialog(
    albums: List<AlbumEntity>,
    currentAlbumId: String?,
    onDismiss: () -> Unit,
    onSelect: (String?) -> Unit
) {
    val ui = LocalUiStrings.current
    val appStrings = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(appStrings.album, style = MaterialTheme.typography.headlineSmall) },
        text = {
            if (albums.isEmpty()) {
                Text(ui.noAlbumsYet)
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    albums.forEach { album ->
                        val active = album.id == currentAlbumId
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(album.id) }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = album.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    if (currentAlbumId != null) {
                        TextButton(onClick = { onSelect(null) }) {
                            Text(ui.remove)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(appStrings.close) }
        }
    )
}
