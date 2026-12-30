package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.OnceAWeekApp
import com.example.data.BadgeCatalog
import com.example.data.DateScheduleUtils
import com.example.data.GlobalMemberStats
import com.example.data.MemoryBadgeDefinition
import com.example.data.local.AlbumEntity
import com.example.data.local.ApprovalVoteEntity
import com.example.data.local.CommentEntity
import com.example.data.local.GroupEntity
import com.example.data.local.GroupMemberEntity
import com.example.data.local.MemberRole
import com.example.data.local.MomentPostEntity
import com.example.data.local.PeerEndpointEntity
import com.example.data.local.ReactionEntity
import com.example.data.local.ReactionTarget
import com.example.data.local.UserProfileEntity
import com.example.network.BackgroundSyncWorker
import com.example.network.DiscoveredPeer
import com.example.network.LocalNetworkUtils
import com.example.network.PeerServerService
import com.example.network.PeerServerState
import com.example.network.SyncSchedule
import com.example.network.SyncSlotScheduler
import com.example.data.backup.BackupManager
import com.example.data.media.CollageExporter
import com.example.security.CryptoUtils
import kotlinx.coroutines.delay
import com.example.ui.theme.AppIconSwitcher
import com.example.ui.theme.AppThemeId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

sealed interface AppDestination {
    data object Loading : AppDestination
    data object Onboarding : AppDestination
    data object GroupHub : AppDestination
    data class GroupSpace(
        val groupId: String,
        val initialTab: Int = 0,
        val openSettingsInitially: Boolean = false,
        val openComposerInitially: Boolean = false
    ) : AppDestination
    data object ProfileStudio : AppDestination
}

data class GroupHubCardSummary(
    val group: GroupEntity,
    val memberCount: Int,
    val pendingApprovalCount: Int,
    val postCount: Int,
    val isDueToday: Boolean,
    val userPostedToday: Boolean,
    val latestPost: MomentPostEntity?
)

data class GroupWorkspaceState(
    val group: GroupEntity? = null,
    val members: List<GroupMemberEntity> = emptyList(),
    val votes: List<ApprovalVoteEntity> = emptyList(),
    val posts: List<MomentPostEntity> = emptyList(),
    val comments: List<CommentEntity> = emptyList(),
    val reactions: List<ReactionEntity> = emptyList(),
    val albums: List<AlbumEntity> = emptyList(),
    val endpoints: List<PeerEndpointEntity> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class OnceAWeekViewModel(application: Application) : AndroidViewModel(application) {
    private val app: OnceAWeekApp = application as OnceAWeekApp
    val repository = app.repository
    val mediaStorage = repository.mediaStorage

    private val _selectedGroupId = MutableStateFlow<String?>(null)
    private val _destination = MutableStateFlow<AppDestination>(AppDestination.Loading)
    val destination: StateFlow<AppDestination> = _destination.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    private val _pendingInviteCode = MutableStateFlow<String?>(null)
    val pendingInviteCode: StateFlow<String?> = _pendingInviteCode.asStateFlow()

    private val badgePrefs = application.getSharedPreferences("onceaweek_badge_prefs", Context.MODE_PRIVATE)
    private val _unlockQueue = MutableStateFlow<List<MemoryBadgeDefinition>>(emptyList())
    val unlockQueue: StateFlow<List<MemoryBadgeDefinition>> = _unlockQueue.asStateFlow()

    private val _recentUnlockedIds = MutableStateFlow<Set<String>>(emptySet())
    val recentUnlockedIds: StateFlow<Set<String>> = _recentUnlockedIds.asStateFlow()

    val serverState: StateFlow<PeerServerState> = app.peerServer.state
    val discoveredPeers: StateFlow<List<DiscoveredPeer>> = app.discoveryManager.discoveredPeers

    val profile: StateFlow<UserProfileEntity?> = repository.profile
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeTheme: StateFlow<AppThemeId> = profile.combine(MutableStateFlow(Unit)) { p, _ ->
        AppThemeId.fromId(p?.themeId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppThemeId.POLAROID)

    private val appPrefs = application.getSharedPreferences("onceaweek_prefs", Context.MODE_PRIVATE)
    private val _appLanguage = MutableStateFlow(
        com.example.ui.i18n.AppLanguage.fromCode(appPrefs.getString("app_language", "system"))
    )
    val appLanguage: StateFlow<com.example.ui.i18n.AppLanguage> = _appLanguage.asStateFlow()

    val allGroups: StateFlow<List<GroupEntity>> = repository.groups
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allMembers: StateFlow<List<GroupMemberEntity>> = repository.allMembers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allPosts: StateFlow<List<MomentPostEntity>> = repository.allPosts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allComments: StateFlow<List<CommentEntity>> = repository.allComments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allReactions: StateFlow<List<ReactionEntity>> = repository.allReactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allAlbums: StateFlow<List<AlbumEntity>> = repository.allAlbums
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val coreGlobalInputs = combine(
        repository.groups,
        repository.allMembers,
        repository.allPosts,
        repository.profile
    ) { groups, members, posts, me ->
        Quad(groups, members, posts, me)
    }

    private val socialGlobalInputs = combine(
        repository.allComments,
        repository.allReactions,
        repository.allAlbums
    ) { comments, reactions, albums ->
        Triple(comments, reactions, albums)
    }

    val myGlobalStats: StateFlow<GlobalMemberStats> = combine(
        coreGlobalInputs,
        socialGlobalInputs
    ) { core, social ->
        val me = core.fourth
        if (me == null) GlobalMemberStats()
        else BadgeCatalog.computeGlobalStatsForDevice(
            deviceId = me.deviceId,
            groups = core.first,
            allMembers = core.second,
            allPosts = core.third,
            allComments = social.first,
            allReactions = social.second,
            allAlbums = social.third,
            localProfile = me
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GlobalMemberStats())

    val myRhythmOverview: StateFlow<Pair<Int, Int>> = myGlobalStats.combine(MutableStateFlow(Unit)) { s, _ ->
        s.currentBestStreak to s.totalMoments
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0 to 0)

    val groupHubSummaries: StateFlow<List<GroupHubCardSummary>> = combine(
        repository.groups,
        repository.allMembers,
        repository.allPosts,
        repository.profile
    ) { groups, allMembers, allPosts, me ->
        val today = DateScheduleUtils.todayEpochDay()
        groups.map { group ->
            val gMembers = allMembers.filter { it.groupId == group.id }
            val gPosts = allPosts.filter { it.groupId == group.id }
            val postedToday = me != null && gPosts.any {
                it.authorDeviceId == me.deviceId && it.cycleDateEpochDay == today
            }
            GroupHubCardSummary(
                group = group,
                memberCount = gMembers.count { it.role == MemberRole.ACTIVE },
                pendingApprovalCount = gMembers.count { it.role == MemberRole.PENDING_APPROVAL && !it.isLocalSelf },
                postCount = gPosts.size,
                isDueToday = group.pendingJoinState == "JOINED" && DateScheduleUtils.isDueToday(group.scheduleDaysCsv),
                userPostedToday = postedToday,
                latestPost = gPosts.maxByOrNull { it.createdAt }
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val workspace: StateFlow<GroupWorkspaceState> = _selectedGroupId.flatMapLatest { groupId ->
        if (groupId == null) {
            flowOf(GroupWorkspaceState())
        } else {
            val partA = combine(
                repository.observeGroup(groupId),
                repository.observeMembers(groupId),
                repository.observeVotes(groupId),
                repository.observePosts(groupId)
            ) { group, members, votes, posts ->
                Quad(group, members, votes, posts)
            }
            val partB = combine(
                repository.observeComments(groupId),
                repository.observeReactions(groupId),
                repository.observeAlbums(groupId),
                repository.observeEndpoints(groupId)
            ) { comments, reactions, albums, endpoints ->
                Quad(comments, reactions, albums, endpoints)
            }
            combine(partA, partB) { a, b ->
                GroupWorkspaceState(
                    group = a.first,
                    members = a.second,
                    votes = a.third,
                    posts = a.fourth,
                    comments = b.first,
                    reactions = b.second,
                    albums = b.third,
                    endpoints = b.fourth
                )
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GroupWorkspaceState())

    private var initialGroupFromIntent: String? = null

    init {
        viewModelScope.launch {
            val existing = repository.getProfileOnce()
            runCatching { PeerServerService.stop(app) }
            if (existing != null) {
                if (!existing.syncServerEnabled) {
                    repository.updateServerSettings(true, existing.serverPort)
                }
                app.startLocalServer(existing.serverPort, existing.displayName)
                SyncSlotScheduler.scheduleNextSlot(app)
                BackgroundSyncWorker.schedule(app)
            }
            _destination.value = when {
                existing == null -> AppDestination.Onboarding
                initialGroupFromIntent != null && repository.getGroupOnce(initialGroupFromIntent!!) != null -> {
                    val gid = initialGroupFromIntent!!
                    _selectedGroupId.value = gid
                    AppDestination.GroupSpace(gid)
                }
                else -> AppDestination.GroupHub
            }
        }
        observeBadgeUnlocks()
        startEveryMinuteSyncTicker()
    }

    private fun startEveryMinuteSyncTicker() {
        viewModelScope.launch {
            while (true) {
                val now = System.currentTimeMillis()
                val nextSlot = SyncSchedule.nextSlotEpochMillis(now)
                val waitMs = (nextSlot - now).coerceAtLeast(1_500L)
                delay(waitMs)
                val me = repository.getProfileOnce() ?: continue
                app.startLocalServer(me.serverPort, me.displayName)
                val discoveredHosts = app.discoveryManager.discoveredPeers.value.map { it.hostPort }
                repository.getGroupsOnce()
                    .filter { !it.isArchived }
                    .forEach { group ->
                        val hasEndpoints = repository.getEndpointsOnce(group.id).isNotEmpty()
                        if (hasEndpoints || discoveredHosts.isNotEmpty()) {
                            runCatching { app.syncClient.syncGroup(group.id, discoveredHosts) }
                        }
                    }
            }
        }
    }

    private fun observeBadgeUnlocks() {
        viewModelScope.launch {
            var initialized = badgePrefs.getBoolean("baseline_initialized", false)
            val seenIds = badgePrefs.getStringSet("seen_unlocked_ids", emptySet()).orEmpty().toMutableSet()

            combine(coreGlobalInputs, socialGlobalInputs) { core, social ->
                core to social
            }.collect { (core, social) ->
                val me = core.fourth ?: return@collect
                val stats = BadgeCatalog.computeGlobalStatsForDevice(
                    deviceId = me.deviceId,
                    groups = core.first,
                    allMembers = core.second,
                    allPosts = core.third,
                    allComments = social.first,
                    allReactions = social.second,
                    allAlbums = social.third,
                    localProfile = me
                )
                val unlockedNow = BadgeCatalog.evaluateAll(stats)
                    .filter { it.isUnlocked }
                    .map { it.definition }
                val unlockedIdsNow = unlockedNow.map { it.id }.toSet()

                if (!initialized) {
                    initialized = true
                    seenIds.addAll(unlockedIdsNow)
                    badgePrefs.edit()
                        .putBoolean("baseline_initialized", true)
                        .putStringSet("seen_unlocked_ids", seenIds.toSet())
                        .apply()
                } else {
                    val fresh = unlockedNow
                        .filter { it.id !in seenIds }
                        .sortedWith(compareBy<MemoryBadgeDefinition> { it.rarity.sortOrder }.thenBy { it.target })
                    if (fresh.isNotEmpty()) {
                        seenIds.addAll(fresh.map { it.id })
                        badgePrefs.edit()
                            .putStringSet("seen_unlocked_ids", seenIds.toSet())
                            .apply()
                        _recentUnlockedIds.value = _recentUnlockedIds.value + fresh.map { it.id }
                        val currentQueue = _unlockQueue.value
                        val existingIds = currentQueue.map { it.id }.toSet()
                        _unlockQueue.value = currentQueue + fresh.filter { it.id !in existingIds }
                    }
                }
            }
        }
    }

    fun dismissCurrentBadgeUnlock() {
        val q = _unlockQueue.value
        if (q.isNotEmpty()) _unlockQueue.value = q.drop(1)
    }

    fun equipBadgeAndDismissUnlock(badgeId: String) {
        viewModelScope.launch {
            val me = repository.getProfileOnce()
            if (me != null) {
                val current = BadgeCatalog.parseSelectedBadgeIds(me.selectedBadgesCsv)
                if (badgeId !in current && current.size < BadgeCatalog.MAX_SHOWCASE_BADGES) {
                    repository.updateSelectedBadges(current + badgeId)
                    notify("Im Profil angezeigt.")
                } else if (badgeId !in current) {
                    // Replace oldest/first slot if full only when explicitly requested
                    repository.updateSelectedBadges(current.drop(1) + badgeId)
                    notify("Im Profil aktualisiert.")
                }
            }
            dismissCurrentBadgeUnlock()
        }
    }

    fun handleLaunchGroupIntent(groupId: String?, openComposer: Boolean = false) {
        if (groupId.isNullOrBlank()) return
        initialGroupFromIntent = groupId
        if (_destination.value is AppDestination.GroupHub || _destination.value is AppDestination.GroupSpace) {
            openGroup(groupId, openComposerInitially = openComposer)
        }
    }

    fun handleInviteIntent(rawUri: String?) {
        if (rawUri.isNullOrBlank()) return
        val extracted = CryptoUtils.extractFriendshipCode(rawUri) ?: return
        _pendingInviteCode.value = extracted
        if (_destination.value !is AppDestination.Onboarding && _destination.value !is AppDestination.Loading) {
            _selectedGroupId.value = null
            _destination.value = AppDestination.GroupHub
        }
    }

    fun clearPendingInviteCode() {
        _pendingInviteCode.value = null
    }

    fun openGroup(
        groupId: String,
        initialTab: Int = 0,
        openSettingsInitially: Boolean = false,
        openComposerInitially: Boolean = false
    ) {
        _selectedGroupId.value = groupId
        _destination.value = AppDestination.GroupSpace(groupId, initialTab, openSettingsInitially, openComposerInitially)
    }

    fun openProfileStudio() {
        _destination.value = AppDestination.ProfileStudio
    }

    fun navigateBackToHub() {
        _selectedGroupId.value = null
        _destination.value = AppDestination.GroupHub
    }

    fun notify(message: String) {
        _snackbarMessage.tryEmit(message)
    }

    // --- Profile & Theme ---
    fun saveProfile(
        displayName: String,
        bio: String,
        avatarEmoji: String,
        avatarUri: Uri?,
        isOnboarding: Boolean
    ) {
        if (displayName.isBlank()) {
            notify("Bitte einen Namen eingeben.")
            return
        }
        viewModelScope.launch {
            val p = repository.createOrUpdateProfile(displayName, bio, avatarEmoji, avatarUri)
            if (isOnboarding) {
                runCatching { PeerServerService.stop(app) }
                app.startLocalServer(p.serverPort)
                SyncSlotScheduler.scheduleNextSlot(app)
                BackgroundSyncWorker.schedule(app)
                _destination.value = AppDestination.GroupHub
                notify("Hallo ${p.displayName}!")
            } else {
                notify("Profil gespeichert.")
            }
        }
    }

    fun selectTheme(themeId: AppThemeId, updateLauncherIcon: Boolean = true) {
        viewModelScope.launch {
            repository.updateTheme(themeId.id)
            if (updateLauncherIcon) {
                runCatching { AppIconSwitcher.applyIconForTheme(app, themeId) }
            }
            notify("„${themeId.displayName}“ aktiviert.")
        }
    }

    fun selectLanguage(language: com.example.ui.i18n.AppLanguage) {
        appPrefs.edit().putString("app_language", language.code).apply()
        _appLanguage.value = language
        val resolved = com.example.ui.i18n.resolveEffectiveLanguage(language)
        runCatching { java.util.Locale.setDefault(resolved.toLocale()) }
        runCatching { app.notifier.createChannels() }
        val display = if (language == com.example.ui.i18n.AppLanguage.SYSTEM) {
            "${com.example.ui.i18n.appStringsFor(language).systemLanguage} (${resolved.nativeName})"
        } else {
            language.nativeName
        }
        notify("${com.example.ui.i18n.appStringsFor(language).languageLabel}: $display")
    }

    fun saveSelectedBadges(badgeIds: List<String>) {
        viewModelScope.launch {
            repository.updateSelectedBadges(badgeIds)
            notify("Abzeichen aktualisiert.")
        }
    }


    // --- Groups & Join ---
    fun createGroup(
        name: String,
        description: String,
        coverEmoji: String,
        scheduleDays: Set<Int>,
        scheduleHour: Int,
        scheduleMinute: Int,
        requireAllApprovals: Boolean,
        coverPhotoUri: Uri? = null,
        openImmediately: Boolean = true
    ) {
        if (name.isBlank()) {
            notify("Bitte einen Gruppennamen eingeben.")
            return
        }
        viewModelScope.launch {
            val group = repository.createGroup(
                name = name,
                description = description,
                coverEmoji = coverEmoji.ifBlank { "📷" },
                scheduleDays = scheduleDays,
                scheduleHour = scheduleHour,
                scheduleMinute = scheduleMinute,
                requireAllApprovals = requireAllApprovals,
                coverPhotoUri = coverPhotoUri
            )
            app.reminderScheduler.scheduleForGroup(group)
            notify("„${group.name}“ erstellt.")
            if (openImmediately) openGroup(group.id)
        }
    }

    fun updateGroupSettings(
        groupId: String,
        name: String,
        description: String,
        coverEmoji: String,
        scheduleDays: Set<Int>,
        scheduleHour: Int,
        scheduleMinute: Int,
        requireAllApprovals: Boolean,
        coverPhotoUri: Uri? = null,
        clearCoverPhoto: Boolean = false
    ) {
        viewModelScope.launch {
            val updated = repository.updateGroupScheduleAndSettings(
                groupId = groupId,
                name = name,
                description = description,
                coverEmoji = coverEmoji.ifBlank { "📷" },
                scheduleDays = scheduleDays,
                scheduleHour = scheduleHour,
                scheduleMinute = scheduleMinute,
                requireAllApprovals = requireAllApprovals,
                coverPhotoUri = coverPhotoUri,
                clearCoverPhoto = clearCoverPhoto
            )
            if (updated != null) {
                app.reminderScheduler.scheduleForGroup(updated)
                notify("Einstellungen gespeichert.")
            }
        }
    }

    fun togglePinGroup(groupId: String, currentlyPinned: Boolean) {
        viewModelScope.launch {
            repository.setGroupPinned(groupId, !currentlyPinned)
            notify(if (!currentlyPinned) "Gruppe angepinnt." else "Pin entfernt.")
        }
    }

    fun toggleArchiveGroup(groupId: String, currentlyArchived: Boolean) {
        viewModelScope.launch {
            repository.setGroupArchived(groupId, !currentlyArchived)
            notify(if (!currentlyArchived) "Gruppe archiviert." else "Gruppe wiederhergestellt.")
        }
    }

    fun updateGroupCoverPhoto(groupId: String, uri: Uri?) {
        viewModelScope.launch {
            repository.updateGroupCoverPhoto(groupId, uri)
            notify(if (uri != null) "Gruppenbild gespeichert." else "Gruppenbild entfernt.")
        }
    }

    fun sendTestReminder(group: GroupEntity) {
        app.notifier.showGroupReminderNotification(group.name, group.id)
        notify(com.example.ui.i18n.notificationStringsFor(_appLanguage.value).testReminderSent)
    }

    fun sendTestMomentNotification(group: GroupEntity) {
        app.notifier.showSampleIncomingMomentNotification(group.name, group.id)
        notify(com.example.ui.i18n.notificationStringsFor(_appLanguage.value).testMomentSent)
    }

    fun rotateInviteToken(groupId: String) {
        viewModelScope.launch {
            repository.rotateInviteToken(groupId)
            notify("Neuer Code erstellt.")
        }
    }

    fun buildCurrentFriendshipCode(group: GroupEntity): String {
        val ip = LocalNetworkUtils.getPrimaryLocalIp()
        val port = serverState.value.port
        val hostEndpoint = if (ip != null) "$ip:$port" else ""
        return repository.buildFriendshipCode(group, hostEndpoint)
    }

    fun joinWithFriendshipCode(rawCode: String, manualHostPort: String) {
        val payload = CryptoUtils.parseFriendshipCode(rawCode)
        if (payload == null) {
            notify("Code ungültig.")
            return
        }
        viewModelScope.launch {
            val me = repository.getProfileOnce() ?: return@launch
            val chosenHost = manualHostPort.trim().ifBlank { payload.hostEndpoint }
            val pendingGroup = repository.createPendingJoinGroup(payload, chosenHost, me)
            if (chosenHost.isNotBlank() && CryptoUtils.isValidHostPort(chosenHost)) {
                val res = app.syncClient.sendJoinRequest(
                    hostPort = chosenHost,
                    groupId = payload.groupId,
                    inviteToken = payload.inviteToken,
                    myDeviceId = me.deviceId,
                    displayName = me.displayName,
                    avatarEmoji = me.avatarEmoji,
                    publicKeyBase64 = me.publicKeyBase64,
                    myServerPort = serverState.value.port
                )
                if (res.isSuccess) {
                    notify("Anfrage gesendet · Code: ${pendingGroup.pendingVerificationCode}")
                } else {
                    notify("Vorgemerkt. Später erneut synchronisieren.")
                }
            } else {
                notify("Code übernommen.")
            }
            openGroup(pendingGroup.id, initialTab = 0, openSettingsInitially = true)
        }
    }

    fun castApprovalVote(groupId: String, targetDeviceId: String, approved: Boolean) {
        viewModelScope.launch {
            val me = repository.getProfileOnce() ?: return@launch
            val newRole = repository.castApprovalVote(groupId, targetDeviceId, me.deviceId, approved)
            val text = when (newRole) {
                MemberRole.ACTIVE -> "Mitglied freigegeben."
                MemberRole.REJECTED -> "Anfrage abgelehnt."
                else -> "Zustimmung gespeichert."
            }
            notify(text)
            syncGroup(groupId)
        }
    }

    fun addManualEndpoint(groupId: String, label: String, rawHostPort: String) {
        viewModelScope.launch {
            val res = repository.addManualEndpoint(groupId, label, rawHostPort)
            if (res.isSuccess) notify("Adresse gespeichert.")
            else notify(res.exceptionOrNull()?.message ?: "Ungültige Adresse.")
        }
    }

    fun addDiscoveredEndpoint(groupId: String, label: String, rawHostPort: String) {
        viewModelScope.launch {
            val res = repository.addDiscoveredEndpoint(groupId, label, rawHostPort)
            if (res.isSuccess) {
                notify("Gerät „$label“ verbunden.")
                syncGroup(groupId)
            }
        }
    }

    fun removeEndpoint(endpointId: String) {
        viewModelScope.launch {
            repository.removeEndpoint(endpointId)
            notify("Adresse entfernt.")
        }
    }

    fun syncGroup(groupId: String) {
        if (_isSyncing.value) return
        viewModelScope.launch {
            _isSyncing.value = true
            val discoveredHosts = app.discoveryManager.discoveredPeers.value.map { it.hostPort }
            val summary = app.syncClient.syncGroup(groupId, discoveredHosts)
            _isSyncing.value = false
            val msg = when {
                summary.errorMessage != null -> summary.errorMessage
                summary.contactedPeers == 0 -> "Noch keine Verbindung hinterlegt."
                summary.reachablePeers == 0 -> "Gerade niemand erreichbar."
                else -> "Aktualisiert (${summary.reachablePeers}/${summary.contactedPeers} erreichbar)."
            }
            notify(msg)
        }
    }

    fun exportEncryptedBackup(targetUri: Uri, password: String) {
        viewModelScope.launch {
            val res = BackupManager.exportEncryptedBackup(app, targetUri, password, app.database.dao(), mediaStorage)
            if (res.isSuccess) {
                val stats = res.getOrThrow()
                notify("Backup gespeichert (${stats.groups} Gruppen, ${stats.posts} Beiträge, ${stats.mediaFiles} Dateien).")
            } else {
                notify(res.exceptionOrNull()?.message ?: "Backup fehlgeschlagen.")
            }
        }
    }

    fun importEncryptedBackup(sourceUri: Uri, password: String) {
        viewModelScope.launch {
            val res = BackupManager.importEncryptedBackup(app, sourceUri, password, app.database.dao())
            if (res.isSuccess) {
                val stats = res.getOrThrow()
                val me = repository.getProfileOnce()
                if (me != null) {
                    app.startLocalServer(me.serverPort, me.displayName)
                    _destination.value = AppDestination.GroupHub
                }
                notify("Wiederhergestellt (${stats.groups} Gruppen, ${stats.posts} Beiträge).")
            } else {
                notify(res.exceptionOrNull()?.message ?: "Wiederherstellung fehlgeschlagen.")
            }
        }
    }

    fun shareGroupCollage(title: String, subtitle: String, posts: List<MomentPostEntity>) {
        viewModelScope.launch {
            notify("Erstelle Polaroid-Collage…")
            val res = CollageExporter.createAndShareCollage(app, title, subtitle, posts, mediaStorage)
            if (res.isFailure) {
                notify(res.exceptionOrNull()?.message ?: "Collage konnte nicht erstellt werden.")
            }
        }
    }

    fun leaveGroup(groupId: String) {
        viewModelScope.launch {
            app.reminderScheduler.cancelForGroup(groupId)
            repository.leaveGroup(groupId)
            navigateBackToHub()
            notify("Gruppe verlassen.")
        }
    }

    // --- Media Posts, Comments, Nested Replies, Reactions & Albums ---
    fun publishPostFromUri(
        groupId: String,
        uri: Uri,
        hintIsVideo: Boolean?,
        caption: String,
        albumId: String?,
        locationName: String? = null,
        latitude: Double? = null,
        longitude: Double? = null,
        countryCode: String? = null
    ) {
        viewModelScope.launch {
            runCatching {
                repository.addPostFromUri(groupId, uri, hintIsVideo, caption, albumId, locationName, latitude, longitude, countryCode)
            }.onSuccess {
                notify("Geteilt.")
                syncGroup(groupId)
            }.onFailure {
                notify("Konnte nicht geöffnet werden.")
            }
        }
    }

    fun publishMultiPhotoPostFromUris(
        groupId: String,
        uris: List<Uri>,
        caption: String,
        albumId: String?,
        locationName: String? = null,
        latitude: Double? = null,
        longitude: Double? = null,
        countryCode: String? = null
    ) {
        viewModelScope.launch {
            runCatching {
                repository.addMultiPhotoPostFromUris(groupId, uris, caption, albumId, locationName, latitude, longitude, countryCode)
            }.onSuccess {
                notify("Stapel mit ${uris.size} Fotos geteilt.")
                syncGroup(groupId)
            }.onFailure {
                notify("Fotos konnten nicht geöffnet werden.")
            }
        }
    }

    fun publishPostFromCameraFile(
        groupId: String,
        file: File,
        isVideo: Boolean,
        caption: String,
        albumId: String?,
        locationName: String? = null,
        latitude: Double? = null,
        longitude: Double? = null,
        countryCode: String? = null
    ) {
        viewModelScope.launch {
            runCatching {
                repository.addPostFromCameraFile(groupId, file, isVideo, caption, albumId, locationName, latitude, longitude, countryCode)
            }.onSuccess {
                notify("Geteilt.")
                syncGroup(groupId)
            }.onFailure {
                notify("Aufnahme fehlgeschlagen.")
            }
        }
    }

    fun deletePost(post: MomentPostEntity) {
        viewModelScope.launch {
            repository.deletePost(post)
            notify("Gelöscht.")
        }
    }

    fun assignPostToAlbum(postId: String, albumId: String?) {
        viewModelScope.launch {
            repository.assignPostToAlbum(postId, albumId)
            notify(if (albumId == null) "Entfernt." else "Zugeordnet.")
        }
    }

    fun updatePostLocation(
        postId: String,
        locationName: String?,
        latitude: Double?,
        longitude: Double?,
        countryCode: String? = null
    ) {
        viewModelScope.launch {
            repository.updatePostLocation(postId, locationName, latitude, longitude, countryCode)
            notify(if (locationName.isNullOrBlank()) "Ort entfernt." else "Ort gespeichert.")
        }
    }

    fun addComment(groupId: String, postId: String, text: String, parentCommentId: String? = null) {
        viewModelScope.launch {
            repository.addComment(groupId, postId, text, parentCommentId)
        }
    }

    fun togglePostReaction(groupId: String, postId: String, emoji: String) {
        viewModelScope.launch {
            repository.toggleReaction(groupId, ReactionTarget.POST, postId, emoji)
        }
    }

    fun toggleCommentReaction(groupId: String, commentId: String, emoji: String) {
        viewModelScope.launch {
            repository.toggleReaction(groupId, ReactionTarget.COMMENT, commentId, emoji)
        }
    }

    fun saveAlbum(
        groupId: String,
        existingId: String? = null,
        title: String,
        description: String,
        startDateEpochDay: Long?,
        endDateEpochDay: Long?
    ) {
        if (title.isBlank()) {
            notify("Bitte einen Titel eingeben.")
            return
        }
        viewModelScope.launch {
            repository.createOrUpdateAlbum(
                groupId = groupId,
                existingId = existingId,
                title = title,
                description = description,
                startDateEpochDay = startDateEpochDay,
                endDateEpochDay = endDateEpochDay
            )
            notify(if (existingId == null) "Album angelegt." else "Album gespeichert.")
        }
    }

    fun deleteAlbum(albumId: String) {
        viewModelScope.launch {
            repository.deleteAlbum(albumId)
            notify("Album gelöscht.")
        }
    }

    private data class Quad<A, B, C, D>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D
    )
}
