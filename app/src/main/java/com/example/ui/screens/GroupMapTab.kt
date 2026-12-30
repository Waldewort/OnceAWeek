package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.DateScheduleUtils
import com.example.data.local.MomentPostEntity
import com.example.data.media.MediaStorageManager
import com.example.ui.components.EmojiAvatar
import com.example.ui.components.MomentMediaThumbnail
import com.example.ui.components.PolaroidPaperCard
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalUiStrings
import com.example.ui.viewmodel.GroupWorkspaceState
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import java.io.File
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.tan

private data class PhotoCluster(
    val centerLat: Double,
    val centerLon: Double,
    val posts: List<MomentPostEntity>
)

private data class UniqueMapPlace(
    val key: String,
    val label: String,
    val posts: List<MomentPostEntity>
)

private enum class MapMediaFilter {
    ALL,
    IMAGES,
    VIDEOS
}

private fun buildVoyagerTileSource(): OnlineTileSourceBase = object : XYTileSource(
    "CartoVoyager",
    0, 19, 256, ".png",
    arrayOf(
        "https://a.basemaps.cartocdn.com/rastertiles/voyager/",
        "https://b.basemaps.cartocdn.com/rastertiles/voyager/",
        "https://c.basemaps.cartocdn.com/rastertiles/voyager/",
        "https://d.basemaps.cartocdn.com/rastertiles/voyager/"
    ),
    "© OpenStreetMap, © CARTO"
) {
    override fun getTileURLString(pMapTileIndex: Long): String =
        baseUrl + MapTileIndex.getZoom(pMapTileIndex) + "/" +
            MapTileIndex.getX(pMapTileIndex) + "/" +
            MapTileIndex.getY(pMapTileIndex) + mImageFilenameEnding
}

private fun buildTopoTileSource(): OnlineTileSourceBase = object : XYTileSource(
    "OpenTopo",
    0, 17, 256, ".png",
    arrayOf(
        "https://a.tile.opentopomap.org/",
        "https://b.tile.opentopomap.org/",
        "https://c.tile.opentopomap.org/"
    ),
    "© OpenStreetMap, © OpenTopoMap"
) {
    override fun getTileURLString(pMapTileIndex: Long): String =
        baseUrl + MapTileIndex.getZoom(pMapTileIndex) + "/" +
            MapTileIndex.getX(pMapTileIndex) + "/" +
            MapTileIndex.getY(pMapTileIndex) + mImageFilenameEnding
}

@Composable
fun GroupMapTab(
    workspace: GroupWorkspaceState,
    mediaStorage: MediaStorageManager,
    focusedPostId: String? = null,
    onClearFocusedPost: () -> Unit = {},
    onOpenPostInCalendar: (MomentPostEntity) -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val density = LocalDensity.current
    val primaryArgb = MaterialTheme.colorScheme.primary.toArgb()
    val ui = LocalUiStrings.current
    val appStrings = LocalAppStrings.current
    val lang = LocalAppLanguage.current

    // Properly initialize osmdroid configuration with a descriptive User-Agent for OpenStreetMap
    remember {
        val prefs = context.getSharedPreferences("osmdroid_prefs", Context.MODE_PRIVATE)
        val base = File(context.cacheDir, "osmdroid")
        val tiles = File(base, "tiles")
        base.mkdirs()
        tiles.mkdirs()
        Configuration.getInstance().apply {
            load(context, prefs)
            userAgentValue = "OnceAWeek/1.0 (Android; private-album-map)"
            osmdroidBasePath = base
            osmdroidTileCache = tiles
            expirationExtendedDuration = 1000L * 60 * 60 * 24 * 14
        }
        true
    }

    // OpenStreetMap standard tiles (MAPNIK) as primary default map
    val tileSources = remember {
        listOf(
            TileSourceFactory.MAPNIK,
            buildTopoTileSource(),
            buildVoyagerTileSource()
        )
    }
    var tileSourceIndex by remember { mutableIntStateOf(0) }

    val allPinnedPosts = remember(workspace.posts) {
        workspace.posts.filter { it.latitude != null && it.longitude != null }
    }
    val authors = remember(allPinnedPosts) {
        allPinnedPosts.map { it.authorDeviceId to it.authorName }.distinctBy { it.first }
    }

    var mediaFilter by remember { mutableStateOf(MapMediaFilter.ALL) }
    var selectedAuthorId by remember { mutableStateOf<String?>(null) }

    val pinnedPosts = remember(allPinnedPosts, mediaFilter, selectedAuthorId) {
        allPinnedPosts.filter { post ->
            val mediaMatch = when (mediaFilter) {
                MapMediaFilter.ALL -> true
                MapMediaFilter.IMAGES -> post.mediaType == "IMAGE"
                MapMediaFilter.VIDEOS -> post.mediaType == "VIDEO"
            }
            val authorMatch = selectedAuthorId == null || post.authorDeviceId == selectedAuthorId
            mediaMatch && authorMatch
        }
    }

    val uniquePlaces = remember(pinnedPosts) {
        pinnedPosts
            .groupBy { post ->
                val cleanedName = post.locationName
                    ?.trim()
                    ?.replace(Regex("\\s+"), " ")
                    ?.lowercase()
                    ?.ifBlank { null }
                cleanedName ?: run {
                    val latBucket = ((post.latitude ?: 0.0) * 100.0).roundToInt()
                    val lonBucket = ((post.longitude ?: 0.0) * 100.0).roundToInt()
                    "coord_${latBucket}_$lonBucket"
                }
            }
            .map { (key, postsAtPlace) ->
                val sorted = postsAtPlace.sortedByDescending { it.createdAt }
                val newest = sorted.first()
                val label = newest.locationName?.trim()?.replace(Regex("\\s+"), " ")
                    ?.ifBlank { null }
                    ?: sorted.firstNotNullOfOrNull { p ->
                        p.locationName?.trim()?.replace(Regex("\\s+"), " ")?.ifBlank { null }
                    }
                    ?: newest.authorName
                UniqueMapPlace(
                    key = key,
                    label = label,
                    posts = sorted
                )
            }
            .sortedByDescending { it.posts.first().createdAt }
    }

    var selectedPost by remember { mutableStateOf<MomentPostEntity?>(null) }
    var fullscreenPost by remember { mutableStateOf<MomentPostEntity?>(null) }
    var mapViewRef by remember { mutableStateOf<MapView?>(null) }
    var currentZoom by remember { mutableDoubleStateOf(2.8) }
    var clusterRevision by remember { mutableIntStateOf(0) }

    val pinSizePx = with(density) { 54.dp.roundToPx() }
    val clusterRadiusPx = with(density) { 68.dp.toPx() }

    val clusters = remember(pinnedPosts, (currentZoom * 2.0).roundToInt(), clusterRevision) {
        clusterPostsForZoom(
            posts = pinnedPosts,
            zoom = currentZoom,
            thresholdPx = clusterRadiusPx
        )
    }

    fun fitAllPins(map: MapView) {
        if (pinnedPosts.isEmpty()) {
            map.controller.animateTo(GeoPoint(25.0, 10.0), 2.8, 350L)
        } else if (pinnedPosts.size == 1) {
            val p = pinnedPosts.first()
            map.controller.animateTo(GeoPoint(p.latitude!!, p.longitude!!), 12.5, 400L)
        } else {
            val lats = pinnedPosts.map { it.latitude!! }
            val lons = pinnedPosts.map { it.longitude!! }
            val latPad = ((lats.max() - lats.min()) * 0.2).coerceAtLeast(0.04)
            val lonPad = ((lons.max() - lons.min()) * 0.2).coerceAtLeast(0.04)
            val box = BoundingBox(
                (lats.max() + latPad).coerceAtMost(84.0),
                (lons.max() + lonPad).coerceAtMost(179.0),
                (lats.min() - latPad).coerceAtLeast(-84.0),
                (lons.min() - lonPad).coerceAtLeast(-179.0)
            )
            runCatching { map.zoomToBoundingBox(box, true, 120) }
        }
    }

    LaunchedEffect(focusedPostId, mapViewRef, pinnedPosts) {
        val map = mapViewRef ?: return@LaunchedEffect
        val target = focusedPostId?.let { id -> pinnedPosts.firstOrNull { it.id == id } }
        if (target != null) {
            selectedPost = target
            map.controller.animateTo(GeoPoint(target.latitude!!, target.longitude!!), 14.0, 450L)
            onClearFocusedPost()
        }
    }

    LaunchedEffect(tileSourceIndex, mapViewRef) {
        val map = mapViewRef ?: return@LaunchedEffect
        map.setTileSource(tileSources[tileSourceIndex])
        map.invalidate()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .testTag("group_map_view"),
            factory = { ctx ->
                MapView(ctx).apply {
                    setTileSource(tileSources[tileSourceIndex])
                    setUseDataConnection(true)
                    setMultiTouchControls(true)
                    isTilesScaledToDpi = true
                    zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
                    minZoomLevel = 2.0
                    maxZoomLevel = 19.0
                    isHorizontalMapRepetitionEnabled = true
                    isVerticalMapRepetitionEnabled = false
                    controller.setZoom(2.8)
                    controller.setCenter(GeoPoint(25.0, 10.0))
                    addMapListener(object : MapListener {
                        override fun onScroll(event: ScrollEvent?): Boolean = false
                        override fun onZoom(event: ZoomEvent?): Boolean {
                            val z = event?.zoomLevel ?: zoomLevelDouble
                            if (abs(z - currentZoom) >= 0.35) {
                                currentZoom = z
                            }
                            return false
                        }
                    })
                    post { onResume() }
                    mapViewRef = this
                }
            },
            update = { map ->
                // Rebuild only marker overlays while keeping tile layer intact
                map.overlays.removeAll { it is Marker }
                clusters.forEach { cluster ->
                    val isCluster = cluster.posts.size > 1
                    val leadPost = cluster.posts.first()
                    val marker = Marker(map).apply {
                        position = GeoPoint(cluster.centerLat, cluster.centerLon)
                        title = if (isCluster) ui.momentsCount(cluster.posts.size)
                        else leadPost.locationName ?: leadPost.authorName
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                        icon = createClusterOrPhotoPinDrawable(
                            context = context,
                            mediaStorage = mediaStorage,
                            leadPost = leadPost,
                            count = cluster.posts.size,
                            sizePx = pinSizePx,
                            accentArgb = primaryArgb,
                            isSelected = !isCluster && selectedPost?.id == leadPost.id
                        )
                        setOnMarkerClickListener { _, _ ->
                            if (isCluster) {
                                selectedPost = null
                                val lats = cluster.posts.map { it.latitude!! }
                                val lons = cluster.posts.map { it.longitude!! }
                                val latSpan = lats.max() - lats.min()
                                val lonSpan = lons.max() - lons.min()
                                if (latSpan < 0.0008 && lonSpan < 0.0008) {
                                    // Same exact coordinate — open preview card so user can pick the image for Calendar
                                    selectedPost = leadPost
                                    map.controller.animateTo(
                                        GeoPoint(cluster.centerLat, cluster.centerLon),
                                        (map.zoomLevelDouble + 2.0).coerceAtMost(18.0),
                                        350L
                                    )
                                } else {
                                    val box = BoundingBox(
                                        (lats.max() + latSpan * 0.25).coerceAtMost(84.0),
                                        (lons.max() + lonSpan * 0.25).coerceAtMost(179.0),
                                        (lats.min() - latSpan * 0.25).coerceAtLeast(-84.0),
                                        (lons.min() - lonSpan * 0.25).coerceAtLeast(-179.0)
                                    )
                                    runCatching { map.zoomToBoundingBox(box, true, 140) }
                                }
                                clusterRevision += 1
                            } else {
                                // Tapping an image directly on the map jumps to the Calendar with that matching image
                                onOpenPostInCalendar(leadPost)
                            }
                            true
                        }
                    }
                    map.overlays.add(marker)
                }
                map.invalidate()
            }
        )

        DisposableEffect(lifecycleOwner, mapViewRef) {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> mapViewRef?.onResume()
                    Lifecycle.Event.ON_PAUSE -> mapViewRef?.onPause()
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                mapViewRef?.onPause()
            }
        }

        LaunchedEffect(pinnedPosts.size, mapViewRef) {
            val map = mapViewRef ?: return@LaunchedEffect
            if (focusedPostId == null && selectedPost == null) {
                map.post { fitAllPins(map) }
            }
        }

        // Top photo filter & place overlay laid over the OpenStreetMap
        if (allPinnedPosts.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MapMediaFilter.entries.forEach { filter ->
                        val active = mediaFilter == filter
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (active) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                            shadowElevation = 3.dp,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    mediaFilter = filter
                                    selectedPost = null
                                }
                                .testTag("map_filter_${filter.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                when (filter) {
                                    MapMediaFilter.IMAGES -> Icon(
                                        Icons.Rounded.PhotoCamera, null,
                                        tint = if (active) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    MapMediaFilter.VIDEOS -> Icon(
                                        Icons.Rounded.Videocam, null,
                                        tint = if (active) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    MapMediaFilter.ALL -> Unit
                                }
                                val filterLabel = when (filter) {
                                    MapMediaFilter.ALL -> ui.filterAll
                                    MapMediaFilter.IMAGES -> ui.filterPhotos
                                    MapMediaFilter.VIDEOS -> ui.filterVideos
                                }
                                Text(
                                    text = filterLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    if (authors.size > 1) {
                        authors.forEach { (authorId, authorName) ->
                            val active = selectedAuthorId == authorId
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (active) MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                                shadowElevation = 3.dp,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        selectedAuthorId = if (active) null else authorId
                                        selectedPost = null
                                    }
                            ) {
                                Text(
                                    text = authorName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) MaterialTheme.colorScheme.onSecondary
                                    else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }

                if (uniquePlaces.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        uniquePlaces.forEach { place ->
                            val primaryPost = place.posts.first()
                            val active = selectedPost != null && place.posts.any { it.id == selectedPost?.id }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (active) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        selectedPost = primaryPost
                                        val map = mapViewRef
                                        if (map != null) {
                                            if (place.posts.size == 1) {
                                                map.controller.animateTo(
                                                    GeoPoint(primaryPost.latitude!!, primaryPost.longitude!!),
                                                    13.5,
                                                    400L
                                                )
                                            } else {
                                                val lats = place.posts.map { it.latitude!! }
                                                val lons = place.posts.map { it.longitude!! }
                                                val latSpan = lats.max() - lats.min()
                                                val lonSpan = lons.max() - lons.min()
                                                if (latSpan < 0.005 && lonSpan < 0.005) {
                                                    map.controller.animateTo(
                                                        GeoPoint(lats.average(), lons.average()),
                                                        13.5,
                                                        400L
                                                    )
                                                } else {
                                                    val latPad = (latSpan * 0.25).coerceAtLeast(0.02)
                                                    val lonPad = (lonSpan * 0.25).coerceAtLeast(0.02)
                                                    val box = BoundingBox(
                                                        (lats.max() + latPad).coerceAtMost(84.0),
                                                        (lons.max() + lonPad).coerceAtMost(179.0),
                                                        (lats.min() - latPad).coerceAtLeast(-84.0),
                                                        (lons.min() - lonPad).coerceAtLeast(-179.0)
                                                    )
                                                    runCatching { map.zoomToBoundingBox(box, true, 120) }
                                                }
                                            }
                                        }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocationOn,
                                        contentDescription = null,
                                        tint = if (active) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (place.posts.size > 1) "${place.label} · ${place.posts.size}"
                                        else place.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                shadowElevation = 3.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 14.dp, start = 16.dp, end = 16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = ui.noPlacesYet,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Right-side Zoom, Layer & Fit controls
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalIconButton(
                onClick = { tileSourceIndex = (tileSourceIndex + 1) % tileSources.size },
                modifier = Modifier.testTag("map_layer_toggle")
            ) {
                Icon(Icons.Rounded.Layers, contentDescription = ui.mapStyleDesc)
            }
            FilledTonalIconButton(
                onClick = {
                    mapViewRef?.let {
                        it.controller.zoomIn()
                        currentZoom = it.zoomLevelDouble
                    }
                },
                modifier = Modifier.testTag("map_zoom_in")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = ui.zoomInDesc)
            }
            FilledTonalIconButton(
                onClick = {
                    mapViewRef?.let {
                        it.controller.zoomOut()
                        currentZoom = it.zoomLevelDouble
                    }
                },
                modifier = Modifier.testTag("map_zoom_out")
            ) {
                Icon(Icons.Rounded.Remove, contentDescription = ui.zoomOutDesc)
            }
            FilledTonalIconButton(
                onClick = { mapViewRef?.let { fitAllPins(it) } },
                modifier = Modifier.testTag("map_fit_all")
            ) {
                Icon(Icons.Rounded.MyLocation, contentDescription = ui.fitAllPlacesDesc)
            }
        }

        // Bottom Selected Post Polaroid preview card
        AnimatedVisibility(
            visible = selectedPost != null,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            val post = selectedPost
            if (post != null) {
                PolaroidPaperCard(
                    onClick = { onOpenPostInCalendar(post) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp)
                        .testTag("map_preview_open_calendar")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MomentMediaThumbnail(
                            post = post,
                            mediaStorage = mediaStorage,
                            modifier = Modifier
                                .size(76.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                EmojiAvatar(emoji = post.authorEmoji, size = 20.dp)
                                Text(
                                    text = post.authorName,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Text(
                                    text = "· ${DateScheduleUtils.formatRelativeDay(post.createdAt, language = lang)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            if (!post.locationName.isNullOrBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocationOn,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = post.locationName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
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
                        IconButton(
                            onClick = { onOpenPostInCalendar(post) },
                            modifier = Modifier.clip(CircleShape)
                        ) {
                            Icon(
                                Icons.Rounded.CalendarMonth,
                                contentDescription = ui.openInCalendar,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = { selectedPost = null },
                            modifier = Modifier.clip(CircleShape)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = appStrings.close, modifier = Modifier.size(18.dp))
                        }
                    }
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
}

private fun latLonToWorldPx(lat: Double, lon: Double, zoom: Double): Pair<Double, Double> {
    val scale = 256.0 * 2.0.pow(zoom)
    val clampedLat = lat.coerceIn(-85.0, 85.0)
    val x = (lon + 180.0) / 360.0 * scale
    val rad = Math.toRadians(clampedLat)
    val y = (1.0 - ln(tan(rad) + 1.0 / cos(rad)) / Math.PI) / 2.0 * scale
    return x to y
}

private fun clusterPostsForZoom(
    posts: List<MomentPostEntity>,
    zoom: Double,
    thresholdPx: Float
): List<PhotoCluster> {
    if (posts.isEmpty()) return emptyList()
    // When zoomed in very closely, show individual pins separately unless almost identical
    val effectiveThreshold = if (zoom >= 15.5) thresholdPx * 0.25f else thresholdPx
    val used = BooleanArray(posts.size)
    val out = mutableListOf<PhotoCluster>()
    val coords = posts.map { latLonToWorldPx(it.latitude!!, it.longitude!!, zoom) }

    for (i in posts.indices) {
        if (used[i]) continue
        used[i] = true
        val group = mutableListOf(posts[i])
        val (ax, ay) = coords[i]
        for (j in i + 1 until posts.size) {
            if (used[j]) continue
            val (bx, by) = coords[j]
            val dx = ax - bx
            val dy = ay - by
            if (dx * dx + dy * dy <= effectiveThreshold * effectiveThreshold) {
                used[j] = true
                group.add(posts[j])
            }
        }
        val avgLat = group.map { it.latitude!! }.average()
        val avgLon = group.map { it.longitude!! }.average()
        out.add(PhotoCluster(avgLat, avgLon, group))
    }
    return out
}

private fun createClusterOrPhotoPinDrawable(
    context: Context,
    mediaStorage: MediaStorageManager,
    leadPost: MomentPostEntity,
    count: Int,
    sizePx: Int,
    accentArgb: Int,
    isSelected: Boolean
): BitmapDrawable {
    val isCluster = count > 1
    val scale = when {
        isCluster -> 1.12f
        isSelected -> 1.18f
        else -> 1f
    }
    val badgeExtra = if (isCluster) (sizePx * 0.18f).toInt() else 0
    val w = (sizePx * scale).toInt() + badgeExtra
    val cardSize = (sizePx * scale).toInt()
    val tail = (cardSize * 0.20f).toInt()
    val h = cardSize + tail + badgeExtra

    val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)

    val cardLeft = (badgeExtra / 3f)
    val cardTop = badgeExtra * 0.65f
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isSelected || isCluster) accentArgb else AndroidColor.WHITE
        style = Paint.Style.FILL
    }
    val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.WHITE
        style = Paint.Style.FILL
    }
    val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.argb(65, 0, 0, 0)
        style = Paint.Style.FILL
    }

    val radius = cardSize * 0.24f
    val cardRect = RectF(cardLeft + 2f, cardTop + 2f, cardLeft + cardSize - 2f, cardTop + cardSize - 2f)

    // Stacked card backing when clustered
    if (isCluster) {
        val backRect = RectF(cardRect.left + 6f, cardRect.top - 5f, cardRect.right + 6f, cardRect.bottom - 5f)
        canvas.drawRoundRect(backRect, radius, radius, shadowPaint)
        canvas.drawRoundRect(backRect, radius, radius, whitePaint)
    }

    // Drop shadow
    canvas.drawRoundRect(
        RectF(cardRect.left + 1f, cardRect.top + 3f, cardRect.right + 1f, cardRect.bottom + 3f),
        radius, radius, shadowPaint
    )

    // Pointer triangle
    val cx = cardRect.centerX()
    val pointer = Path().apply {
        moveTo(cx - cardSize * 0.14f, cardRect.bottom - 5f)
        lineTo(cx, cardRect.bottom + tail - 2f)
        lineTo(cx + cardSize * 0.14f, cardRect.bottom - 5f)
        close()
    }
    canvas.drawPath(pointer, borderPaint)
    canvas.drawRoundRect(cardRect, radius, radius, borderPaint)

    val pad = (cardSize * 0.08f).coerceAtLeast(4f)
    val innerRect = RectF(cardRect.left + pad, cardRect.top + pad, cardRect.right - pad, cardRect.bottom - pad)
    val clipPath = Path().apply {
        addRoundRect(innerRect, radius * 0.72f, radius * 0.72f, Path.Direction.CW)
    }

    val file = runCatching {
        val thumb = leadPost.thumbFileName
        if (!thumb.isNullOrBlank()) mediaStorage.getThumbFile(thumb)
        else mediaStorage.getMediaFile(leadPost.mediaType, leadPost.mediaFileName)
    }.getOrNull()

    val bitmap = if (file != null && file.exists()) {
        runCatching {
            val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        }.getOrNull()
    } else null

    canvas.save()
    canvas.clipPath(clipPath)
    if (bitmap != null) {
        val bmpRatio = bitmap.width.toFloat() / bitmap.height.coerceAtLeast(1)
        val drawRect = if (bmpRatio >= 1f) {
            val drawW = innerRect.height() * bmpRatio
            val left = innerRect.centerX() - drawW / 2f
            RectF(left, innerRect.top, left + drawW, innerRect.bottom)
        } else {
            val drawH = innerRect.width() / bmpRatio
            val top = innerRect.centerY() - drawH / 2f
            RectF(innerRect.left, top, innerRect.right, top + drawH)
        }
        canvas.drawBitmap(bitmap, null, drawRect, Paint(Paint.FILTER_BITMAP_FLAG))
        bitmap.recycle()
    } else {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentArgb }
        canvas.drawRect(innerRect, fill)
        canvas.drawCircle(innerRect.centerX(), innerRect.centerY(), innerRect.width() * 0.22f, whitePaint)
    }
    canvas.restore()

    // Count pill badge for clustered photos
    if (isCluster) {
        val br = (cardSize * 0.23f).coerceAtLeast(18f)
        val bx = cardRect.right - br * 0.3f
        val by = cardRect.top + br * 0.3f
        canvas.drawCircle(bx, by + 2f, br, shadowPaint)
        canvas.drawCircle(bx, by, br, whitePaint)
        canvas.drawCircle(bx, by, br - 3f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentArgb })
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.WHITE
            textSize = br * 1.05f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
        val textY = by - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(count.toString(), bx, textY, textPaint)
    }

    return BitmapDrawable(context.resources, out)
}
