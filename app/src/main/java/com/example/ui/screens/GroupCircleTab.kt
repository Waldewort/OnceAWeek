package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.AddLink
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExitToApp
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.WifiFind
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.DateScheduleUtils
import com.example.data.GlobalMemberStats
import com.example.data.local.GroupEntity
import com.example.data.local.GroupMemberEntity
import com.example.data.local.MemberRole
import com.example.data.media.MediaStorageManager
import com.example.network.DiscoveredPeer
import com.example.network.SyncSchedule
import com.example.security.CryptoUtils
import com.example.ui.components.EmojiAvatar
import com.example.ui.components.MemberProfileSheet
import com.example.ui.components.MemoryPointsBadge
import com.example.ui.components.PolaroidPaperCard
import com.example.ui.components.QrInviteDialog
import com.example.ui.components.StatusPill
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalBadgeUiStrings
import com.example.ui.i18n.LocalNotificationStrings
import com.example.ui.i18n.LocalSettingsStrings
import com.example.ui.i18n.LocalUiStrings
import com.example.ui.viewmodel.GroupWorkspaceState

@Composable
fun GroupCircleTab(
    workspace: GroupWorkspaceState,
    globalStatsByDevice: Map<String, GlobalMemberStats> = emptyMap(),
    discoveredPeers: List<DiscoveredPeer> = emptyList(),
    myDeviceId: String?,
    isSyncing: Boolean,
    mediaStorage: MediaStorageManager,
    friendshipCode: String,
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
    onTogglePin: () -> Unit,
    onToggleArchive: () -> Unit,
    onOpenHelp: () -> Unit,
    onSendTestReminder: (GroupEntity) -> Unit,
    onSendTestMomentAlert: (GroupEntity) -> Unit = {},
    onLeaveGroup: () -> Unit,
    onCopyFeedback: (String) -> Unit
) {
    val group = workspace.group ?: return
    val context = LocalContext.current
    val s = LocalSettingsStrings.current
    val appStrings = LocalAppStrings.current
    val badgeUi = LocalBadgeUiStrings.current
    val notifStrings = LocalNotificationStrings.current
    val ui = LocalUiStrings.current
    val lang = LocalAppLanguage.current
    var showEditScheduleDialog by remember { mutableStateOf(false) }
    var showAddEndpointDialog by remember { mutableStateOf(false) }
    var showLeaveDialog by remember { mutableStateOf(false) }
    var showQrDialog by remember { mutableStateOf(false) }
    var selectedMemberProfile by remember { mutableStateOf<GroupMemberEntity?>(null) }
    var pendingNotifTestKind by remember { mutableStateOf(0) } // 0 = reminder, 1 = moment

    val coverFile = remember(group.coverPhotoFileName) {
        group.coverPhotoFileName?.let {
            runCatching { mediaStorage.getAvatarFile(it) }.getOrNull()?.takeIf { f -> f.exists() }
        }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            if (pendingNotifTestKind == 1) onSendTestMomentAlert(group)
            else onSendTestReminder(group)
        } else {
            onCopyFeedback(notifStrings.notificationsDenied)
        }
    }

    val pendingMembers = workspace.members.filter { it.role == MemberRole.PENDING_APPROVAL }
    val activeMembers = workspace.members.filter { it.role == MemberRole.ACTIVE }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 820.dp),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 0. Group Overview (Cover, Pin, Archive, Help)
        item {
            PolaroidPaperCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (coverFile != null) {
                        AsyncImage(
                            model = coverFile,
                            contentDescription = ui.groupPhotoOf(group.name),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(136.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }
                    Text(
                        text = "${group.coverEmoji} ${group.name}",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        OutlinedButton(
                            onClick = { showEditScheduleDialog = true },
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(s.editGroup, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                        Text(
                            text = s.visibleToAllHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        OutlinedButton(
                            onClick = onTogglePin,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("settings_pin_group_button")
                        ) {
                            Icon(Icons.Rounded.PushPin, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (group.isPinned) s.unpinGroup else s.pinGroup,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = appStrings.onlyVisibleToYou,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        OutlinedButton(
                            onClick = onToggleArchive,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("settings_archive_group_button")
                        ) {
                            Icon(
                                if (group.isArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                                null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (group.isArchived) s.restoreGroup else s.archiveGroup,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = appStrings.onlyVisibleToYou,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                    TextButton(
                        onClick = onOpenHelp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_connection_help_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.HelpOutline, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(s.connectionHelp)
                    }
                }
            }
        }

        // 1. Sync & Direct Connections
        item {
            PolaroidPaperCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = s.connectionsTitle,
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { showAddEndpointDialog = true },
                            modifier = Modifier.testTag("add_endpoint_button")
                        ) {
                            Icon(Icons.Rounded.AddLink, contentDescription = s.addEndpointDesc)
                        }
                    }

                    if (group.lastSyncedAt > 0L) {
                        Text(
                            text = s.lastUpdatedLabel(DateScheduleUtils.formatRelativeDay(group.lastSyncedAt, language = lang)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Text(
                        text = s.connectionsAutoHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    val knownHosts = remember(workspace.endpoints) { workspace.endpoints.map { it.hostPort }.toSet() }
                    val newDiscovered = remember(discoveredPeers, knownHosts) {
                        discoveredPeers.filter { it.hostPort !in knownHosts }
                    }

                    if (newDiscovered.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WifiFind,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = s.discoveredInWifi(newDiscovered.size),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                newDiscovered.forEach { peer ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(peer.displayName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                            Text(peer.hostPort, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        OutlinedButton(
                                            onClick = { onAddDiscoveredEndpoint(peer.displayName, peer.hostPort) },
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text(s.connectButton)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    workspace.endpoints.forEach { ep ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            androidx.compose.foundation.layout.Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(androidx.compose.foundation.shape.CircleShape)
                                    .background(
                                        if (ep.isReachable) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant
                                    )
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ep.label + when (ep.source) {
                                        "NSD" -> ui.wifiTag
                                        "JOIN" -> ui.joinTag
                                        else -> ""
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val statusLine = buildString {
                                    append(ep.hostPort)
                                    append(" · ")
                                    append(if (ep.isReachable) s.onlineStatus else s.waitingStatus)
                                    if (ep.lastReachableAt > 0L) {
                                        append(" (${SyncSchedule.formatRelativeAge(ep.lastReachableAt)})")
                                    }
                                }
                                Text(
                                    text = statusLine,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (ep.isReachable) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onRemoveEndpoint(ep.id) }) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = s.removeDesc
                                )
                            }
                        }
                    }

                    Button(
                        onClick = onSyncNow,
                        enabled = !isSyncing,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("circle_sync_now_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Sync,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isSyncing) s.syncingNow else s.syncNow)
                    }
                }
            }
        }

        // 2. Invite Hyperlink & Friendship Code Card
        if (group.pendingJoinState == "JOINED") {
            item {
                val inviteLabel = remember(group.name) { CryptoUtils.buildInviteLabel(group.name) }
                val inviteLink = remember(friendshipCode) { CryptoUtils.buildInviteLink(friendshipCode) }
                val inviteShareText = remember(group.name, friendshipCode) {
                    CryptoUtils.buildInviteShareText(group.name, friendshipCode)
                }
                val inviteShareHtml = remember(group.name, friendshipCode) {
                    CryptoUtils.buildInviteShareHtml(group.name, friendshipCode)
                }

                val copyInviteHyperlink = {
                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cb.setPrimaryClip(
                        ClipData.newHtmlText("OnceAWeek Einladung", inviteShareText, inviteShareHtml)
                    )
                    onCopyFeedback(s.inviteLinkCopied)
                }

                val shareInviteHyperlink = {
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "OnceAWeek · ${group.name}")
                        putExtra(Intent.EXTRA_TEXT, inviteShareText)
                        putExtra(Intent.EXTRA_HTML_TEXT, inviteShareHtml)
                    }
                    context.startActivity(Intent.createChooser(sendIntent, s.shareLink))
                }

                PolaroidPaperCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Link,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = s.inviteTitle,
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onRotateCode) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = s.regenerateCodeDesc
                                )
                            }
                        }

                        // Clickable hyperlink box
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { shareInviteHyperlink() }
                                .testTag("invite_hyperlink_box")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = buildAnnotatedString {
                                        withStyle(
                                            SpanStyle(
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.SemiBold,
                                                textDecoration = TextDecoration.Underline
                                            )
                                        ) {
                                            append(inviteLabel)
                                        }
                                    },
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = inviteLink,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2
                                )
                            }
                        }

                        // Full-width stacked buttons so "Link teilen" and "Link kopieren" are ALWAYS completely readable
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = shareInviteHyperlink,
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .testTag("share_invite_link_button")
                            ) {
                                Icon(Icons.Rounded.Share, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(s.shareLink, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = copyInviteHyperlink,
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .testTag("copy_invite_link_button")
                            ) {
                                Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(s.copyLink, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = { showQrDialog = true },
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .testTag("show_qr_invite_button")
                            ) {
                                Icon(Icons.Rounded.QrCode2, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(s.showQrCode, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            }
                        }

                        if (showQrDialog) {
                            QrInviteDialog(
                                groupName = group.name,
                                inviteUrl = inviteLink,
                                onCopy = {
                                    copyInviteHyperlink()
                                    showQrDialog = false
                                },
                                onShare = {
                                    shareInviteHyperlink()
                                    showQrDialog = false
                                },
                                onDismiss = { showQrDialog = false }
                            )
                        }

                        // Compact raw code section for direct manual copy
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = s.joinCodeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = friendshipCode,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cb.setPrimaryClip(ClipData.newPlainText("OnceAWeek Code", friendshipCode))
                                        onCopyFeedback(s.codeCopied)
                                    },
                                    modifier = Modifier.testTag("copy_friendship_code_button")
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = s.copyCodeDesc, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Pending Join Approvals
        if (pendingMembers.isNotEmpty()) {
            item {
                PolaroidPaperCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = s.pendingRequests,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        pendingMembers.forEach { member ->
                            val votesForMember = workspace.votes.filter {
                                it.targetDeviceId == member.deviceId && it.approved
                            }
                            val iAlreadyVoted = votesForMember.any { it.voterDeviceId == myDeviceId }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        EmojiAvatar(emoji = member.avatarEmoji, size = 38.dp)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(member.displayName, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                text = "${ui.codePrefix(member.verificationCode ?: "------")} · ${votesForMember.size}/${activeMembers.size}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                    }
                                    if (!member.isLocalSelf && group.pendingJoinState == "JOINED") {
                                        if (iAlreadyVoted) {
                                            Text(
                                                text = s.votedApproved,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        } else {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                OutlinedButton(
                                                    onClick = { onVoteApproval(member.deviceId, false) },
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 48.dp)
                                                ) {
                                                    Icon(Icons.Rounded.Close, null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(s.decline, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                                }
                                                Button(
                                                    onClick = { onVoteApproval(member.deviceId, true) },
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 48.dp)
                                                ) {
                                                    Icon(Icons.Rounded.Check, null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(s.approve, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Schedule & Reminder Settings
        item {
            PolaroidPaperCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = s.remindersTitle,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = DateScheduleUtils.formatScheduleSummary(
                            group.scheduleDaysCsv,
                            group.scheduleHour,
                            group.scheduleMinute,
                            language = lang
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    OutlinedButton(
                        onClick = { showEditScheduleDialog = true },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("edit_schedule_button")
                    ) {
                        Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(s.customize, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val stackNotifBtns = maxWidth < 460.dp
                        if (stackNotifBtns) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        pendingNotifTestKind = 0
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            onSendTestReminder(group)
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("test_reminder_button")
                                ) {
                                    Icon(Icons.Rounded.NotificationsActive, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(s.testReminder, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                }
                                OutlinedButton(
                                    onClick = {
                                        pendingNotifTestKind = 1
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            onSendTestMomentAlert(group)
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("test_moment_alert_button")
                                ) {
                                    Icon(Icons.Rounded.NotificationsActive, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(s.testMomentAlert, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        pendingNotifTestKind = 0
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            onSendTestReminder(group)
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("test_reminder_button")
                                ) {
                                    Icon(Icons.Rounded.NotificationsActive, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(s.testReminder, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                }
                                OutlinedButton(
                                    onClick = {
                                        pendingNotifTestKind = 1
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            onSendTestMomentAlert(group)
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("test_moment_alert_button")
                                ) {
                                    Icon(Icons.Rounded.NotificationsActive, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(s.testMomentAlert, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Active Members List
        item {
            PolaroidPaperCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = s.membersTitle(activeMembers.size),
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = badgeUi.badgeInfoHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    activeMembers.forEach { member ->
                        val memberStats = remember(workspace.posts, member.deviceId, group.scheduleDaysCsv) {
                            val days = workspace.posts.asSequence()
                                .filter { it.authorDeviceId == member.deviceId }
                                .map { it.cycleDateEpochDay }
                                .toSet()
                            DateScheduleUtils.calculateMemberRhythm(group.scheduleDaysCsv, days)
                        }
                        val bestStreak = maxOf(
                            globalStatsByDevice[member.deviceId]?.currentBestStreak ?: 0,
                            memberStats.currentStreak
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedMemberProfile = member }
                                .padding(horizontal = 4.dp, vertical = 6.dp)
                                .testTag("member_row_${member.deviceId}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            EmojiAvatar(emoji = member.avatarEmoji, size = 40.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = if (member.isLocalSelf) "${member.displayName} ${badgeUi.youSuffix}"
                                        else member.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    MemoryPointsBadge(points = bestStreak, compact = true)
                                }
                                if (member.bio.isNotBlank()) {
                                    Text(
                                        text = member.bio,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            StatusPill(
                                label = s.confirmedPill,
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }
        }

        // 6. Leave Group
        item {
            TextButton(
                onClick = { showLeaveDialog = true },
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.ExitToApp, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(s.leaveGroup)
            }
        }
    }

    if (showEditScheduleDialog) {
        CreateOrEditGroupDialog(
            titleText = s.editGroup,
            confirmText = appStrings.save,
            initialName = group.name,
            initialDesc = group.description,
            initialEmoji = group.coverEmoji,
            initialCoverFile = coverFile,
            initialDays = DateScheduleUtils.parseScheduleDays(group.scheduleDaysCsv),
            initialHour = group.scheduleHour,
            initialMinute = group.scheduleMinute,
            initialRequireAllApprovals = group.requireAllApprovals,
            onDismiss = { showEditScheduleDialog = false },
            onConfirm = { name, desc, emoji, days, hour, minute, requireAll, coverUri, clearCover ->
                onUpdateSettings(name, desc, emoji, days, hour, minute, requireAll, coverUri, clearCover)
                showEditScheduleDialog = false
            }
        )
    }

    if (showAddEndpointDialog) {
        var label by remember { mutableStateOf("") }
        var hostPort by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddEndpointDialog = false },
            title = { Text(s.addEndpointTitle, style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = s.addEndpointHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it },
                        label = { Text(s.nicknameLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = hostPort,
                        onValueChange = { hostPort = it },
                        label = { Text(s.hostPortLabel) },
                        placeholder = { Text("192.168.1.42:8421") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddEndpointDialog = false }) { Text(appStrings.cancel) }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddManualEndpoint(label, hostPort)
                        showAddEndpointDialog = false
                    },
                    enabled = hostPort.isNotBlank()
                ) { Text(appStrings.save) }
            }
        )
    }

    selectedMemberProfile?.let { member ->
        val memberPosts = workspace.posts.filter { it.authorDeviceId == member.deviceId }
        val stats = DateScheduleUtils.calculateMemberRhythm(
            scheduleDaysCsv = group.scheduleDaysCsv,
            postedEpochDays = memberPosts.map { it.cycleDateEpochDay }.toSet()
        )
        val gStats = globalStatsByDevice[member.deviceId] ?: GlobalMemberStats(
            currentBestStreak = stats.currentStreak,
            longestBestStreak = stats.longestStreak,
            memoryPoints = memberPosts.size,
            totalMoments = memberPosts.size,
            groupCount = 1,
            joinedAtMillis = member.joinedAt
        )
        MemberProfileSheet(
            displayName = member.displayName,
            avatarEmoji = member.avatarEmoji,
            avatarFile = null,
            bio = member.bio,
            isSelf = member.isLocalSelf || member.deviceId == myDeviceId,
            joinedAtMillis = member.joinedAt,
            totalMomentsInGroup = memberPosts.size,
            rhythmStats = stats,
            globalStats = gStats,
            onDismiss = { selectedMemberProfile = null }
        )
    }

    if (showLeaveDialog) {
        AlertDialog(
            onDismissRequest = { showLeaveDialog = false },
            title = { Text(s.leaveGroupConfirmTitle) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(s.leaveGroupConfirmBody)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLeaveDialog = false }) { Text(appStrings.cancel) }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLeaveDialog = false
                        onLeaveGroup()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text(s.leaveConfirm) }
            }
        )
    }
}
