package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DateScheduleUtils
import com.example.data.local.AlbumEntity
import com.example.data.local.MomentPostEntity
import com.example.data.media.MediaStorageManager
import com.example.data.GlobalMemberStats
import com.example.ui.components.GroupActivityChartCard
import com.example.ui.components.GroupStatsComparisonCard
import com.example.ui.components.MomentMediaThumbnail
import com.example.ui.components.PolaroidPaperCard
import com.example.ui.components.StatusPill
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalUiStrings
import com.example.ui.viewmodel.GroupWorkspaceState
import java.util.Calendar

@Composable
fun GroupYearAndAlbumsTab(
    workspace: GroupWorkspaceState,
    globalStatsByDevice: Map<String, GlobalMemberStats> = emptyMap(),
    myDeviceId: String? = null,
    mediaStorage: MediaStorageManager,
    onExportCollage: (title: String, subtitle: String, posts: List<MomentPostEntity>) -> Unit = { _, _, _ -> },
    onSaveAlbum: (existingId: String?, title: String, desc: String, startDay: Long?, endDay: Long?) -> Unit,
    onDeleteAlbum: (albumId: String) -> Unit
) {
    val ui = LocalUiStrings.current
    val lang = LocalAppLanguage.current
    var mode by remember { mutableIntStateOf(0) } // 0 = Jahresansicht, 1 = Alben
    var selectedYear by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.YEAR)) }
    var openedAlbum by remember { mutableStateOf<AlbumEntity?>(null) }
    var showAlbumDialog by remember { mutableStateOf(false) }
    var fullscreenPost by remember { mutableStateOf<MomentPostEntity?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    val availableYears = remember(workspace.posts) {
        val years = workspace.posts.map { DateScheduleUtils.yearOfEpochDay(it.cycleDateEpochDay) }.toSet()
        (years + Calendar.getInstance().get(Calendar.YEAR)).sortedDescending()
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWide = maxWidth >= 760.dp
        val maxContentWidth = if (isWide) 1040.dp else 600.dp
        val gridCols = if (isWide) 4 else 3

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = maxContentWidth),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = mode == 0,
                        onClick = {
                            mode = 0
                            openedAlbum = null
                        },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        modifier = Modifier.testTag("mode_year_gallery")
                    ) {
                        Text(ui.yearTab, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    SegmentedButton(
                        selected = mode == 1,
                        onClick = { mode = 1 },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        modifier = Modifier.testTag("mode_albums")
                    ) {
                        Text(ui.albumsTab, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(ui.yearSearchPlaceholder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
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
                        .testTag("albums_search_input")
                )
            }

            if (mode == 0) {
                if (isWide) {
                    item(key = "group_stats_wide_row") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                GroupActivityChartCard(posts = workspace.posts)
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                GroupStatsComparisonCard(
                                    members = workspace.members,
                                    posts = workspace.posts,
                                    scheduleDaysCsv = workspace.group?.scheduleDaysCsv ?: "7",
                                    globalStatsByDevice = globalStatsByDevice,
                                    myDeviceId = myDeviceId
                                )
                            }
                        }
                    }
                } else {
                    item(key = "group_activity_chart") {
                        GroupActivityChartCard(posts = workspace.posts)
                    }
                    item(key = "group_stats_comparison") {
                        GroupStatsComparisonCard(
                            members = workspace.members,
                            posts = workspace.posts,
                            scheduleDaysCsv = workspace.group?.scheduleDaysCsv ?: "7",
                            globalStatsByDevice = globalStatsByDevice,
                            myDeviceId = myDeviceId
                        )
                    }
                }
            item(key = "collage_export_cta") {
                val gName = workspace.group?.name ?: "OnceAWeek"
                val yearOnlyPosts = workspace.posts.filter {
                    DateScheduleUtils.yearOfEpochDay(it.cycleDateEpochDay) == selectedYear
                }
                OutlinedButton(
                    onClick = {
                        val source = if (yearOnlyPosts.isNotEmpty()) yearOnlyPosts else workspace.posts
                        onExportCollage(
                            "$gName · $selectedYear",
                            ui.collageSubtitle(source.size),
                            source
                        )
                    },
                    enabled = workspace.posts.isNotEmpty(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("export_collage_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        ui.shareCollageButton(selectedYear),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    availableYears.forEach { year ->
                        val active = year == selectedYear
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceContainer
                                )
                                .clickable { selectedYear = year }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = year.toString(),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            val q = searchQuery.trim().lowercase()
            val yearPosts = workspace.posts.filter { post ->
                val yearOk = q.isNotEmpty() || DateScheduleUtils.yearOfEpochDay(post.cycleDateEpochDay) == selectedYear
                val queryOk = q.isEmpty() ||
                    post.caption.lowercase().contains(q) ||
                    post.locationName.orEmpty().lowercase().contains(q) ||
                    post.authorName.lowercase().contains(q)
                yearOk && queryOk
            }
            if (yearPosts.isEmpty()) {
                item {
                    PolaroidPaperCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("🗓️", fontSize = 36.sp)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = ui.emptyYear(selectedYear),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
            } else {
                val byMonth = yearPosts.groupBy {
                    DateScheduleUtils.monthZeroBasedOfEpochDay(it.cycleDateEpochDay)
                }.toSortedMap(compareByDescending { it })

                byMonth.forEach { (monthIndex, monthPosts) ->
                    item(key = "month_$monthIndex") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = DateScheduleUtils.formatMonthName(monthIndex, language = lang),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                StatusPill(
                                    label = ui.momentsCount(monthPosts.size),
                                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            PolaroidPaperCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    monthPosts.chunked(gridCols).forEach { rowPosts ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            rowPosts.forEach { post ->
                                                MomentMediaThumbnail(
                                                    post = post,
                                                    mediaStorage = mediaStorage,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .aspectRatio(1f)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .clickable { fullscreenPost = post }
                                                )
                                            }
                                            repeat(gridCols - rowPosts.size) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val activeAlbum = openedAlbum
            if (activeAlbum != null) {
                val albumPosts = workspace.posts.filter { it.albumId == activeAlbum.id }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(onClick = { openedAlbum = null }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = ui.backToAlbums)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeAlbum.title,
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (activeAlbum.startDateEpochDay != null) {
                                val rangeText = if (activeAlbum.endDateEpochDay != null) {
                                    "${DateScheduleUtils.formatEpochDayShort(activeAlbum.startDateEpochDay, language = lang)} – ${DateScheduleUtils.formatEpochDay(activeAlbum.endDateEpochDay, language = lang)}"
                                } else DateScheduleUtils.formatEpochDay(activeAlbum.startDateEpochDay, language = lang)
                                Text(
                                    text = rangeText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        IconButton(onClick = {
                            onDeleteAlbum(activeAlbum.id)
                            openedAlbum = null
                        }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = ui.deleteAlbumDesc,
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                if (albumPosts.isEmpty()) {
                    item {
                        PolaroidPaperCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = ui.noMomentsInAlbum,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    }
                } else {
                    item {
                        PolaroidPaperCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                albumPosts.chunked(gridCols).forEach { row ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        row.forEach { post ->
                                            MomentMediaThumbnail(
                                                post = post,
                                                mediaStorage = mediaStorage,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(1f)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable { fullscreenPost = post }
                                            )
                                        }
                                        repeat(gridCols - row.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    OutlinedButton(
                        onClick = { showAlbumDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("create_album_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(ui.newAlbum, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                val q = searchQuery.trim().lowercase()
                val visibleAlbums = if (q.isEmpty()) {
                    workspace.albums
                } else {
                    workspace.albums.filter { album ->
                        album.title.lowercase().contains(q) ||
                            album.description.lowercase().contains(q) ||
                            workspace.posts.any { p ->
                                p.albumId == album.id && (
                                    p.caption.lowercase().contains(q) ||
                                        p.locationName.orEmpty().lowercase().contains(q)
                                )
                            }
                    }
                }
                if (visibleAlbums.isEmpty()) {
                    item {
                        PolaroidPaperCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CollectionsBookmark,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(34.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = if (q.isNotEmpty()) ui.noMatches else ui.noAlbumsYet,
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                        }
                    }
                } else {
                    items(visibleAlbums, key = { it.id }) { album ->
                        val albumPosts = workspace.posts.filter { it.albumId == album.id }
                        PolaroidPaperCard(
                            onClick = { openedAlbum = album },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (albumPosts.isNotEmpty()) {
                                    MomentMediaThumbnail(
                                        post = albumPosts.first(),
                                        mediaStorage = mediaStorage,
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.tertiaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("🧳", fontSize = 26.sp)
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = album.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (album.description.isNotBlank()) {
                                        Text(
                                            text = album.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    val dateHint = if (album.startDateEpochDay != null) {
                                        DateScheduleUtils.formatEpochDay(album.startDateEpochDay, language = lang) + " · "
                                    } else ""
                                    Text(
                                        text = "$dateHint${ui.momentsCount(albumPosts.size)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.secondary,
                                        maxLines = 1,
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

    if (showAlbumDialog) {
        CreateAlbumDialog(
            onDismiss = { showAlbumDialog = false },
            onCreate = { title, desc, startDay, endDay ->
                onSaveAlbum(null, title, desc, startDay, endDay)
                showAlbumDialog = false
            }
        )
    }

    fullscreenPost?.let { post ->
        FullscreenMediaDialog(
            post = post,
            mediaStorage = mediaStorage,
            onDismiss = { fullscreenPost = null }
        )
    }
}

@Composable
private fun CreateAlbumDialog(
    onDismiss: () -> Unit,
    onCreate: (title: String, description: String, startDay: Long?, endDay: Long?) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var includeToday by remember { mutableStateOf(true) }
    val ui = LocalUiStrings.current
    val appStrings = LocalAppStrings.current
    val lang = LocalAppLanguage.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(ui.createAlbumTitle, style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(ui.albumTitleLabel) },
                    placeholder = { Text(ui.albumTitlePlaceholder) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("album_title_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(ui.albumNoteLabel) },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(onClick = { includeToday = !includeToday }) {
                    Text(
                        if (includeToday) ui.dateFromTodayActive(DateScheduleUtils.formatEpochDay(DateScheduleUtils.todayEpochDay(), language = lang))
                        else ui.setStartDateToday,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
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
                    val start = if (includeToday) DateScheduleUtils.todayEpochDay() else null
                    onCreate(title, description, start, null)
                },
                enabled = title.trim().isNotEmpty(),
                modifier = Modifier.testTag("confirm_album_button")
            ) {
                Text(ui.createAlbumConfirm, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    )
}
