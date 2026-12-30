package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.data.local.AlbumEntity
import com.example.data.location.PlaceSelection
import com.example.data.media.MediaStorageManager
import com.example.ui.components.PolaroidPaperCard
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalUiStrings
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaComposerSheet(
    albums: List<AlbumEntity>,
    mediaStorage: MediaStorageManager,
    onDismiss: () -> Unit,
    onPublishUri: (
        uri: Uri,
        hintIsVideo: Boolean?,
        caption: String,
        albumId: String?,
        location: PlaceSelection?
    ) -> Unit,
    onPublishMultipleUris: (
        uris: List<Uri>,
        caption: String,
        albumId: String?,
        location: PlaceSelection?
    ) -> Unit = { _, _, _, _ -> },
    onPublishCameraFile: (
        file: File,
        isVideo: Boolean,
        caption: String,
        albumId: String?,
        location: PlaceSelection?
    ) -> Unit,
    onError: (String) -> Unit
) {
    val context = LocalContext.current
    val ui = LocalUiStrings.current
    val appStrings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var pickedUri by remember { mutableStateOf<Uri?>(null) }
    var pickedMultiUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var pickedIsVideo by remember { mutableStateOf<Boolean?>(null) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }
    var capturedCameraFile by remember { mutableStateOf<File?>(null) }
    var pendingCameraIsVideo by remember { mutableStateOf(false) }
    var caption by remember { mutableStateOf("") }
    var selectedAlbumId by remember { mutableStateOf<String?>(null) }
    var selectedPlace by remember { mutableStateOf<PlaceSelection?>(null) }
    var showLocationPicker by remember { mutableStateOf(false) }

    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            capturedCameraFile = null
            pickedMultiUris = emptyList()
            pickedUri = uri
            val mime = context.contentResolver.getType(uri).orEmpty()
            pickedIsVideo = mime.startsWith("video/")
        }
    }

    val multiPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 8)
    ) { uris ->
        if (uris.isNotEmpty()) {
            capturedCameraFile = null
            pickedUri = null
            pickedIsVideo = false
            pickedMultiUris = uris.take(8)
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { ok ->
        if (ok && pendingCameraFile != null) {
            pickedUri = null
            capturedCameraFile = pendingCameraFile
            pickedIsVideo = false
        }
    }

    val captureVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CaptureVideo()
    ) { ok ->
        if (ok && pendingCameraFile != null) {
            pickedUri = null
            capturedCameraFile = pendingCameraFile
            pickedIsVideo = true
        }
    }

    val launchCamera = { isVideo: Boolean ->
        runCatching {
            val (uri, file) = mediaStorage.createCameraCaptureUri(isVideo)
            pendingCameraFile = file
            pendingCameraIsVideo = isVideo
            if (isVideo) captureVideoLauncher.launch(uri)
            else takePictureLauncher.launch(uri)
        }.onFailure {
            onError(ui.cameraUnavailable)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchCamera(pendingCameraIsVideo)
        else onError(ui.cameraPermissionMissing)
    }

    fun requestCameraAndLaunch(isVideo: Boolean) {
        pendingCameraIsVideo = isVideo
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) launchCamera(isVideo)
        else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = ui.share,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val useTwoRows = maxWidth < 380.dp
                if (useTwoRows) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SourceChoiceTile(
                                icon = Icons.Rounded.PhotoCamera,
                                label = ui.sourcePhoto,
                                onClick = { requestCameraAndLaunch(false) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("composer_camera_photo_button")
                            )
                            SourceChoiceTile(
                                icon = Icons.Rounded.Videocam,
                                label = ui.sourceVideo,
                                onClick = { requestCameraAndLaunch(true) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("composer_camera_video_button")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SourceChoiceTile(
                                icon = Icons.Rounded.PhotoLibrary,
                                label = ui.sourceGallery,
                                onClick = {
                                    galleryPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("composer_gallery_button")
                            )
                            SourceChoiceTile(
                                icon = Icons.Rounded.Collections,
                                label = ui.sourceStack,
                                onClick = {
                                    multiPhotoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("composer_multi_photo_button")
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SourceChoiceTile(
                            icon = Icons.Rounded.PhotoCamera,
                            label = ui.sourcePhoto,
                            onClick = { requestCameraAndLaunch(false) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("composer_camera_photo_button")
                        )
                        SourceChoiceTile(
                            icon = Icons.Rounded.Videocam,
                            label = ui.sourceVideo,
                            onClick = { requestCameraAndLaunch(true) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("composer_camera_video_button")
                        )
                        SourceChoiceTile(
                            icon = Icons.Rounded.PhotoLibrary,
                            label = ui.sourceGallery,
                            onClick = {
                                galleryPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("composer_gallery_button")
                        )
                        SourceChoiceTile(
                            icon = Icons.Rounded.Collections,
                            label = ui.sourceStack,
                            onClick = {
                                multiPhotoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("composer_multi_photo_button")
                        )
                    }
                }
            }

            val hasMedia = pickedUri != null || capturedCameraFile != null || pickedMultiUris.isNotEmpty()
            if (hasMedia) {
                PolaroidPaperCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        if (pickedMultiUris.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = ui.stackReadyHint(pickedMultiUris.size),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    pickedMultiUris.forEachIndexed { idx, uri ->
                                        Box(
                                            modifier = Modifier
                                                .size(132.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                        ) {
                                            AsyncImage(
                                                model = uri,
                                                contentDescription = ui.photoIndexDesc(idx + 1),
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.matchParentSize()
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.65f),
                                                modifier = Modifier
                                                    .align(Alignment.TopStart)
                                                    .padding(6.dp)
                                            ) {
                                                Text(
                                                    text = "${idx + 1}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = androidx.compose.ui.graphics.Color.White,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    pickedMultiUris = pickedMultiUris.filterIndexed { i, _ -> i != idx }
                                                },
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .minimumInteractiveComponentSize()
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(22.dp)
                                                        .clip(RoundedCornerShape(50))
                                                        .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.7f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Close,
                                                        contentDescription = ui.remove,
                                                        tint = androidx.compose.ui.graphics.Color.White,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(210.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                if (pickedIsVideo == true) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("🎬", fontSize = 40.sp)
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = ui.videoReady,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                } else {
                                    AsyncImage(
                                        model = pickedUri ?: capturedCameraFile,
                                        contentDescription = ui.previewDesc,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.matchParentSize()
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = caption,
                            onValueChange = { caption = it },
                            placeholder = { Text(ui.captionPlaceholder) },
                            maxLines = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("composer_caption_input")
                        )
                    }
                }

                // Location tag row
                val place = selectedPlace
                if (place != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { showLocationPicker = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = place.name,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { selectedPlace = null }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = ui.removeLocation,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = { showLocationPicker = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("composer_add_location_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddLocationAlt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(appStrings.addLocation, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                if (albums.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        albums.forEach { album ->
                            val selected = selectedAlbumId == album.id
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceContainer
                                    )
                                    .border(
                                        1.dp,
                                        if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant,
                                        RoundedCornerShape(50)
                                    )
                                    .clickable {
                                        selectedAlbumId = if (selected) null else album.id
                                    }
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = album.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        val file = capturedCameraFile
                        val uri = pickedUri
                        when {
                            pickedMultiUris.size > 1 -> onPublishMultipleUris(pickedMultiUris, caption, selectedAlbumId, selectedPlace)
                            pickedMultiUris.size == 1 -> onPublishUri(pickedMultiUris.first(), false, caption, selectedAlbumId, selectedPlace)
                            file != null -> onPublishCameraFile(file, pickedIsVideo == true, caption, selectedAlbumId, selectedPlace)
                            uri != null -> onPublishUri(uri, pickedIsVideo, caption, selectedAlbumId, selectedPlace)
                        }
                        onDismiss()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("composer_send_button")
                ) {
                    Text(
                        if (pickedMultiUris.size > 1) ui.sendStack(pickedMultiUris.size) else ui.send,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            TextButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text(appStrings.cancel)
            }
        }
    }

    if (showLocationPicker) {
        LocationPickerDialog(
            initialPlace = selectedPlace,
            onDismiss = { showLocationPicker = false },
            onSelect = { place ->
                selectedPlace = place
                showLocationPicker = false
            },
            onMessage = onError
        )
    }
}

@Composable
private fun SourceChoiceTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = modifier
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(26.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
