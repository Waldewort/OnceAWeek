package com.example.network

import com.example.data.OnceAWeekRepository
import com.example.data.local.GroupEntity
import com.example.data.local.MemberRole
import com.example.data.local.extraStackItems
import com.example.notifications.ReminderNotifier
import com.example.security.CryptoUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class SyncSummary(
    val contactedPeers: Int,
    val reachablePeers: Int,
    val mergedPosts: Int,
    val errorMessage: String? = null
)

class LocalPeerSyncClient(
    private val repository: OnceAWeekRepository,
    private val notifier: ReminderNotifier? = null
) {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .writeTimeout(12, TimeUnit.SECONDS)
        .build()

    private val jsonType = "application/json; charset=utf-8".toMediaType()
    private val binaryType = "application/octet-stream".toMediaType()

    suspend fun sendJoinRequest(
        hostPort: String,
        groupId: String,
        inviteToken: String,
        myDeviceId: String,
        displayName: String,
        avatarEmoji: String,
        publicKeyBase64: String,
        myServerPort: Int
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val normalized = CryptoUtils.normalizeHostPort(hostPort)
            val bodyJson = JSONObject().apply {
                put("groupId", groupId)
                put("inviteToken", inviteToken)
                put("deviceId", myDeviceId)
                put("displayName", displayName)
                put("avatarEmoji", avatarEmoji)
                put("publicKeyBase64", publicKeyBase64)
                put("port", myServerPort)
            }.toString()

            val req = Request.Builder()
                .url("http://$normalized/api/v1/join-request")
                .post(bodyJson.toRequestBody(jsonType))
                .build()

            httpClient.newCall(req).execute().use { res ->
                val text = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    error("Peer antwortete mit Status ${res.code}")
                }
                val json = JSONObject(text)
                json.optString("verificationCode")
            }
        }
    }

    suspend fun pollJoinStatus(group: GroupEntity): Result<String> = withContext(Dispatchers.IO) {
        val me = repository.getProfileOnce() ?: return@withContext Result.failure(IllegalStateException("Kein Profil"))
        val endpoints = repository.getEndpointsOnce(group.id)
        if (endpoints.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("Noch keine Peer-Adresse hinterlegt"))
        }

        val bodyJson = JSONObject().apply {
            put("groupId", group.id)
            put("inviteToken", group.inviteToken)
            put("deviceId", me.deviceId)
        }.toString()

        var lastStatus = MemberRole.PENDING_APPROVAL
        for (ep in endpoints) {
            val attempt = runCatching {
                val req = Request.Builder()
                    .url("http://${ep.hostPort}/api/v1/join-status")
                    .post(bodyJson.toRequestBody(jsonType))
                    .build()
                httpClient.newCall(req).execute().use { res ->
                    if (!res.isSuccessful) return@use null
                    JSONObject(res.body?.string().orEmpty())
                }
            }.getOrNull() ?: continue

            repository.markEndpointReachable(ep, true)
            val status = attempt.optString("status", MemberRole.PENDING_APPROVAL)
            lastStatus = status
            if (status == MemberRole.ACTIVE) {
                val encryptedKey = attempt.optString("encryptedGroupKey")
                if (encryptedKey.isNotBlank()) {
                    val plainKey = String(
                        CryptoUtils.decryptWithPrivateKey(encryptedKey, me.privateKeyBase64),
                        Charsets.UTF_8
                    )
                    repository.finalizeJoinedGroup(
                        groupId = group.id,
                        groupName = attempt.optString("groupName", group.name),
                        description = attempt.optString("description"),
                        coverEmoji = attempt.optString("coverEmoji", "🎞️"),
                        decryptedGroupKeyBase64 = plainKey,
                        scheduleDaysCsv = attempt.optString("scheduleDaysCsv", "7"),
                        scheduleHour = attempt.optInt("scheduleHour", 19),
                        scheduleMinute = attempt.optInt("scheduleMinute", 0),
                        requireAllApprovals = attempt.optBoolean("requireAllApprovals", true),
                        myDeviceId = me.deviceId
                    )
                    return@withContext Result.success(MemberRole.ACTIVE)
                }
            }
        }
        Result.success(lastStatus)
    }

    suspend fun syncGroup(groupId: String, extraDiscoveredHosts: List<String> = emptyList()): SyncSummary =
        withContext(Dispatchers.IO) {
            val me = repository.getProfileOnce() ?: return@withContext SyncSummary(0, 0, 0, "Kein Profil")
            val group = repository.getGroupOnce(groupId) ?: return@withContext SyncSummary(0, 0, 0, "Gruppe fehlt")
            if (group.groupKeyBase64.isBlank()) {
                val joinRes = pollJoinStatus(group)
                return@withContext if (joinRes.getOrNull() == MemberRole.ACTIVE) {
                    syncGroup(groupId, extraDiscoveredHosts)
                } else {
                    SyncSummary(0, 0, 0, "Wartet noch auf Freigabe")
                }
            }

            val storedEndpoints = repository.getEndpointsOnce(groupId)
            val allHosts = (storedEndpoints.map { it.hostPort } + extraDiscoveredHosts)
                .map { CryptoUtils.normalizeHostPort(it) }
                .distinct()

            var reachable = 0
            var mergedPosts = 0

            for (host in allHosts) {
                val epEntity = storedEndpoints.firstOrNull { it.hostPort == host }
                val ok = runCatching {
                    val path = "/api/v1/sync/$groupId"
                    val getTs = System.currentTimeMillis()
                    val getSig = CryptoUtils.computeHmacHex("GET|$path|$getTs|${me.deviceId}", group.groupKeyBase64)
                    val getReq = Request.Builder()
                        .url("http://$host$path")
                        .addHeader("X-OAW-Device", me.deviceId)
                        .addHeader("X-OAW-Timestamp", getTs.toString())
                        .addHeader("X-OAW-Sig", getSig)
                        .get()
                        .build()

                    val remoteBytes = httpClient.newCall(getReq).execute().use { res ->
                        if (!res.isSuccessful) error("GET sync HTTP ${res.code}")
                        res.body?.bytes() ?: ByteArray(0)
                    }
                    val remoteJson = String(
                        CryptoUtils.decryptAesGcm(remoteBytes, group.groupKeyBase64),
                        Charsets.UTF_8
                    )
                    val remote = SyncJsonCodec.decodeGroupSnapshot(remoteJson)
                    remote.members.forEach { m ->
                        if (m.groupId == groupId && m.deviceId != me.deviceId) repository.upsertSyncedMember(m)
                    }
                    remote.votes.forEach { v -> if (v.groupId == groupId) repository.upsertSyncedVote(v) }
                    remote.albums.forEach { a -> if (a.groupId == groupId) repository.upsertSyncedAlbum(a) }
                    remote.posts.forEach { p ->
                        if (p.groupId == groupId) {
                            val isNew = repository.upsertSyncedPost(p)
                            if (isNew) mergedPosts++
                            // Download missing cover & stack media + thumbnails
                            ensureMediaDownloaded(host, group, me.deviceId, p.mediaType, p.mediaFileName, isThumb = false)
                            p.thumbFileName?.let { thumb ->
                                ensureMediaDownloaded(host, group, me.deviceId, p.mediaType, thumb, isThumb = true)
                            }
                            p.extraStackItems().forEach { item ->
                                ensureMediaDownloaded(host, group, me.deviceId, item.mediaType, item.fileName, isThumb = false)
                                item.thumbFileName?.let { thumb ->
                                    ensureMediaDownloaded(host, group, me.deviceId, item.mediaType, thumb, isThumb = true)
                                }
                            }
                            if (isNew && p.authorDeviceId != me.deviceId) {
                                val preview = p.thumbFileName?.let {
                                    runCatching { repository.mediaStorage.getThumbFile(it) }.getOrNull()
                                }?.takeIf { it.exists() }
                                    ?: runCatching { repository.mediaStorage.getMediaFile(p.mediaType, p.mediaFileName) }.getOrNull()
                                        ?.takeIf { it.exists() && p.mediaType == "IMAGE" }
                                notifier?.showNewMomentNotification(
                                    groupId = groupId,
                                    groupName = group.name,
                                    authorName = p.authorName,
                                    isVideo = p.mediaType == "VIDEO",
                                    caption = p.caption,
                                    postId = p.id,
                                    previewFile = preview
                                )
                            }
                        }
                    }
                    remote.comments.forEach { c ->
                        if (c.groupId == groupId) {
                            val isNew = repository.upsertSyncedComment(c)
                            if (isNew && c.authorDeviceId != me.deviceId) {
                                notifier?.showNewCommentNotification(
                                    groupId = groupId,
                                    groupName = group.name,
                                    authorName = c.authorName,
                                    text = c.text,
                                    commentId = c.id
                                )
                            }
                        }
                    }
                    remote.reactions.forEach { r -> if (r.groupId == groupId) repository.upsertSyncedReaction(r) }

                    // Push our snapshot back to peer
                    val localSnapshot = SyncJsonCodec.encodeGroupSnapshot(
                        members = repository.getMembersOnce(groupId),
                        votes = repository.getVotesOnce(groupId),
                        albums = repository.getAlbumsOnce(groupId),
                        posts = repository.getPostsOnce(groupId),
                        comments = repository.getCommentsOnce(groupId),
                        reactions = repository.getReactionsOnce(groupId)
                    )
                    val encryptedPush = CryptoUtils.encryptAesGcm(localSnapshot.toByteArray(Charsets.UTF_8), group.groupKeyBase64)
                    val postTs = System.currentTimeMillis()
                    val postSig = CryptoUtils.computeHmacHex("POST|$path|$postTs|${me.deviceId}", group.groupKeyBase64)
                    val pushReq = Request.Builder()
                        .url("http://$host$path")
                        .addHeader("X-OAW-Device", me.deviceId)
                        .addHeader("X-OAW-Timestamp", postTs.toString())
                        .addHeader("X-OAW-Sig", postSig)
                        .post(encryptedPush.toRequestBody(binaryType))
                        .build()
                    httpClient.newCall(pushReq).execute().close()

                    // Push local media files that remote might not have
                    val remoteHashes = remote.posts.map { it.contentSha256 }.toSet()
                    repository.getPostsOnce(groupId).filter { it.contentSha256 !in remoteHashes }.forEach { localPost ->
                        uploadMediaIfExists(host, group, me.deviceId, localPost.mediaType, localPost.mediaFileName, isThumb = false)
                        localPost.thumbFileName?.let { thumb ->
                            uploadMediaIfExists(host, group, me.deviceId, localPost.mediaType, thumb, isThumb = true)
                        }
                        localPost.extraStackItems().forEach { item ->
                            uploadMediaIfExists(host, group, me.deviceId, item.mediaType, item.fileName, isThumb = false)
                            item.thumbFileName?.let { thumb ->
                                uploadMediaIfExists(host, group, me.deviceId, item.mediaType, thumb, isThumb = true)
                            }
                        }
                    }
                }.isSuccess

                if (epEntity != null) repository.markEndpointReachable(epEntity, ok)
                if (ok) reachable++
            }

            if (reachable > 0) repository.updateGroupLastSynced(groupId)
            SyncSummary(contactedPeers = allHosts.size, reachablePeers = reachable, mergedPosts = mergedPosts)
        }

    private fun ensureMediaDownloaded(
        host: String,
        group: GroupEntity,
        myDeviceId: String,
        mediaType: String,
        fileName: String,
        isThumb: Boolean
    ) {
        val existing = repository.mediaStorage.resolveAnyMediaFile(fileName)
        if (existing != null && existing.exists()) return

        runCatching {
            val path = "/api/v1/media/${group.id}/$fileName"
            val ts = System.currentTimeMillis()
            val sig = CryptoUtils.computeHmacHex("GET|$path|$ts|$myDeviceId", group.groupKeyBase64)
            val req = Request.Builder()
                .url("http://$host$path")
                .addHeader("X-OAW-Device", myDeviceId)
                .addHeader("X-OAW-Timestamp", ts.toString())
                .addHeader("X-OAW-Sig", sig)
                .get()
                .build()
            httpClient.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return
                val enc = res.body?.bytes() ?: return
                val plain = CryptoUtils.decryptAesGcm(enc, group.groupKeyBase64)
                kotlinx.coroutines.runBlocking {
                    repository.mediaStorage.saveSyncedBytes(mediaType, fileName, plain, isThumbnail = isThumb)
                }
            }
        }
    }

    private fun uploadMediaIfExists(
        host: String,
        group: GroupEntity,
        myDeviceId: String,
        mediaType: String,
        fileName: String,
        isThumb: Boolean
    ) {
        val file = repository.mediaStorage.resolveAnyMediaFile(fileName) ?: return
        runCatching {
            val enc = CryptoUtils.encryptAesGcm(file.readBytes(), group.groupKeyBase64)
            val path = "/api/v1/media/${group.id}/$fileName"
            val ts = System.currentTimeMillis()
            val sig = CryptoUtils.computeHmacHex("POST|$path|$ts|$myDeviceId", group.groupKeyBase64)
            val req = Request.Builder()
                .url("http://$host$path")
                .addHeader("X-OAW-Device", myDeviceId)
                .addHeader("X-OAW-Timestamp", ts.toString())
                .addHeader("X-OAW-Sig", sig)
                .addHeader("X-OAW-Media-Type", mediaType)
                .addHeader("X-OAW-Thumb", if (isThumb) "1" else "0")
                .post(enc.toRequestBody(binaryType))
                .build()
            httpClient.newCall(req).execute().close()
        }
    }
}
