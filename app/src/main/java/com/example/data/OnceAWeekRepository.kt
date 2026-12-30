package com.example.data

import android.net.Uri
import com.example.data.local.AlbumEntity
import com.example.data.local.ApprovalVoteEntity
import com.example.data.local.CommentEntity
import com.example.data.local.GroupEntity
import com.example.data.local.GroupMemberEntity
import com.example.data.local.MediaKind
import com.example.data.local.MemberRole
import com.example.data.local.MomentPostEntity
import com.example.data.local.OnceAWeekDao
import com.example.data.local.PeerEndpointEntity
import com.example.data.local.ReactionEntity
import com.example.data.local.UserProfileEntity
import com.example.data.local.extraStackItems
import com.example.data.media.MediaStorageManager
import com.example.security.CryptoUtils
import com.example.security.FriendshipCodePayload
import kotlinx.coroutines.flow.Flow
import java.io.File

class OnceAWeekRepository(
    private val dao: OnceAWeekDao,
    val mediaStorage: MediaStorageManager
) {
    val profile: Flow<UserProfileEntity?> = dao.observeProfile()
    val groups: Flow<List<GroupEntity>> = dao.observeGroups()
    val allPosts: Flow<List<MomentPostEntity>> = dao.observeAllPosts()
    val allMembers: Flow<List<GroupMemberEntity>> = dao.observeAllMembers()
    val allComments: Flow<List<CommentEntity>> = dao.observeAllComments()
    val allReactions: Flow<List<ReactionEntity>> = dao.observeAllReactions()
    val allAlbums: Flow<List<AlbumEntity>> = dao.observeAllAlbums()

    fun observeGroup(groupId: String): Flow<GroupEntity?> = dao.observeGroup(groupId)
    fun observeMembers(groupId: String): Flow<List<GroupMemberEntity>> = dao.observeMembers(groupId)
    fun observeVotes(groupId: String): Flow<List<ApprovalVoteEntity>> = dao.observeApprovalVotes(groupId)
    fun observePosts(groupId: String): Flow<List<MomentPostEntity>> = dao.observePosts(groupId)
    fun observeComments(groupId: String): Flow<List<CommentEntity>> = dao.observeComments(groupId)
    fun observeReactions(groupId: String): Flow<List<ReactionEntity>> = dao.observeReactions(groupId)
    fun observeAlbums(groupId: String): Flow<List<AlbumEntity>> = dao.observeAlbums(groupId)
    fun observeEndpoints(groupId: String): Flow<List<PeerEndpointEntity>> = dao.observeEndpoints(groupId)

    suspend fun getProfileOnce(): UserProfileEntity? = dao.getProfileOnce()
    suspend fun getGroupsOnce(): List<GroupEntity> = dao.getGroupsOnce()
    suspend fun getGroupOnce(groupId: String): GroupEntity? = dao.getGroupOnce(groupId)
    suspend fun getMembersOnce(groupId: String): List<GroupMemberEntity> = dao.getMembersOnce(groupId)
    suspend fun getVotesOnce(groupId: String): List<ApprovalVoteEntity> = dao.getApprovalVotesOnce(groupId)
    suspend fun getPostsOnce(groupId: String): List<MomentPostEntity> = dao.getPostsOnce(groupId)
    suspend fun getCommentsOnce(groupId: String): List<CommentEntity> = dao.getCommentsOnce(groupId)
    suspend fun getReactionsOnce(groupId: String): List<ReactionEntity> = dao.getReactionsOnce(groupId)
    suspend fun getAlbumsOnce(groupId: String): List<AlbumEntity> = dao.getAlbumsOnce(groupId)
    suspend fun getEndpointsOnce(groupId: String): List<PeerEndpointEntity> = dao.getEndpointsOnce(groupId)

    suspend fun createOrUpdateProfile(
        displayName: String,
        bio: String,
        avatarEmoji: String,
        avatarUri: Uri? = null,
        themeId: String? = null
    ): UserProfileEntity {
        val existing = dao.getProfileOnce()
        val avatarFileName = if (avatarUri != null) {
            mediaStorage.saveAvatarFromUri(avatarUri)
        } else {
            existing?.avatarFileName
        }

        val profile = if (existing == null) {
            val (pub, priv) = CryptoUtils.generateRsaKeyPairBase64()
            UserProfileEntity(
                deviceId = CryptoUtils.generateDeviceId(),
                displayName = displayName.trim(),
                bio = bio.trim(),
                avatarEmoji = avatarEmoji,
                avatarFileName = avatarFileName,
                publicKeyBase64 = pub,
                privateKeyBase64 = priv,
                themeId = themeId ?: "POLAROID"
            )
        } else {
            existing.copy(
                displayName = displayName.trim(),
                bio = bio.trim(),
                avatarEmoji = avatarEmoji,
                avatarFileName = avatarFileName,
                themeId = themeId ?: existing.themeId
            )
        }
        dao.upsertProfile(profile)
        // Propagate updated displayName/emoji to self member rows
        dao.getGroupsOnce().forEach { group ->
            val selfMember = dao.getMemberOnce(group.id, profile.deviceId)
            if (selfMember != null) {
                dao.upsertMember(
                    selfMember.copy(
                        displayName = profile.displayName,
                        avatarEmoji = profile.avatarEmoji,
                        bio = profile.bio
                    )
                )
            }
        }
        return profile
    }

    suspend fun updateTheme(themeId: String) {
        val existing = dao.getProfileOnce() ?: return
        dao.upsertProfile(existing.copy(themeId = themeId))
    }

    suspend fun updateSelectedBadges(badgeIds: List<String>) {
        val existing = dao.getProfileOnce() ?: return
        val csv = BadgeCatalog.formatSelectedBadgeIds(badgeIds)
        dao.upsertProfile(existing.copy(selectedBadgesCsv = csv))
        refreshSelfGlobalStats(existing.copy(selectedBadgesCsv = csv))
    }

    suspend fun refreshSelfGlobalStats(profileOverride: UserProfileEntity? = null) {
        val me = profileOverride ?: dao.getProfileOnce() ?: return
        val groups = dao.getGroupsOnce()
        val members = groups.flatMap { dao.getMembersOnce(it.id) }
        val posts = groups.flatMap { dao.getPostsOnce(it.id) }
        val comments = groups.flatMap { dao.getCommentsOnce(it.id) }
        val reactions = groups.flatMap { dao.getReactionsOnce(it.id) }
        val albums = groups.flatMap { dao.getAlbumsOnce(it.id) }
        val stats = BadgeCatalog.computeGlobalStatsForDevice(
            deviceId = me.deviceId,
            groups = groups,
            allMembers = members,
            allPosts = posts,
            allComments = comments,
            allReactions = reactions,
            allAlbums = albums,
            localProfile = me
        )
        groups.forEach { group ->
            val selfMember = dao.getMemberOnce(group.id, me.deviceId)
            if (selfMember != null) {
                dao.upsertMember(
                    selfMember.copy(
                        displayName = me.displayName,
                        avatarEmoji = me.avatarEmoji,
                        bio = me.bio,
                        selectedBadgesCsv = me.selectedBadgesCsv,
                        globalBestStreak = maxOf(stats.currentBestStreak, stats.longestBestStreak),
                        globalMemoryPoints = stats.memoryPoints,
                        globalTotalMoments = stats.totalMoments,
                        globalGroupCount = stats.groupCount,
                        memberSinceEpochMillis = me.createdAt,
                        globalCountriesCount = stats.countriesCount,
                        globalContinentsCount = stats.continentsCount,
                        globalPlacesCount = stats.placesCount
                    )
                )
            }
        }
    }

    suspend fun updateServerSettings(enabled: Boolean, port: Int) {
        val existing = dao.getProfileOnce() ?: return
        dao.upsertProfile(existing.copy(syncServerEnabled = enabled, serverPort = port.coerceIn(1024, 65535)))
    }

    suspend fun createGroup(
        name: String,
        description: String,
        coverEmoji: String,
        scheduleDays: Set<Int>,
        scheduleHour: Int,
        scheduleMinute: Int,
        requireAllApprovals: Boolean,
        coverPhotoUri: Uri? = null
    ): GroupEntity {
        val me = dao.getProfileOnce() ?: error("Bitte erst ein Profil anlegen.")
        val groupId = CryptoUtils.generateShortId("grp")
        val coverFileName = coverPhotoUri?.let { mediaStorage.saveGroupCoverFromUri(it) }
        val group = GroupEntity(
            id = groupId,
            name = name.trim(),
            description = description.trim(),
            coverEmoji = coverEmoji,
            groupKeyBase64 = CryptoUtils.generateGroupKeyBase64(),
            inviteToken = CryptoUtils.generateToken(18),
            scheduleDaysCsv = DateScheduleUtils.formatScheduleDaysCsv(scheduleDays),
            scheduleHour = scheduleHour,
            scheduleMinute = scheduleMinute,
            requireAllApprovals = requireAllApprovals,
            pendingJoinState = "JOINED",
            coverPhotoFileName = coverFileName
        )
        dao.upsertGroup(group)
        dao.upsertMember(
            GroupMemberEntity(
                id = "${groupId}_${me.deviceId}",
                groupId = groupId,
                deviceId = me.deviceId,
                displayName = me.displayName,
                avatarEmoji = me.avatarEmoji,
                bio = me.bio,
                publicKeyBase64 = me.publicKeyBase64,
                role = MemberRole.ACTIVE,
                isLocalSelf = true,
                selectedBadgesCsv = me.selectedBadgesCsv,
                memberSinceEpochMillis = me.createdAt
            )
        )
        refreshSelfGlobalStats(me)
        return group
    }

    suspend fun updateGroupScheduleAndSettings(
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
    ): GroupEntity? {
        val existing = dao.getGroupOnce(groupId) ?: return null
        val newCover = when {
            clearCoverPhoto -> null
            coverPhotoUri != null -> mediaStorage.saveGroupCoverFromUri(coverPhotoUri)
            else -> existing.coverPhotoFileName
        }
        val updated = existing.copy(
            name = name.trim().ifBlank { existing.name },
            description = description.trim(),
            coverEmoji = coverEmoji,
            scheduleDaysCsv = DateScheduleUtils.formatScheduleDaysCsv(scheduleDays),
            scheduleHour = scheduleHour,
            scheduleMinute = scheduleMinute,
            requireAllApprovals = requireAllApprovals,
            coverPhotoFileName = newCover
        )
        dao.upsertGroup(updated)
        return updated
    }

    suspend fun setGroupPinned(groupId: String, pinned: Boolean) = dao.setGroupPinned(groupId, pinned)

    suspend fun setGroupArchived(groupId: String, archived: Boolean) = dao.setGroupArchived(groupId, archived)

    suspend fun updateGroupCoverPhoto(groupId: String, uri: Uri?) {
        val fileName = uri?.let { mediaStorage.saveGroupCoverFromUri(it) }
        dao.setGroupCoverPhoto(groupId, fileName)
    }

    suspend fun rotateInviteToken(groupId: String): GroupEntity? {
        val existing = dao.getGroupOnce(groupId) ?: return null
        val updated = existing.copy(inviteToken = CryptoUtils.generateToken(18))
        dao.upsertGroup(updated)
        return updated
    }

    fun buildFriendshipCode(group: GroupEntity, hostEndpoint: String): String =
        CryptoUtils.generateFriendshipCode(
            FriendshipCodePayload(
                groupId = group.id,
                groupName = group.name,
                inviteToken = group.inviteToken,
                hostEndpoint = hostEndpoint
            )
        )

    suspend fun createPendingJoinGroup(
        payload: FriendshipCodePayload,
        manualEndpoint: String?,
        myProfile: UserProfileEntity
    ): GroupEntity {
        val verificationCode = CryptoUtils.generateVerificationCode(
            payload.groupId,
            myProfile.deviceId,
            payload.inviteToken
        )
        val group = GroupEntity(
            id = payload.groupId,
            name = payload.groupName,
            description = "Wartet auf Freigabe durch die Gruppe",
            coverEmoji = "🔐",
            groupKeyBase64 = "",
            inviteToken = payload.inviteToken,
            pendingJoinState = "WAITING_APPROVAL",
            pendingVerificationCode = verificationCode
        )
        dao.upsertGroup(group)
        dao.upsertMember(
            GroupMemberEntity(
                id = "${group.id}_${myProfile.deviceId}",
                groupId = group.id,
                deviceId = myProfile.deviceId,
                displayName = myProfile.displayName,
                avatarEmoji = myProfile.avatarEmoji,
                bio = myProfile.bio,
                publicKeyBase64 = myProfile.publicKeyBase64,
                role = MemberRole.PENDING_APPROVAL,
                verificationCode = verificationCode,
                isLocalSelf = true
            )
        )
        val chosenEndpoint = manualEndpoint?.takeIf { it.isNotBlank() } ?: payload.hostEndpoint
        if (chosenEndpoint.isNotBlank() && CryptoUtils.isValidHostPort(chosenEndpoint)) {
            val normalized = CryptoUtils.normalizeHostPort(chosenEndpoint, myProfile.serverPort)
            dao.upsertEndpoint(
                PeerEndpointEntity(
                    id = "${group.id}_$normalized",
                    groupId = group.id,
                    label = "Einladungs-Peer",
                    hostPort = normalized,
                    source = "INVITE"
                )
            )
        }
        return group
    }

    suspend fun finalizeJoinedGroup(
        groupId: String,
        groupName: String,
        description: String,
        coverEmoji: String,
        decryptedGroupKeyBase64: String,
        scheduleDaysCsv: String,
        scheduleHour: Int,
        scheduleMinute: Int,
        requireAllApprovals: Boolean,
        myDeviceId: String
    ) {
        val existing = dao.getGroupOnce(groupId) ?: return
        dao.upsertGroup(
            existing.copy(
                name = groupName,
                description = description,
                coverEmoji = coverEmoji,
                groupKeyBase64 = decryptedGroupKeyBase64,
                scheduleDaysCsv = scheduleDaysCsv,
                scheduleHour = scheduleHour,
                scheduleMinute = scheduleMinute,
                requireAllApprovals = requireAllApprovals,
                pendingJoinState = "JOINED",
                pendingVerificationCode = null,
                lastSyncedAt = System.currentTimeMillis()
            )
        )
        val self = dao.getMemberOnce(groupId, myDeviceId)
        if (self != null) {
            dao.upsertMember(self.copy(role = MemberRole.ACTIVE, lastSeenAt = System.currentTimeMillis()))
        }
    }

    suspend fun registerIncomingJoinRequest(
        groupId: String,
        requesterDeviceId: String,
        displayName: String,
        avatarEmoji: String,
        publicKeyBase64: String,
        endpoint: String?
    ): GroupMemberEntity? {
        val group = dao.getGroupOnce(groupId) ?: return null
        val existing = dao.getMemberOnce(groupId, requesterDeviceId)
        if (existing?.role == MemberRole.ACTIVE) return existing

        val code = CryptoUtils.generateVerificationCode(groupId, requesterDeviceId, group.inviteToken)
        val member = GroupMemberEntity(
            id = "${groupId}_$requesterDeviceId",
            groupId = groupId,
            deviceId = requesterDeviceId,
            displayName = displayName.trim().ifBlank { "Neues Mitglied" },
            avatarEmoji = avatarEmoji.ifBlank { "🙂" },
            publicKeyBase64 = publicKeyBase64,
            role = MemberRole.PENDING_APPROVAL,
            verificationCode = code,
            lastEndpoint = endpoint,
            isLocalSelf = false,
            lastSeenAt = System.currentTimeMillis()
        )
        dao.upsertMember(member)
        if (!endpoint.isNullOrBlank() && CryptoUtils.isValidHostPort(endpoint)) {
            val normalized = CryptoUtils.normalizeHostPort(endpoint)
            dao.upsertEndpoint(
                PeerEndpointEntity(
                    id = "${groupId}_$normalized",
                    groupId = groupId,
                    label = member.displayName,
                    hostPort = normalized,
                    source = "JOIN",
                    lastReachableAt = System.currentTimeMillis(),
                    isReachable = true
                )
            )
        }
        return member
    }

    suspend fun castApprovalVote(
        groupId: String,
        targetDeviceId: String,
        voterDeviceId: String,
        approved: Boolean
    ): String {
        val group = dao.getGroupOnce(groupId) ?: return MemberRole.PENDING_APPROVAL
        val target = dao.getMemberOnce(groupId, targetDeviceId) ?: return MemberRole.PENDING_APPROVAL
        if (target.role == MemberRole.ACTIVE) return MemberRole.ACTIVE

        dao.upsertVote(
            ApprovalVoteEntity(
                id = "${groupId}_${targetDeviceId}_$voterDeviceId",
                groupId = groupId,
                targetDeviceId = targetDeviceId,
                voterDeviceId = voterDeviceId,
                approved = approved
            )
        )
        if (!approved) {
            dao.upsertMember(target.copy(role = MemberRole.REJECTED))
            return MemberRole.REJECTED
        }

        val activeMembers = dao.getMembersOnce(groupId).filter { it.role == MemberRole.ACTIVE }
        val votes = dao.getVotesForTarget(groupId, targetDeviceId).filter { it.approved }.map { it.voterDeviceId }.toSet()
        val quorumMet = if (group.requireAllApprovals) {
            activeMembers.all { it.deviceId in votes }
        } else {
            votes.isNotEmpty()
        }
        if (quorumMet) {
            dao.upsertMember(target.copy(role = MemberRole.ACTIVE, lastSeenAt = System.currentTimeMillis()))
            return MemberRole.ACTIVE
        }
        return MemberRole.PENDING_APPROVAL
    }

    suspend fun addManualEndpoint(groupId: String, label: String, rawHostPort: String): Result<PeerEndpointEntity> {
        if (!CryptoUtils.isValidHostPort(rawHostPort)) {
            return Result.failure(IllegalArgumentException("Bitte eine gültige IP oder IP:Port-Adresse eingeben."))
        }
        val normalized = CryptoUtils.normalizeHostPort(rawHostPort)
        val endpoint = PeerEndpointEntity(
            id = "${groupId}_$normalized",
            groupId = groupId,
            label = label.trim().ifBlank { normalized },
            hostPort = normalized,
            source = "MANUAL"
        )
        dao.upsertEndpoint(endpoint)
        return Result.success(endpoint)
    }

    suspend fun addDiscoveredEndpoint(groupId: String, label: String, rawHostPort: String): Result<PeerEndpointEntity> {
        if (!CryptoUtils.isValidHostPort(rawHostPort)) {
            return Result.failure(IllegalArgumentException("Ungültige Adresse"))
        }
        val normalized = CryptoUtils.normalizeHostPort(rawHostPort)
        val endpoint = PeerEndpointEntity(
            id = "${groupId}_$normalized",
            groupId = groupId,
            label = label.trim().ifBlank { normalized },
            hostPort = normalized,
            source = "NSD",
            lastReachableAt = System.currentTimeMillis(),
            isReachable = true
        )
        dao.upsertEndpoint(endpoint)
        return Result.success(endpoint)
    }

    suspend fun removeEndpoint(endpointId: String) = dao.deleteEndpoint(endpointId)

    suspend fun markEndpointReachable(endpoint: PeerEndpointEntity, reachable: Boolean) {
        dao.upsertEndpoint(
            endpoint.copy(
                isReachable = reachable,
                lastReachableAt = if (reachable) System.currentTimeMillis() else endpoint.lastReachableAt
            )
        )
    }

    suspend fun updateGroupLastSynced(groupId: String) {
        val group = dao.getGroupOnce(groupId) ?: return
        dao.upsertGroup(group.copy(lastSyncedAt = System.currentTimeMillis()))
    }

    suspend fun addPostFromUri(
        groupId: String,
        uri: Uri,
        hintIsVideo: Boolean?,
        caption: String,
        albumId: String?,
        locationName: String? = null,
        latitude: Double? = null,
        longitude: Double? = null,
        countryCode: String? = null
    ): MomentPostEntity {
        val me = dao.getProfileOnce() ?: error("Kein Profil gefunden.")
        val imported = mediaStorage.importMediaFromUri(uri, hintIsVideo)
        val now = System.currentTimeMillis()
        val post = MomentPostEntity(
            id = CryptoUtils.generateShortId("post"),
            groupId = groupId,
            authorDeviceId = me.deviceId,
            authorName = me.displayName,
            authorEmoji = me.avatarEmoji,
            mediaType = imported.mediaType,
            mediaFileName = imported.mediaFileName,
            thumbFileName = imported.thumbFileName,
            caption = caption.trim(),
            albumId = albumId,
            cycleDateEpochDay = DateScheduleUtils.epochDayFromMillis(now),
            createdAt = now,
            contentSha256 = imported.sha256,
            durationMs = imported.durationMs,
            locationName = locationName?.trim()?.ifBlank { null },
            latitude = latitude,
            longitude = longitude,
            countryCode = countryCode?.trim()?.uppercase()?.takeIf { it.length == 2 }
        )
        dao.upsertPost(post)
        refreshSelfGlobalStats(me)
        return post
    }

    suspend fun addPostFromCameraFile(
        groupId: String,
        file: File,
        isVideo: Boolean,
        caption: String,
        albumId: String?,
        locationName: String? = null,
        latitude: Double? = null,
        longitude: Double? = null,
        countryCode: String? = null
    ): MomentPostEntity {
        val me = dao.getProfileOnce() ?: error("Kein Profil gefunden.")
        val imported = mediaStorage.importMediaFromFile(file, isVideo)
        val now = System.currentTimeMillis()
        val post = MomentPostEntity(
            id = CryptoUtils.generateShortId("post"),
            groupId = groupId,
            authorDeviceId = me.deviceId,
            authorName = me.displayName,
            authorEmoji = me.avatarEmoji,
            mediaType = imported.mediaType,
            mediaFileName = imported.mediaFileName,
            thumbFileName = imported.thumbFileName,
            caption = caption.trim(),
            albumId = albumId,
            cycleDateEpochDay = DateScheduleUtils.epochDayFromMillis(now),
            createdAt = now,
            contentSha256 = imported.sha256,
            durationMs = imported.durationMs,
            locationName = locationName?.trim()?.ifBlank { null },
            latitude = latitude,
            longitude = longitude,
            countryCode = countryCode?.trim()?.uppercase()?.takeIf { it.length == 2 }
        )
        dao.upsertPost(post)
        refreshSelfGlobalStats(me)
        return post
    }

    suspend fun addMultiPhotoPostFromUris(
        groupId: String,
        uris: List<Uri>,
        caption: String,
        albumId: String?,
        locationName: String? = null,
        latitude: Double? = null,
        longitude: Double? = null,
        countryCode: String? = null
    ): MomentPostEntity {
        require(uris.isNotEmpty()) { "Mindestens ein Foto auswählen." }
        val me = dao.getProfileOnce() ?: error("Kein Profil gefunden.")
        val importedList = uris.take(8).map { uri ->
            mediaStorage.importMediaFromUri(uri, hintIsVideo = false)
        }
        val cover = importedList.first()
        val extraArr = org.json.JSONArray()
        importedList.drop(1).forEach { item ->
            extraArr.put(
                org.json.JSONObject().apply {
                    put("type", item.mediaType)
                    put("file", item.mediaFileName)
                    put("thumb", item.thumbFileName ?: "")
                }
            )
        }
        val combinedHash = CryptoUtils.sha256Hex(
            importedList.joinToString("|") { it.sha256 }.toByteArray(Charsets.UTF_8)
        )
        val now = System.currentTimeMillis()
        val post = MomentPostEntity(
            id = CryptoUtils.generateShortId("post"),
            groupId = groupId,
            authorDeviceId = me.deviceId,
            authorName = me.displayName,
            authorEmoji = me.avatarEmoji,
            mediaType = cover.mediaType,
            mediaFileName = cover.mediaFileName,
            thumbFileName = cover.thumbFileName,
            caption = caption.trim(),
            albumId = albumId,
            cycleDateEpochDay = DateScheduleUtils.epochDayFromMillis(now),
            createdAt = now,
            contentSha256 = combinedHash,
            durationMs = 0L,
            locationName = locationName?.trim()?.ifBlank { null },
            latitude = latitude,
            longitude = longitude,
            countryCode = countryCode?.trim()?.uppercase()?.takeIf { it.length == 2 },
            extraMediaJson = extraArr.toString()
        )
        dao.upsertPost(post)
        refreshSelfGlobalStats(me)
        return post
    }

    suspend fun deletePost(post: MomentPostEntity) {
        dao.deleteCommentsForPost(post.id)
        dao.deletePost(post.id)
        mediaStorage.deletePostFiles(post.mediaType, post.mediaFileName, post.thumbFileName)
        post.extraStackItems().forEach { extra ->
            mediaStorage.deletePostFiles(extra.mediaType, extra.fileName, extra.thumbFileName)
        }
    }

    suspend fun assignPostToAlbum(postId: String, albumId: String?) {
        dao.updatePostAlbum(postId, albumId)
    }

    suspend fun updatePostLocation(
        postId: String,
        locationName: String?,
        latitude: Double?,
        longitude: Double?,
        countryCode: String? = null
    ) {
        val cleanCc = countryCode?.trim()?.uppercase()?.takeIf { it.length == 2 }
        dao.updatePostLocation(postId, locationName?.trim()?.ifBlank { null }, latitude, longitude, cleanCc)
        refreshSelfGlobalStats()
    }

    suspend fun addComment(
        groupId: String,
        postId: String,
        text: String,
        parentCommentId: String? = null
    ): CommentEntity? {
        val clean = text.trim()
        if (clean.isBlank()) return null
        val me = dao.getProfileOnce() ?: return null
        val comment = CommentEntity(
            id = CryptoUtils.generateShortId("cmt"),
            groupId = groupId,
            postId = postId,
            parentCommentId = parentCommentId,
            authorDeviceId = me.deviceId,
            authorName = me.displayName,
            authorEmoji = me.avatarEmoji,
            text = clean
        )
        dao.upsertComment(comment)
        return comment
    }

    suspend fun toggleReaction(
        groupId: String,
        targetType: String,
        targetId: String,
        emoji: String
    ) {
        val me = dao.getProfileOnce() ?: return
        val existing = dao.findReaction(targetType, targetId, me.deviceId, emoji)
        if (existing != null) {
            dao.deleteReaction(existing.id)
        } else {
            dao.upsertReaction(
                ReactionEntity(
                    id = CryptoUtils.generateShortId("rx"),
                    groupId = groupId,
                    targetType = targetType,
                    targetId = targetId,
                    authorDeviceId = me.deviceId,
                    authorName = me.displayName,
                    emoji = emoji
                )
            )
        }
    }

    suspend fun createOrUpdateAlbum(
        groupId: String,
        existingId: String? = null,
        title: String,
        description: String,
        startDateEpochDay: Long?,
        endDateEpochDay: Long?
    ): AlbumEntity {
        val me = dao.getProfileOnce() ?: error("Kein Profil gefunden.")
        val now = System.currentTimeMillis()
        val album = AlbumEntity(
            id = existingId ?: CryptoUtils.generateShortId("alb"),
            groupId = groupId,
            title = title.trim(),
            description = description.trim(),
            startDateEpochDay = startDateEpochDay,
            endDateEpochDay = endDateEpochDay,
            createdByDeviceId = me.deviceId,
            createdAt = now,
            updatedAt = now
        )
        dao.upsertAlbum(album)
        return album
    }

    suspend fun deleteAlbum(albumId: String) {
        dao.clearAlbumFromPosts(albumId)
        dao.deleteAlbum(albumId)
    }

    suspend fun leaveGroup(groupId: String) {
        val posts = dao.getPostsOnce(groupId)
        posts.forEach { post ->
            mediaStorage.deletePostFiles(post.mediaType, post.mediaFileName, post.thumbFileName)
            post.extraStackItems().forEach { extra ->
                mediaStorage.deletePostFiles(extra.mediaType, extra.fileName, extra.thumbFileName)
            }
        }
        dao.deleteReactionsForGroup(groupId)
        dao.deleteCommentsForGroup(groupId)
        dao.deletePostsForGroup(groupId)
        dao.deleteAlbumsForGroup(groupId)
        dao.deleteVotesForGroup(groupId)
        dao.deleteMembersForGroup(groupId)
        dao.deleteEndpointsForGroup(groupId)
        dao.deleteGroup(groupId)
    }

    // --- Remote Sync Upserts ---
    suspend fun upsertSyncedMember(member: GroupMemberEntity) = dao.upsertMember(member)
    suspend fun upsertSyncedVote(vote: ApprovalVoteEntity) = dao.upsertVote(vote)
    suspend fun upsertSyncedAlbum(album: AlbumEntity) = dao.upsertAlbum(album)
    suspend fun upsertSyncedPost(post: MomentPostEntity): Boolean {
        if (dao.findPostByHash(post.groupId, post.contentSha256) == null) {
            dao.upsertPost(post)
            return true
        }
        return false
    }
    suspend fun upsertSyncedComment(comment: CommentEntity): Boolean {
        val existed = dao.getCommentsOnce(comment.groupId).any { it.id == comment.id }
        dao.upsertComment(comment)
        return !existed
    }
    suspend fun upsertSyncedReaction(reaction: ReactionEntity) = dao.upsertReaction(reaction)
}
