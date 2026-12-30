package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SyncAlt
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.BadgeCatalog
import com.example.data.GlobalMemberStats
import com.example.data.local.UserProfileEntity
import com.example.data.media.MediaStorageManager
import com.example.network.LocalNetworkUtils
import com.example.ui.components.AnimatedCharacterAvatar
import com.example.ui.components.BadgeSelectionDialog
import com.example.ui.components.CropMode
import com.example.ui.components.ImageCropDialog
import com.example.ui.components.MemoryPointsBadge
import com.example.ui.components.MountainPeakIcon
import com.example.ui.components.PolaroidPaperCard
import com.example.ui.components.ShowcaseBadgePill
import com.example.ui.components.adventureCharacters
import com.example.ui.components.findAdventureCharacter
import com.example.ui.theme.AppThemeId

import com.example.ui.components.LanguageSelectorDialog
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalSettingsStrings
import com.example.ui.i18n.localizedName
import com.example.ui.i18n.localizedSubtitle
import com.example.ui.i18n.resolveEffectiveLanguage

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileThemeStudioScreen(
    profile: UserProfileEntity?,
    activeTheme: AppThemeId,
    selectedLanguage: AppLanguage = AppLanguage.SYSTEM,
    mediaStorage: MediaStorageManager,
    globalStats: GlobalMemberStats = GlobalMemberStats(),
    recentUnlockedBadgeIds: Set<String> = emptySet(),
    serverPort: Int = 8421,
    serverRunning: Boolean = false,
    onBack: () -> Unit,
    onSaveProfile: (name: String, bio: String, characterId: String, avatarUri: Uri?) -> Unit,
    onSaveSelectedBadges: (List<String>) -> Unit = {},
    onSelectTheme: (AppThemeId) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit = {},
    onExportBackup: (uri: Uri, password: String) -> Unit = { _, _ -> },
    onImportBackup: (uri: Uri, password: String) -> Unit = { _, _ -> }
) {
    BackHandler(onBack = onBack)

    val strings = LocalAppStrings.current
    val settingsStrings = LocalSettingsStrings.current
    var showBadgePicker by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }

    var name by remember(profile?.displayName) { mutableStateOf(profile?.displayName.orEmpty()) }
    var bio by remember(profile?.bio) { mutableStateOf(profile?.bio.orEmpty()) }
    var selectedCharacterId by remember(profile?.avatarEmoji) {
        mutableStateOf(
            findAdventureCharacter(profile?.avatarEmoji)?.id ?: adventureCharacters.first().id
        )
    }
    var pickedAvatarUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCropUri by remember { mutableStateOf<Uri?>(null) }

    val selectedCharacter = findAdventureCharacter(selectedCharacterId) ?: adventureCharacters.first()
    val existingAvatarFile = profile?.avatarFileName?.let {
        runCatching { mediaStorage.getAvatarFile(it) }.getOrNull()
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) pendingCropUri = uri }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("profile_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.content_desc_back)
                        )
                    }
                },
                title = {
                    Text(
                        text = strings.profileAndDesigns,
                        style = MaterialTheme.typography.headlineSmall
                    )
                }
            )
        }
    ) { padding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            val useTwoColumns = maxWidth >= 760.dp
            val profileAndTechCard: @Composable () -> Unit = {
                Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    PolaroidPaperCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clickable {
                                            photoPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    when {
                                        pickedAvatarUri != null -> AsyncImage(
                                            model = pickedAvatarUri,
                                            contentDescription = settingsStrings.profilePhotoDesc,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(CircleShape)
                                                .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                        )
                                        existingAvatarFile != null && existingAvatarFile.exists() -> AsyncImage(
                                            model = existingAvatarFile,
                                            contentDescription = settingsStrings.profilePhotoDesc,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(CircleShape)
                                                .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                        )
                                        else -> AnimatedCharacterAvatar(
                                            character = selectedCharacter,
                                            size = 64.dp,
                                            borderColor = MaterialTheme.colorScheme.primary,
                                            borderWidth = 2.dp
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    FlowRow(
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        itemVerticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TextButton(
                                            onClick = {
                                                photoPicker.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            }
                                        ) {
                                            Icon(Icons.Rounded.AddAPhoto, null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                settingsStrings.cropPhoto,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (globalStats.currentBestStreak > 0) {
                                            MemoryPointsBadge(points = globalStats.currentBestStreak, compact = true)
                                        }
                                    }
                                    Text(
                                        text = if (globalStats.totalMoments == 1) settingsStrings.momentsAndPointsOne(globalStats.memoryPoints)
                                        else settingsStrings.momentsAndPointsMany(globalStats.totalMoments, globalStats.memoryPoints),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(start = 12.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                adventureCharacters.forEach { character ->
                                    val active = character.id == selectedCharacterId && pickedAvatarUri == null
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                pickedAvatarUri = null
                                                selectedCharacterId = character.id
                                            }
                                            .padding(4.dp)
                                    ) {
                                        AnimatedCharacterAvatar(
                                            character = character,
                                            size = 48.dp,
                                            borderColor = if (active) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outlineVariant,
                                            borderWidth = if (active) 2.5.dp else 1.dp,
                                            animated = active
                                        )
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = character.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (active) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it },
                                label = { Text(strings.nameLabel) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("profile_name_input")
                            )
                            OutlinedTextField(
                                value = bio,
                                onValueChange = { bio = it },
                                label = { Text(strings.bioLabel) },
                                maxLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = { onSaveProfile(name, bio, selectedCharacterId, pickedAvatarUri) },
                                enabled = name.trim().isNotEmpty(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("save_profile_button")
                            ) {
                                Text(strings.save)
                            }
                        }
                    }
                    // 1a. Memory Points & customizable 5-badge showcase card
                    val evaluatedBadges = remember(globalStats) { BadgeCatalog.evaluateAll(globalStats) }
                    val unlockedCount = evaluatedBadges.count { it.isUnlocked }
                    val showcaseBadges = remember(globalStats) { BadgeCatalog.computeShowcaseBadges(globalStats) }

                    PolaroidPaperCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.tertiaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        MountainPeakIcon(
                                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                            size = 20.dp
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = settingsStrings.memoryPointsAndBadges,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = settingsStrings.bestStreakAndBadges(globalStats.currentBestStreak, unlockedCount, evaluatedBadges.size),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            if (showcaseBadges.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    showcaseBadges.forEach { badge ->
                                        ShowcaseBadgePill(
                                            badge = badge,
                                            onClick = { showBadgePicker = true }
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = settingsStrings.unlockFirstBadgeHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            androidx.compose.material3.OutlinedButton(
                                onClick = { showBadgePicker = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("manage_badges_button")
                            ) {
                                Text(
                                    strings.allBadgesButton(evaluatedBadges.size, showcaseBadges.size, BadgeCatalog.MAX_SHOWCASE_BADGES),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    // 1a2. In-app language selector (defaults to System language)
                    PolaroidPaperCard(
                        onClick = { showLanguageDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_language_card")
                    ) {
                        val effectiveLang = resolveEffectiveLanguage(selectedLanguage)
                        val subtitle = if (selectedLanguage == AppLanguage.SYSTEM) {
                            "${strings.systemLanguage} (${effectiveLang.nativeName})"
                        } else {
                            "${selectedLanguage.flag} ${selectedLanguage.nativeName}"
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (selectedLanguage == AppLanguage.SYSTEM) effectiveLang.flag else selectedLanguage.flag,
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.languageLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = strings.chooseLanguage,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 128.dp)
                            )
                        }
                    }

                    // 1b. Password-protected encrypted local backup & restore (.oawbak)
                    EncryptedBackupCard(
                        onExportBackup = onExportBackup,
                        onImportBackup = onImportBackup
                    )

                    // 1c. Expandable technical explanation: Direct peer-to-peer transfer without a central server
                    TechnicalTransferCard(
                        serverPort = serverPort,
                        serverRunning = serverRunning
                    )
                }
            }

            val themesSection: @Composable () -> Unit = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = strings.designs,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        val classic = listOf(
                            AppThemeId.POLAROID,
                            AppThemeId.KINO_NACHT,
                            AppThemeId.SALBEI_LEINEN,
                            AppThemeId.SONNENUNTERGANG
                        )
                        classic.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                pair.forEach { theme ->
                                    ThemePreviewCard(
                                        theme = theme,
                                        selected = theme == activeTheme,
                                        onClick = { onSelectTheme(theme) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("theme_card_${theme.id}")
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = strings.seasonsAndHolidays,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        val seasonal = listOf(
                            AppThemeId.FRUEHLING,
                            AppThemeId.SOMMER,
                            AppThemeId.HERBST,
                            AppThemeId.WEIHNACHTEN
                        )
                        seasonal.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                pair.forEach { theme ->
                                    ThemePreviewCard(
                                        theme = theme,
                                        selected = theme == activeTheme,
                                        onClick = { onSelectTheme(theme) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("theme_card_${theme.id}")
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = strings.newWorlds,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        val worlds = listOf(
                            AppThemeId.NORDLICHT,
                            AppThemeId.LAVENDEL,
                            AppThemeId.OZEAN,
                            AppThemeId.RETRO_CAFE
                        )
                        worlds.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                pair.forEach { theme ->
                                    ThemePreviewCard(
                                        theme = theme,
                                        selected = theme == activeTheme,
                                        onClick = { onSelectTheme(theme) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("theme_card_${theme.id}")
                                    )
                                }
                            }
                        }
                    }
                }

            if (useTwoColumns) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 1080.dp),
                    contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 40.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(24.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(modifier = Modifier.weight(1f)) { profileAndTechCard() }
                            Box(modifier = Modifier.weight(1f)) { themesSection() }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 600.dp),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 40.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    item { profileAndTechCard() }
                    item { themesSection() }
                }
            }
        }
    }

    pendingCropUri?.let { uri ->
        ImageCropDialog(
            sourceUri = uri,
            mode = CropMode.AVATAR_CIRCLE,
            onDismiss = { pendingCropUri = null },
            onCropped = { croppedUri ->
                pickedAvatarUri = croppedUri
                pendingCropUri = null
            }
        )
    }

    if (showBadgePicker) {
        BadgeSelectionDialog(
            globalStats = globalStats,
            initialSelectedIds = globalStats.selectedBadgeIds,
            recentUnlockedIds = recentUnlockedBadgeIds,
            onDismiss = { showBadgePicker = false },
            onSave = { chosenIds ->
                onSaveSelectedBadges(chosenIds)
                showBadgePicker = false
            }
        )
    }

    if (showLanguageDialog) {
        LanguageSelectorDialog(
            selectedLanguage = selectedLanguage,
            onSelect = onSelectLanguage,
            onDismiss = { showLanguageDialog = false }
        )
    }
}

@Composable
private fun ThemePreviewCard(
    theme: AppThemeId,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(theme.previewBg)
            .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = if (selected) theme.previewPrimary else theme.previewInk.copy(alpha = 0.14f),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MiniCameraIcon(theme = theme, modifier = Modifier.size(44.dp))
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = LocalSettingsStrings.current.activeLabel,
                    tint = theme.previewPrimary,
                    modifier = Modifier.size(22.dp)
                )
            } else {
                Text(text = theme.badgeEmoji)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(theme.previewCard)
                .border(1.dp, theme.previewInk.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(theme.previewPrimary)
            )
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(theme.previewSecondary)
            )
            Box(
                modifier = Modifier
                    .height(6.dp)
                    .weight(1f)
                    .clip(RoundedCornerShape(4.dp))
                    .background(theme.previewInk.copy(alpha = 0.16f))
            )
        }

        Column {
            val lang = LocalAppLanguage.current
            Text(
                text = theme.localizedName(lang),
                style = MaterialTheme.typography.titleSmall,
                color = theme.previewInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = theme.localizedSubtitle(lang),
                style = MaterialTheme.typography.bodySmall,
                color = theme.previewInk.copy(alpha = 0.68f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MiniCameraIcon(
    theme: AppThemeId,
    modifier: Modifier = Modifier
) {
    val drawableRes = remember(theme) {
        when (theme) {
            AppThemeId.POLAROID -> R.drawable.ic_launcher_foreground
            AppThemeId.KINO_NACHT -> R.drawable.ic_launcher_kino_foreground
            AppThemeId.SALBEI_LEINEN -> R.drawable.ic_launcher_salbei_foreground
            AppThemeId.SONNENUNTERGANG -> R.drawable.ic_launcher_sunset_foreground
            AppThemeId.FRUEHLING -> R.drawable.ic_launcher_spring_foreground
            AppThemeId.SOMMER -> R.drawable.ic_launcher_summer_foreground
            AppThemeId.HERBST -> R.drawable.ic_launcher_autumn_foreground
            AppThemeId.WEIHNACHTEN -> R.drawable.ic_launcher_christmas_foreground
            else -> null
        }
    }
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        if (drawableRes != null) {
            Image(
                painter = painterResource(id = drawableRes),
                contentDescription = theme.localizedName(LocalAppLanguage.current),
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // Matching minimalist frosted glass badge for themes without separate launcher alias
            Box(
                modifier = Modifier
                    .fillMaxSize(0.76f)
                    .clip(RoundedCornerShape(11.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                theme.previewPrimary.copy(alpha = 0.88f),
                                theme.previewSecondary.copy(alpha = 0.82f)
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = 0.85f),
                                Color.White.copy(alpha = 0.25f)
                            )
                        ),
                        shape = RoundedCornerShape(11.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.22f))
                        .border(1.5.dp, Color.White.copy(alpha = 0.9f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(theme.iconBottom)
                    )
                }
            }
        }
    }
}

@Composable
private fun TechnicalTransferCard(
    serverPort: Int,
    serverRunning: Boolean
) {
    var expanded by remember { mutableStateOf(false) }
    val s = LocalSettingsStrings.current
    val localIp = remember(expanded, serverPort, serverRunning) {
        if (expanded) LocalNetworkUtils.getPrimaryLocalIp() else null
    }

    PolaroidPaperCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 18.dp, vertical = 16.dp)
                    .testTag("profile_tech_expand_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lan,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = s.techCardTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = s.techCardSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) s.techCollapseDesc else s.techExpandDesc,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 18.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Visual Peer-to-Peer Diagram (No central server!)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CloudOff,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = s.techNoServerPill,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                PeerNodeBadge(
                                    label = s.techYourPhone,
                                    sub = ":${serverPort}",
                                    icon = Icons.Rounded.PhoneAndroid
                                )
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SyncAlt,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Text(
                                        text = s.techNetworkHint,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        lineHeight = 13.sp
                                    )
                                }
                                PeerNodeBadge(
                                    label = s.techFriends,
                                    sub = s.techPeerServer,
                                    icon = Icons.Rounded.PhoneAndroid
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = if (serverRunning) s.techServerActive else s.techServerPaused,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (serverRunning) MaterialTheme.colorScheme.secondary
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = if (localIp != null) "$localIp:$serverPort" else "Port $serverPort",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    // Detailed technical step-by-step breakdown matching the real app code
                    TechStepRow(
                        icon = Icons.Rounded.Router,
                        title = s.techStep1Title,
                        badge = "TCP · HTTP/1.1",
                        body = s.techStep1Body(serverPort)
                    )
                    TechStepRow(
                        icon = Icons.Rounded.Key,
                        title = s.techStep2Title,
                        badge = "RSA-2048 · AES-256",
                        body = s.techStep2Body
                    )
                    TechStepRow(
                        icon = Icons.Rounded.VerifiedUser,
                        title = s.techStep3Title,
                        badge = "RSA-OAEP · SHA-256",
                        body = s.techStep3Body
                    )
                    TechStepRow(
                        icon = Icons.Rounded.Security,
                        title = s.techStep4Title,
                        badge = "HMAC-SHA256",
                        body = s.techStep4Body
                    )
                    TechStepRow(
                        icon = Icons.Rounded.Lock,
                        title = s.techStep5Title,
                        badge = "AES-256-GCM",
                        body = s.techStep5Body
                    )

                    Text(
                        text = s.techFooterNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun PeerNodeBadge(
    label: String,
    sub: String,
    icon: ImageVector
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = sub,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TechStepRow(
    icon: ImageVector,
    title: String,
    badge: String,
    body: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EncryptedBackupCard(
    onExportBackup: (uri: Uri, password: String) -> Unit,
    onImportBackup: (uri: Uri, password: String) -> Unit
) {
    var pendingExportUri by remember { mutableStateOf<Uri?>(null) }
    var pendingImportUri by remember { mutableStateOf<Uri?>(null) }
    var password by remember { mutableStateOf("") }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) {
            password = ""
            pendingExportUri = uri
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            password = ""
            pendingImportUri = uri
        }
    }

    PolaroidPaperCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = LocalAppStrings.current.backupTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = LocalAppStrings.current.backupSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val stackBackupBtns = maxWidth < 360.dp
                if (stackBackupBtns) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        androidx.compose.material3.Button(
                            onClick = { exportLauncher.launch("OnceAWeek_Backup.oawbak") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("backup_export_button")
                        ) {
                            Text(
                                LocalAppStrings.current.backupExport,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        androidx.compose.material3.OutlinedButton(
                            onClick = { importLauncher.launch(arrayOf("*/*")) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("backup_import_button")
                        ) {
                            Text(
                                LocalAppStrings.current.backupImport,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        androidx.compose.material3.Button(
                            onClick = { exportLauncher.launch("OnceAWeek_Backup.oawbak") },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("backup_export_button")
                        ) {
                            Text(
                                LocalAppStrings.current.backupExport,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        androidx.compose.material3.OutlinedButton(
                            onClick = { importLauncher.launch(arrayOf("*/*")) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("backup_import_button")
                        ) {
                            Text(
                                LocalAppStrings.current.backupImport,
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

    val exportUri = pendingExportUri
    val s = LocalSettingsStrings.current
    val appStrings = LocalAppStrings.current
    if (exportUri != null) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { pendingExportUri = null },
            title = { Text(s.backupEncryptTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = s.backupEncryptBody,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text(s.backupPasswordLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { pendingExportUri = null }) {
                    Text(appStrings.cancel)
                }
            },
            confirmButton = {
                androidx.compose.material3.Button(
                    onClick = {
                        onExportBackup(exportUri, password)
                        pendingExportUri = null
                    },
                    enabled = password.length >= 4
                ) {
                    Text(appStrings.save)
                }
            }
        )
    }

    val importUri = pendingImportUri
    if (importUri != null) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { pendingImportUri = null },
            title = { Text(s.backupRestoreTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = s.backupRestoreBody,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text(s.backupPasswordLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { pendingImportUri = null }) {
                    Text(appStrings.cancel)
                }
            },
            confirmButton = {
                androidx.compose.material3.Button(
                    onClick = {
                        onImportBackup(importUri, password)
                        pendingImportUri = null
                    },
                    enabled = password.isNotEmpty()
                ) {
                    Text(s.backupImportConfirm)
                }
            }
        )
    }
}

