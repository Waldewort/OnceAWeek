package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PhotoAlbum
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.DateScheduleUtils
import com.example.data.local.UserProfileEntity
import com.example.data.media.MediaStorageManager
import com.example.network.DiscoveredPeer
import com.example.security.CryptoUtils
import com.example.ui.components.CropMode
import com.example.ui.components.EmojiAvatar
import com.example.ui.components.ImageCropDialog
import com.example.ui.components.PolaroidPaperCard
import com.example.ui.components.extractLastGrapheme
import com.example.ui.components.groupCoverEmojis
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalUiStrings
import com.example.ui.viewmodel.GroupHubCardSummary
import java.io.File

@Composable
fun GroupHubScreen(
    profile: UserProfileEntity?,
    summaries: List<GroupHubCardSummary>,
    discoveredPeers: List<DiscoveredPeer> = emptyList(),
    mediaStorage: MediaStorageManager,
    pendingInviteCode: String? = null,
    onClearPendingInvite: () -> Unit = {},
    onOpenGroup: (String) -> Unit,
    onOpenProfileStudio: () -> Unit,
    onCreateGroup: (
        name: String,
        description: String,
        coverEmoji: String,
        scheduleDays: Set<Int>,
        hour: Int,
        minute: Int,
        requireAllApprovals: Boolean,
        coverPhotoUri: Uri?
    ) -> Unit,
    onJoinGroup: (code: String, manualHostPort: String) -> Unit,
    onTogglePin: (groupId: String, currentlyPinned: Boolean) -> Unit,
    onToggleArchive: (groupId: String, currentlyArchived: Boolean) -> Unit,
    onUpdateCoverPhoto: (groupId: String, uri: Uri?) -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var showJoinDialog by remember { mutableStateOf(false) }
    var prefillJoinCode by remember { mutableStateOf("") }
    var showHelpDialog by remember { mutableStateOf(false) }
    var archiveExpanded by remember { mutableStateOf(false) }
    var coverTargetGroupId by remember { mutableStateOf<String?>(null) }
    var pendingCoverCrop by remember { mutableStateOf<Pair<String, Uri>?>(null) }
    val ui = LocalUiStrings.current
    val appStrings = LocalAppStrings.current

    LaunchedEffect(pendingInviteCode) {
        if (!pendingInviteCode.isNullOrBlank()) {
            prefillJoinCode = pendingInviteCode
            showJoinDialog = true
            onClearPendingInvite()
        }
    }

    val coverPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val gid = coverTargetGroupId
        coverTargetGroupId = null
        if (gid != null && uri != null) {
            pendingCoverCrop = gid to uri
        }
    }

    val avatarFile = profile?.avatarFileName?.let {
        runCatching { mediaStorage.getAvatarFile(it) }.getOrNull()
    }

    val archivedSummaries = remember(summaries) { summaries.filter { it.group.isArchived } }
    val activeSummaries = remember(summaries) { summaries.filter { !it.group.isArchived } }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("hub_create_group_fab")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = com.example.ui.i18n.LocalAppStrings.current.newGroup
                )
            }
        }
    ) { padding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = padding.calculateBottomPadding()),
            contentAlignment = Alignment.TopCenter
        ) {
            val useTwoColumns = maxWidth >= 700.dp
            val maxContentWidth = if (useTwoColumns) 980.dp else 600.dp

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = maxContentWidth)
                    .statusBarsPadding(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Clean minimal album header: full app name + Help, Join, Profile (includes Designs)
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "OnceAWeek",
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.4).sp
                                ),
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Visible
                            )
                            Text(
                                text = when (activeSummaries.size) {
                                    0 -> com.example.ui.i18n.LocalAppStrings.current.hubSubtitleZero
                                    1 -> com.example.ui.i18n.LocalAppStrings.current.hubSubtitleOne
                                    else -> com.example.ui.i18n.LocalAppStrings.current.hubSubtitleMany(activeSummaries.size)
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            IconButton(
                                onClick = { showHelpDialog = true },
                                modifier = Modifier.testTag("hub_help_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                                    contentDescription = ui.help,
                                    tint = MaterialTheme.colorScheme.onBackground
                                )
                            }
                            IconButton(
                                onClick = { showJoinDialog = true },
                                modifier = Modifier.testTag("hub_join_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.GroupAdd,
                                    contentDescription = com.example.ui.i18n.LocalAppStrings.current.joinGroup,
                                    tint = MaterialTheme.colorScheme.onBackground
                                )
                            }
                            IconButton(
                                onClick = onOpenProfileStudio,
                                modifier = Modifier.testTag("hub_profile_button")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    EmojiAvatar(
                                        emoji = profile?.avatarEmoji ?: "char_hiker",
                                        avatarFile = avatarFile,
                                        size = 32.dp
                                    )
                                }
                            }
                        }
                    }
                }

                // Archived section at the top when any group is archived
                if (archivedSummaries.isNotEmpty()) {
                    item(key = "archived_section_header") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            PolaroidPaperCard(
                                onClick = { archiveExpanded = !archiveExpanded },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("hub_archived_toggle")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Archive,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "${com.example.ui.i18n.LocalAppStrings.current.archivedGroups} (${archivedSummaries.size})",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = if (archiveExpanded) Icons.Rounded.ExpandLess
                                        else Icons.Rounded.ExpandMore,
                                        contentDescription = if (archiveExpanded) ui.collapse else ui.expand,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            AnimatedVisibility(visible = archiveExpanded) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    archivedSummaries.forEach { item ->
                                        val coverFile = item.group.coverPhotoFileName?.let {
                                            runCatching { mediaStorage.getAvatarFile(it) }.getOrNull()
                                                ?.takeIf { f -> f.exists() }
                                        }
                                        MinimalGroupRowCard(
                                            summary = item,
                                            coverPhotoFile = coverFile,
                                            isArchivedView = true,
                                            onClick = { onOpenGroup(item.group.id) },
                                            onTogglePin = { onTogglePin(item.group.id, item.group.isPinned) },
                                            onToggleArchive = { onToggleArchive(item.group.id, item.group.isArchived) },
                                            onPickCover = {
                                                coverTargetGroupId = item.group.id
                                                coverPickerLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            },
                                            onClearCover = { onUpdateCoverPhoto(item.group.id, null) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (summaries.isEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(12.dp))
                        PolaroidPaperCard(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PhotoAlbum,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(18.dp))
                                Text(
                                    text = ui.noGroupsYet,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(22.dp))
                                Button(
                                    onClick = { showCreateDialog = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("empty_create_group_button")
                                ) {
                                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(com.example.ui.i18n.LocalAppStrings.current.newGroup)
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedButton(
                                    onClick = { showJoinDialog = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("empty_join_group_button")
                                ) {
                                    Icon(Icons.Rounded.GroupAdd, null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(com.example.ui.i18n.LocalAppStrings.current.joinGroup)
                                }
                            }
                        }
                    }
                } else {
                    if (useTwoColumns) {
                        val rows = activeSummaries.chunked(2)
                        items(rows.size, key = { idx -> "row_${rows[idx].first().group.id}" }) { rowIdx ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rows[rowIdx].forEach { item ->
                                    val coverFile = remember(item.group.coverPhotoFileName) {
                                        item.group.coverPhotoFileName?.let {
                                            runCatching { mediaStorage.getAvatarFile(it) }.getOrNull()
                                                ?.takeIf { f -> f.exists() }
                                        }
                                    }
                                    Box(modifier = Modifier.weight(1f)) {
                                        MinimalGroupRowCard(
                                            summary = item,
                                            coverPhotoFile = coverFile,
                                            isArchivedView = false,
                                            onClick = { onOpenGroup(item.group.id) },
                                            onTogglePin = { onTogglePin(item.group.id, item.group.isPinned) },
                                            onToggleArchive = { onToggleArchive(item.group.id, item.group.isArchived) },
                                            onPickCover = {
                                                coverTargetGroupId = item.group.id
                                                coverPickerLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            },
                                            onClearCover = { onUpdateCoverPhoto(item.group.id, null) }
                                        )
                                    }
                                }
                                if (rows[rowIdx].size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    } else {
                        items(activeSummaries, key = { it.group.id }) { item ->
                            val coverFile = remember(item.group.coverPhotoFileName) {
                                item.group.coverPhotoFileName?.let {
                                    runCatching { mediaStorage.getAvatarFile(it) }.getOrNull()
                                        ?.takeIf { f -> f.exists() }
                                }
                            }
                            MinimalGroupRowCard(
                                summary = item,
                                coverPhotoFile = coverFile,
                                isArchivedView = false,
                                onClick = { onOpenGroup(item.group.id) },
                                onTogglePin = { onTogglePin(item.group.id, item.group.isPinned) },
                                onToggleArchive = { onToggleArchive(item.group.id, item.group.isArchived) },
                                onPickCover = {
                                    coverTargetGroupId = item.group.id
                                    coverPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onClearCover = { onUpdateCoverPhoto(item.group.id, null) }
                            )
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(6.dp))
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val stackButtons = maxWidth < 360.dp
                            if (stackButtons) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { showJoinDialog = true },
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 50.dp)
                                            .testTag("hub_bottom_join_button")
                                    ) {
                                        Icon(Icons.Rounded.GroupAdd, null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            appStrings.joinGroup,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Button(
                                        onClick = { showCreateDialog = true },
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 50.dp)
                                            .testTag("hub_bottom_create_button")
                                    ) {
                                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            appStrings.newGroup,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { showJoinDialog = true },
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 50.dp)
                                            .testTag("hub_bottom_join_button")
                                    ) {
                                        Icon(Icons.Rounded.GroupAdd, null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            appStrings.joinGroup,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Button(
                                        onClick = { showCreateDialog = true },
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 50.dp)
                                            .testTag("hub_bottom_create_button")
                                    ) {
                                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            appStrings.newGroup,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateOrEditGroupDialog(
            titleText = com.example.ui.i18n.LocalAppStrings.current.newGroup,
            confirmText = com.example.ui.i18n.LocalSettingsStrings.current.createConfirm,
            onDismiss = { showCreateDialog = false },
            onConfirm = { name, desc, emoji, days, hour, minute, requireAll, coverUri, _ ->
                onCreateGroup(name, desc, emoji, days, hour, minute, requireAll, coverUri)
                showCreateDialog = false
            }
        )
    }

    if (showJoinDialog) {
        JoinGroupDialog(
            initialCode = prefillJoinCode,
            discoveredPeers = discoveredPeers,
            onDismiss = {
                showJoinDialog = false
                prefillJoinCode = ""
            },
            onJoin = { code, host ->
                onJoinGroup(code, host)
                showJoinDialog = false
                prefillJoinCode = ""
            }
        )
    }

    if (showHelpDialog) {
        HelpGuideDialog(onDismiss = { showHelpDialog = false })
    }

    pendingCoverCrop?.let { (gid, uri) ->
        ImageCropDialog(
            sourceUri = uri,
            mode = CropMode.GROUP_COVER_16_9,
            onDismiss = { pendingCoverCrop = null },
            onCropped = { croppedUri ->
                onUpdateCoverPhoto(gid, croppedUri)
                pendingCoverCrop = null
            }
        )
    }
}

@Composable
private fun MinimalGroupRowCard(
    summary: GroupHubCardSummary,
    coverPhotoFile: File?,
    isArchivedView: Boolean,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleArchive: () -> Unit,
    onPickCover: () -> Unit,
    onClearCover: () -> Unit
) {
    val g = summary.group
    val hasAttentionDot = !isArchivedView && (
        summary.pendingApprovalCount > 0 ||
            (summary.isDueToday && !summary.userPostedToday && g.pendingJoinState == "JOINED")
        )
    var menuExpanded by remember { mutableStateOf(false) }
    val ui = LocalUiStrings.current

    PolaroidPaperCard(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (isArchivedView) Modifier.alpha(0.86f) else Modifier)
            .testTag("group_card_${g.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Dedicated custom group picture displayed ABOVE the group name (never the latest feed photo)
            if (coverPhotoFile != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 10.dp, top = 10.dp)
                        .height(148.dp)
                        .clip(RoundedCornerShape(12.dp))
                ) {
                    AsyncImage(
                        model = coverPhotoFile,
                        contentDescription = ui.groupPhotoOf(g.name),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = g.coverEmoji,
                        fontSize = 22.sp
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = g.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when {
                            g.pendingJoinState == "WAITING_APPROVAL" -> ui.waitingApproval
                            summary.memberCount == 1 -> ui.memberAndMomentsOne(summary.postCount)
                            else -> ui.memberAndMomentsMany(summary.memberCount, summary.postCount)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (g.isPinned && !isArchivedView) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = ui.pinned,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                if (hasAttentionDot) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }
                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.testTag("group_menu_${g.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = ui.groupOptions,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        if (!isArchivedView) {
                            DropdownMenuItem(
                                text = {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = if (g.isPinned) com.example.ui.i18n.LocalAppStrings.current.unpin
                                            else com.example.ui.i18n.LocalAppStrings.current.pin,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = com.example.ui.i18n.LocalAppStrings.current.onlyVisibleToYou,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.PushPin,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onTogglePin()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = com.example.ui.i18n.LocalAppStrings.current.chooseGroupImage,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = com.example.ui.i18n.LocalAppStrings.current.visibleToAllCrop,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Image,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onPickCover()
                            }
                        )
                        if (coverPhotoFile != null) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = com.example.ui.i18n.LocalAppStrings.current.removeGroupImage,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onClearCover()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = if (isArchivedView) com.example.ui.i18n.LocalAppStrings.current.restore
                                        else com.example.ui.i18n.LocalAppStrings.current.archive,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = com.example.ui.i18n.LocalAppStrings.current.onlyVisibleToYou,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            },
                            leadingIcon = {
                                Icon(
                                    if (isArchivedView) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onToggleArchive()
                            }
                        )
                    }
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 8.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateOrEditGroupDialog(
    titleText: String,
    confirmText: String,
    initialName: String = "",
    initialDesc: String = "",
    initialEmoji: String = groupCoverEmojis.first(),
    initialCoverFile: File? = null,
    initialDays: Set<Int> = setOf(7),
    initialHour: Int = 19,
    initialMinute: Int = 0,
    initialRequireAllApprovals: Boolean = true,
    onDismiss: () -> Unit,
    onConfirm: (
        name: String,
        description: String,
        coverEmoji: String,
        scheduleDays: Set<Int>,
        hour: Int,
        minute: Int,
        requireAllApprovals: Boolean,
        coverPhotoUri: Uri?,
        clearCoverPhoto: Boolean
    ) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var description by remember { mutableStateOf(initialDesc) }
    var coverEmoji by remember { mutableStateOf(initialEmoji) }
    var pickedCoverUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCropUri by remember { mutableStateOf<Uri?>(null) }
    var clearExistingCover by remember { mutableStateOf(false) }
    var selectedDays by remember { mutableStateOf(initialDays.ifEmpty { setOf(7) }) }
    var hour by remember { mutableIntStateOf(initialHour) }
    var minute by remember { mutableIntStateOf(initialMinute) }
    var requireAll by remember { mutableStateOf(initialRequireAllApprovals) }
    val ui = LocalUiStrings.current
    val appStrings = LocalAppStrings.current
    val lang = LocalAppLanguage.current

    val coverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pendingCropUri = uri
        }
    }

    val activeCoverModel: Any? = when {
        pickedCoverUri != null -> pickedCoverUri
        !clearExistingCover && initialCoverFile?.exists() == true -> initialCoverFile
        else -> null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = titleText, style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = ui.visibleToAllMembers,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Optional group cover picture picker above name
                Text(
                    text = ui.groupImageOptionalHint,
                    style = MaterialTheme.typography.labelLarge
                )
                if (activeCoverModel != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                coverPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                    ) {
                        AsyncImage(
                            model = activeCoverModel,
                            contentDescription = ui.groupImageLabel,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        IconButton(
                            onClick = {
                                pickedCoverUri = null
                                clearExistingCover = true
                            },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .background(
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                    CircleShape
                                )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = ui.removeImage,
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = {
                            coverPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("group_pick_cover_button")
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            ui.chooseImage,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(appStrings.nameLabel) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("group_name_input")
                )

                Text(
                    text = ui.symbolLabel,
                    style = MaterialTheme.typography.labelLarge
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = coverEmoji.ifBlank { "📷" }, fontSize = 24.sp)
                    }
                    OutlinedTextField(
                        value = coverEmoji,
                        onValueChange = { raw ->
                            val picked = extractLastGrapheme(raw)
                            coverEmoji = picked.ifBlank { "" }
                        },
                        label = { Text(ui.emojiLabel) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("group_emoji_custom_input")
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    groupCoverEmojis.forEach { emoji ->
                        val active = emoji == coverEmoji
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (active) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainer
                                )
                                .border(
                                    if (active) 2.dp else 1.dp,
                                    if (active) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { coverEmoji = emoji },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = emoji, fontSize = 18.sp)
                        }
                    }
                }

                Text(
                    text = ui.daysLabel,
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DateScheduleUtils.weekDaysFor(lang).forEach { day ->
                        val isSelected = day.isoDay in selectedDays
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceContainer
                                )
                                .clickable {
                                    selectedDays = if (isSelected && selectedDays.size > 1) {
                                        selectedDays - day.isoDay
                                    } else {
                                        selectedDays + day.isoDay
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = day.shortLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = ui.timeLabel,
                        style = MaterialTheme.typography.labelLarge
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        itemVerticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { hour = (hour + 23) % 24 },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("−") }
                        Text(
                            text = String.format(java.util.Locale.US, "%02d:%02d", hour, minute),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                        OutlinedButton(
                            onClick = { hour = (hour + 1) % 24 },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("+") }
                        TextButton(
                            onClick = { minute = (minute + 15) % 60 },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text(":15") }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = ui.everyoneApprovesNew,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = requireAll,
                        onCheckedChange = { requireAll = it }
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(appStrings.cancel) }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        name,
                        description,
                        coverEmoji.ifBlank { "📷" },
                        selectedDays,
                        hour,
                        minute,
                        requireAll,
                        pickedCoverUri,
                        clearExistingCover
                    )
                },
                enabled = name.trim().isNotEmpty(),
                modifier = Modifier.testTag("confirm_group_dialog_button")
            ) {
                Text(confirmText)
            }
        }
    )

    pendingCropUri?.let { uri ->
        ImageCropDialog(
            sourceUri = uri,
            mode = CropMode.GROUP_COVER_16_9,
            onDismiss = { pendingCropUri = null },
            onCropped = { croppedUri ->
                pickedCoverUri = croppedUri
                clearExistingCover = false
                pendingCropUri = null
            }
        )
    }
}

@Composable
private fun JoinGroupDialog(
    initialCode: String = "",
    discoveredPeers: List<DiscoveredPeer> = emptyList(),
    onDismiss: () -> Unit,
    onJoin: (code: String, manualHostPort: String) -> Unit
) {
    var code by remember(initialCode) { mutableStateOf(initialCode) }
    var hostPort by remember { mutableStateOf("") }
    val parsedPreview = remember(code) { CryptoUtils.parseFriendshipCode(code) }
    val ui = LocalUiStrings.current
    val appStrings = LocalAppStrings.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(ui.joinTitle, style = MaterialTheme.typography.headlineSmall)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (parsedPreview != null) {
                    Text(
                        text = ui.joiningGroup(parsedPreview.groupName),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text(ui.linkOrCodeLabel) },
                    placeholder = { Text("onceaweek://join?... / OAW1-...") },
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("join_code_input")
                )
                if (discoveredPeers.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = ui.foundOnWifiTap,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            discoveredPeers.forEach { peer ->
                                val selected = hostPort == peer.hostPort
                                androidx.compose.material3.FilterChip(
                                    selected = selected,
                                    onClick = { hostPort = peer.hostPort },
                                    label = {
                                        Text(
                                            "${peer.displayName} (${peer.hostPort})",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = hostPort,
                    onValueChange = { hostPort = it },
                    label = { Text(ui.ipOptionalLabel) },
                    placeholder = { Text("192.168.1.42:8421") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("join_host_input")
                )
                Text(
                    text = ui.qrScanHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(appStrings.cancel) }
        },
        confirmButton = {
            Button(
                onClick = { onJoin(code, hostPort) },
                enabled = parsedPreview != null,
                modifier = Modifier.testTag("confirm_join_button")
            ) {
                Text(ui.joinTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    )
}
