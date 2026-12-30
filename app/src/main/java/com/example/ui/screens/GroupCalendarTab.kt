package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DateScheduleUtils
import com.example.data.local.MomentPostEntity
import com.example.data.media.MediaStorageManager
import com.example.ui.components.EmojiAvatar
import com.example.ui.components.MomentMediaThumbnail
import com.example.ui.components.PolaroidPaperCard
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalUiStrings
import com.example.ui.viewmodel.GroupWorkspaceState
import java.util.Calendar

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GroupCalendarTab(
    workspace: GroupWorkspaceState,
    mediaStorage: MediaStorageManager,
    focusedEpochDay: Long? = null,
    focusedPostId: String? = null,
    onClearFocus: () -> Unit = {}
) {
    val ui = LocalUiStrings.current
    val lang = LocalAppLanguage.current
    val todayCal = remember { Calendar.getInstance() }
    var displayedYear by remember { mutableIntStateOf(todayCal.get(Calendar.YEAR)) }
    var displayedMonth by remember { mutableIntStateOf(todayCal.get(Calendar.MONTH)) }
    var selectedEpochDay by remember { mutableStateOf<Long?>(DateScheduleUtils.todayEpochDay()) }
    var highlightedPostId by remember { mutableStateOf<String?>(null) }
    var fullscreenPost by remember { mutableStateOf<MomentPostEntity?>(null) }

    val columnListState = rememberLazyListState()
    val dayRowListState = rememberLazyListState()

    val scheduleDays = remember(workspace.group?.scheduleDaysCsv) {
        DateScheduleUtils.parseScheduleDays(workspace.group?.scheduleDaysCsv ?: "7")
    }
    val postsByDay = remember(workspace.posts) {
        workspace.posts.groupBy { it.cycleDateEpochDay }
    }

    LaunchedEffect(focusedEpochDay, focusedPostId, workspace.posts) {
        val targetPost = focusedPostId?.let { id -> workspace.posts.firstOrNull { it.id == id } }
        val targetDay = focusedEpochDay ?: targetPost?.cycleDateEpochDay ?: return@LaunchedEffect
        displayedYear = DateScheduleUtils.yearOfEpochDay(targetDay)
        displayedMonth = DateScheduleUtils.monthZeroBasedOfEpochDay(targetDay)
        selectedEpochDay = targetDay
        highlightedPostId = targetPost?.id ?: focusedPostId
        columnListState.animateScrollToItem(1)
        val dayPosts = workspace.posts.filter { it.cycleDateEpochDay == targetDay }
        val postIdx = if (highlightedPostId != null) {
            dayPosts.indexOfFirst { it.id == highlightedPostId }.coerceAtLeast(0)
        } else 0
        if (dayPosts.isNotEmpty()) {
            dayRowListState.animateScrollToItem(postIdx)
        }
        onClearFocus()
    }

    // Build month cells aligned Monday..Sunday
    val monthCells = remember(displayedYear, displayedMonth) {
        val cal = Calendar.getInstance().apply {
            clear()
            set(displayedYear, displayedMonth, 1, 12, 0, 0)
        }
        val firstIso = DateScheduleUtils.isoDayOfWeekFromCalendar(cal.get(Calendar.DAY_OF_WEEK))
        val leadingEmpty = firstIso - 1
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val cells = mutableListOf<Int?>()
        repeat(leadingEmpty) { cells.add(null) }
        for (d in 1..daysInMonth) cells.add(d)
        while (cells.size % 7 != 0) cells.add(null)
        cells
    }

    val calendarCardContent: @Composable () -> Unit = {
        PolaroidPaperCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                    // Month navigation
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(onClick = {
                            if (displayedMonth == 0) {
                                displayedMonth = 11
                                displayedYear -= 1
                            } else {
                                displayedMonth -= 1
                            }
                        }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = ui.prevMonth
                            )
                        }
                        Text(
                            text = DateScheduleUtils.formatMonthYear(displayedYear, displayedMonth, language = lang),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = {
                            if (displayedMonth == 11) {
                                displayedMonth = 0
                                displayedYear += 1
                            } else {
                                displayedMonth += 1
                            }
                        }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = ui.nextMonth
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Weekday headers
                    Row(modifier = Modifier.fillMaxWidth()) {
                        DateScheduleUtils.weekDaysFor(lang).forEach { day ->
                            Text(
                                text = day.shortLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (day.isoDay in scheduleDays) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (day.isoDay in scheduleDays) FontWeight.Bold else FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Clip,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Calendar Grid rows
                    val todayEpoch = DateScheduleUtils.todayEpochDay()
                    monthCells.chunked(7).forEachIndexed { rowIdx, week ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            week.forEachIndexed { colIdx, dayOfMonth ->
                                if (dayOfMonth == null) {
                                    Spacer(modifier = Modifier.weight(1f))
                                } else {
                                    val epochDay = DateScheduleUtils.epochDayFromYmd(
                                        displayedYear,
                                        displayedMonth,
                                        dayOfMonth
                                    )
                                    val dayPosts = postsByDay[epochDay].orEmpty()
                                    val isScheduledDay = (colIdx + 1) in scheduleDays
                                    val isSelected = selectedEpochDay == epochDay
                                    val isToday = epochDay == todayEpoch

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(0.86f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                when {
                                                    isSelected -> MaterialTheme.colorScheme.primaryContainer
                                                    dayPosts.isNotEmpty() -> MaterialTheme.colorScheme.surfaceVariant
                                                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                                                }
                                            )
                                            .border(
                                                width = when {
                                                    isSelected -> 2.dp
                                                    isToday -> 1.5.dp
                                                    else -> 0.5.dp
                                                },
                                                color = when {
                                                    isSelected -> MaterialTheme.colorScheme.primary
                                                    isToday -> MaterialTheme.colorScheme.secondary
                                                    else -> MaterialTheme.colorScheme.outlineVariant
                                                },
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .clickable { selectedEpochDay = epochDay },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (dayPosts.isNotEmpty()) {
                                            MomentMediaThumbnail(
                                                post = dayPosts.first(),
                                                mediaStorage = mediaStorage,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(Color.Black.copy(alpha = 0.28f))
                                            )
                                        }
                                        Text(
                                            text = dayOfMonth.toString(),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (dayPosts.isNotEmpty()) Color.White
                                            else MaterialTheme.colorScheme.onSurface
                                        )
                                        if (dayPosts.size > 1) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(3.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primary)
                                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                                            ) {
                                                Text(
                                                    text = dayPosts.size.toString(),
                                                    fontSize = 9.sp,
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        } else if (isScheduledDay && dayPosts.isEmpty()) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.BottomCenter)
                                                    .padding(bottom = 5.dp)
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primary)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                            Text(
                                text = ui.scheduledPostDay,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.secondary)
                            )
                            Text(
                                text = ui.todayLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
            }
        }
    }

    val selectedDayContent: @Composable () -> Unit = {
        val activeDay = selectedEpochDay ?: DateScheduleUtils.todayEpochDay()
        val selectedPosts = postsByDay[activeDay].orEmpty()
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = ui.momentsOnDate(DateScheduleUtils.formatEpochDay(activeDay, language = lang)),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (selectedPosts.isEmpty()) {
                    PolaroidPaperCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = ui.nothingShared,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                } else {
                    LazyRow(
                        state = dayRowListState,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(selectedPosts, key = { it.id }) { post ->
                            val isHighlighted = post.id == highlightedPostId
                            PolaroidPaperCard(
                                onClick = { fullscreenPost = post },
                                modifier = Modifier
                                    .width(184.dp)
                                    .then(
                                        if (isHighlighted) {
                                            Modifier.border(
                                                width = 2.5.dp,
                                                color = MaterialTheme.colorScheme.primary,
                                                shape = RoundedCornerShape(16.dp)
                                            )
                                        } else Modifier
                                    )
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Box {
                                        MomentMediaThumbnail(
                                            post = post,
                                            mediaStorage = mediaStorage,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(150.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                        )
                                        if (isHighlighted) {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier
                                                    .align(Alignment.TopStart)
                                                    .padding(6.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.LocationOn,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onPrimary,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Text(
                                                        text = ui.fromMap,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        EmojiAvatar(emoji = post.authorEmoji, size = 24.dp)
                                        Text(
                                            text = post.authorName,
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (!post.locationName.isNullOrBlank()) {
                                        Text(
                                            text = post.locationName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (post.caption.isNotBlank()) {
                                        Text(
                                            text = post.caption,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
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

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        if (maxWidth >= 760.dp) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 1080.dp)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier
                        .weight(1.1f)
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 24.dp)
                ) {
                    calendarCardContent()
                }
                Column(
                    modifier = Modifier
                        .weight(0.9f)
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 24.dp)
                ) {
                    selectedDayContent()
                }
            }
        } else {
            LazyColumn(
                state = columnListState,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item { calendarCardContent() }
                item { selectedDayContent() }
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
}
