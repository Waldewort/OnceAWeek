package com.example.network

import com.example.data.OnceAWeekRepository
import com.example.data.local.MemberRole
import com.example.notifications.ReminderNotifier
import com.example.security.CryptoUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket

data class PeerServerState(
    val isRunning: Boolean = false,
    val port: Int = 8421,
    val lastError: String? = null
)

class LocalPeerHttpServer(
    private val repository: OnceAWeekRepository,
    private val notifier: ReminderNotifier
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null

    private val _state = MutableStateFlow(PeerServerState())
    val state: StateFlow<PeerServerState> = _state.asStateFlow()

    companion object {
        private const val MAX_HEADER_BYTES = 16 * 1024
        private const val MAX_JSON_BYTES = 4 * 1024 * 1024
        private const val MAX_MEDIA_BYTES = 64 * 1024 * 1024
        private const val MAX_CLOCK_SKEW_MS = 5 * 60 * 1000L
    }

    @Synchronized
    fun start(preferredPort: Int = 8421) {
        if (_state.value.isRunning && _state.value.port == preferredPort) return
        stop()
        acceptJob = scope.launch {
            var boundSocket: ServerSocket? = null
            var chosenPort = preferredPort
            for (attempt in 0..5) {
                val candidatePort = preferredPort + attempt
                try {
                    boundSocket = ServerSocket().apply {
                        reuseAddress = true
                        bind(InetSocketAddress("0.0.0.0", candidatePort), 24)
                    }
                    chosenPort = candidatePort
                    break
                } catch (_: Exception) {
                    boundSocket = null
                }
            }
            if (boundSocket == null) {
                _state.value = PeerServerState(isRunning = false, port = preferredPort, lastError = "Port nicht verfügbar")
                return@launch
            }
            serverSocket = boundSocket
            _state.value = PeerServerState(isRunning = true, port = chosenPort, lastError = null)

            while (isActive && !boundSocket.isClosed) {
                val client = try {
                    boundSocket.accept()
                } catch (_: Exception) {
                    break
                }
                launch {
                    client.use { socket ->
                        socket.soTimeout = 15_000
                        runCatching { handleClient(socket) }
                    }
                }
            }
            _state.value = _state.value.copy(isRunning = false)
        }
    }

    @Synchronized
    fun stop() {
        acceptJob?.cancel()
        acceptJob = null
        runCatching { serverSocket?.close() }
        serverSocket = null
        _state.value = _state.value.copy(isRunning = false)
    }

    private suspend fun handleClient(socket: Socket) {
        val input = BufferedInputStream(socket.getInputStream())
        val output = socket.getOutputStream()

        val headerBytes = readUntilHeaderEnd(input) ?: return
        val headerText = String(headerBytes, Charsets.ISO_8859_1)
        val lines = headerText.split("\r\n").filter { it.isNotEmpty() }
        if (lines.isEmpty()) return

        val requestLine = lines.first().split(" ")
        if (requestLine.size < 2) {
            writeJson(output, 400, JSONObject().put("error", "bad_request"))
            return
        }
        val method = requestLine[0].uppercase()
        val rawPath = requestLine[1].substringBefore("?")
        val headers = mutableMapOf<String, String>()
        for (i in 1 until lines.size) {
            val idx = lines[i].indexOf(':')
            if (idx > 0) {
                headers[lines[i].substring(0, idx).trim().lowercase()] =
                    lines[i].substring(idx + 1).trim()
            }
        }

        val contentLength = headers["content-length"]?.toIntOrNull() ?: 0
        val maxBody = if (rawPath.startsWith("/api/v1/media/")) MAX_MEDIA_BYTES else MAX_JSON_BYTES
        if (contentLength < 0 || contentLength > maxBody) {
            writeJson(output, 413, JSONObject().put("error", "payload_too_large"))
            return
        }

        val body = if (contentLength > 0) readExact(input, contentLength) else ByteArray(0)
        val remoteIp = socket.inetAddress?.hostAddress

        when {
            method == "GET" && rawPath == "/api/v1/health" -> {
                val me = repository.getProfileOnce()
                val now = System.currentTimeMillis()
                writeJson(
                    output,
                    200,
                    JSONObject().apply {
                        put("status", "ok")
                        put("app", "OnceAWeek")
                        put("platform", "android")
                        put("protocolVersion", SyncSchedule.PROTOCOL_VERSION)
                        put("syncIntervalMin", SyncSchedule.INTERVAL_MINUTES)
                        put("syncIntervalSec", 60)
                        put("syncMode", "every_minute")
                        put("syncSlots", SyncSchedule.slotsJsonArray())
                        put("nextSyncAt", SyncSchedule.nextSlotEpochMillis(now))
                        put("deviceName", me?.displayName ?: "Peer")
                        put("port", _state.value.port)
                    }
                )
            }

            method == "POST" && rawPath == "/api/v1/join-request" -> {
                handleJoinRequest(output, body, remoteIp)
            }

            method == "POST" && rawPath == "/api/v1/join-status" -> {
                handleJoinStatus(output, body)
            }

            method == "GET" && rawPath.startsWith("/api/v1/sync/") -> {
                val groupId = rawPath.removePrefix("/api/v1/sync/").substringBefore("/")
                handleSyncGet(output, groupId, headers)
            }

            method == "POST" && rawPath.startsWith("/api/v1/sync/") -> {
                val groupId = rawPath.removePrefix("/api/v1/sync/").substringBefore("/")
                handleSyncPost(output, groupId, headers, body)
            }

            method == "GET" && rawPath.startsWith("/api/v1/media/") -> {
                val parts = rawPath.removePrefix("/api/v1/media/").split("/", limit = 2)
                if (parts.size == 2) {
                    handleMediaGet(output, parts[0], parts[1], headers)
                } else {
                    writeJson(output, 400, JSONObject().put("error", "invalid_media_path"))
                }
            }

            method == "POST" && rawPath.startsWith("/api/v1/media/") -> {
                val parts = rawPath.removePrefix("/api/v1/media/").split("/", limit = 3)
                if (parts.size >= 2) {
                    handleMediaPost(output, parts[0], parts[1], headers, body)
                } else {
                    writeJson(output, 400, JSONObject().put("error", "invalid_media_path"))
                }
            }

            else -> {
                writeJson(output, 404, JSONObject().put("error", "not_found"))
            }
        }
    }

    private suspend fun handleJoinRequest(output: OutputStream, body: ByteArray, remoteIp: String?) {
        val json = runCatching { JSONObject(String(body, Charsets.UTF_8)) }.getOrNull()
        if (json == null) {
            writeJson(output, 400, JSONObject().put("error", "invalid_json"))
            return
        }
        val groupId = json.optString("groupId")
        val inviteToken = json.optString("inviteToken")
        val deviceId = json.optString("deviceId")
        val displayName = json.optString("displayName")
        val avatarEmoji = json.optString("avatarEmoji", "🙂")
        val publicKeyBase64 = json.optString("publicKeyBase64")
        val claimedPort = json.optInt("port", 8421)

        val group = repository.getGroupOnce(groupId)
        if (group == null || group.groupKeyBase64.isBlank()) {
            writeJson(output, 404, JSONObject().put("error", "group_not_found"))
            return
        }
        if (!CryptoUtils.constantTimeEquals(group.inviteToken, inviteToken)) {
            writeJson(output, 403, JSONObject().put("error", "invalid_invite_token"))
            return
        }
        if (deviceId.isBlank() || publicKeyBase64.isBlank()) {
            writeJson(output, 400, JSONObject().put("error", "missing_identity"))
            return
        }

        val endpoint = if (!remoteIp.isNullOrBlank()) "$remoteIp:$claimedPort" else null
        val member = repository.registerIncomingJoinRequest(
            groupId = groupId,
            requesterDeviceId = deviceId,
            displayName = displayName,
            avatarEmoji = avatarEmoji,
            publicKeyBase64 = publicKeyBase64,
            endpoint = endpoint
        )
        if (member != null && member.role == MemberRole.PENDING_APPROVAL) {
            notifier.showApprovalRequestNotification(group.name, member.displayName, member.verificationCode.orEmpty())
        }
        writeJson(
            output,
            200,
            JSONObject().apply {
                put("status", member?.role ?: MemberRole.PENDING_APPROVAL)
                put("verificationCode", member?.verificationCode ?: "")
                put("groupName", group.name)
            }
        )
    }

    private suspend fun handleJoinStatus(output: OutputStream, body: ByteArray) {
        val json = runCatching { JSONObject(String(body, Charsets.UTF_8)) }.getOrNull()
        if (json == null) {
            writeJson(output, 400, JSONObject().put("error", "invalid_json"))
            return
        }
        val groupId = json.optString("groupId")
        val inviteToken = json.optString("inviteToken")
        val deviceId = json.optString("deviceId")

        val group = repository.getGroupOnce(groupId)
        if (group == null || !CryptoUtils.constantTimeEquals(group.inviteToken, inviteToken)) {
            writeJson(output, 403, JSONObject().put("error", "forbidden"))
            return
        }
        val member = repository.getMembersOnce(groupId).firstOrNull { it.deviceId == deviceId }
        if (member == null) {
            writeJson(output, 404, JSONObject().put("error", "member_not_found"))
            return
        }
        val response = JSONObject().apply {
            put("status", member.role)
            put("groupName", group.name)
            put("description", group.description)
            put("coverEmoji", group.coverEmoji)
            put("scheduleDaysCsv", group.scheduleDaysCsv)
            put("scheduleHour", group.scheduleHour)
            put("scheduleMinute", group.scheduleMinute)
            put("requireAllApprovals", group.requireAllApprovals)
        }
        if (member.role == MemberRole.ACTIVE && member.publicKeyBase64.isNotBlank()) {
            val encryptedKey = CryptoUtils.encryptWithPublicKey(
                group.groupKeyBase64.toByteArray(Charsets.UTF_8),
                member.publicKeyBase64
            )
            response.put("encryptedGroupKey", encryptedKey)
        }
        writeJson(output, 200, response)
    }

    private suspend fun verifyAuthorizedMember(
        groupId: String,
        headers: Map<String, String>,
        method: String,
        path: String
    ): Pair<String, String>? {
        val deviceId = headers["x-oaw-device"] ?: return null
        val ts = headers["x-oaw-timestamp"]?.toLongOrNull() ?: return null
        val sig = headers["x-oaw-sig"] ?: return null
        if (kotlin.math.abs(System.currentTimeMillis() - ts) > MAX_CLOCK_SKEW_MS) return null

        val group = repository.getGroupOnce(groupId) ?: return null
        if (group.groupKeyBase64.isBlank()) return null
        val member = repository.getMembersOnce(groupId).firstOrNull { it.deviceId == deviceId }
        if (member == null || member.role != MemberRole.ACTIVE) return null

        val expected = CryptoUtils.computeHmacHex("$method|$path|$ts|$deviceId", group.groupKeyBase64)
        return if (CryptoUtils.constantTimeEquals(expected, sig)) {
            group.groupKeyBase64 to deviceId
        } else null
    }

    private suspend fun handleSyncGet(output: OutputStream, groupId: String, headers: Map<String, String>) {
        val auth = verifyAuthorizedMember(groupId, headers, "GET", "/api/v1/sync/$groupId")
        if (auth == null) {
            writeJson(output, 403, JSONObject().put("error", "unauthorized"))
            return
        }
        val (groupKey, _) = auth
        val json = SyncJsonCodec.encodeGroupSnapshot(
            members = repository.getMembersOnce(groupId),
            votes = repository.getVotesOnce(groupId),
            albums = repository.getAlbumsOnce(groupId),
            posts = repository.getPostsOnce(groupId),
            comments = repository.getCommentsOnce(groupId),
            reactions = repository.getReactionsOnce(groupId)
        )
        val encrypted = CryptoUtils.encryptAesGcm(json.toByteArray(Charsets.UTF_8), groupKey)
        writeBytes(output, 200, "application/octet-stream", encrypted)
    }

    private suspend fun handleSyncPost(
        output: OutputStream,
        groupId: String,
        headers: Map<String, String>,
        body: ByteArray
    ) {
        val auth = verifyAuthorizedMember(groupId, headers, "POST", "/api/v1/sync/$groupId")
        if (auth == null) {
            writeJson(output, 403, JSONObject().put("error", "unauthorized"))
            return
        }
        val (groupKey, _) = auth
        val decrypted = runCatching { CryptoUtils.decryptAesGcm(body, groupKey) }.getOrNull()
        if (decrypted == null) {
            writeJson(output, 400, JSONObject().put("error", "decrypt_failed"))
            return
        }
        val decoded = runCatching { SyncJsonCodec.decodeGroupSnapshot(String(decrypted, Charsets.UTF_8)) }.getOrNull()
        if (decoded == null) {
            writeJson(output, 400, JSONObject().put("error", "invalid_snapshot"))
            return
        }
        val me = repository.getProfileOnce()
        val group = repository.getGroupOnce(groupId)
        val groupName = group?.name ?: "Gruppe"
        decoded.members.forEach { m ->
            if (m.groupId == groupId && m.deviceId != me?.deviceId) {
                repository.upsertSyncedMember(m)
            }
        }
        decoded.votes.forEach { v -> if (v.groupId == groupId) repository.upsertSyncedVote(v) }
        decoded.albums.forEach { a -> if (a.groupId == groupId) repository.upsertSyncedAlbum(a) }
        decoded.posts.forEach { p ->
            if (p.groupId == groupId) {
                val isNew = repository.upsertSyncedPost(p)
                if (isNew && p.authorDeviceId != me?.deviceId) {
                    val previewFile = p.thumbFileName?.let {
                        runCatching { repository.mediaStorage.getThumbFile(it) }.getOrNull()
                    }?.takeIf { it.exists() }
                        ?: runCatching { repository.mediaStorage.getMediaFile(p.mediaType, p.mediaFileName) }.getOrNull()
                            ?.takeIf { it.exists() && p.mediaType == "IMAGE" }
                    notifier.showNewMomentNotification(
                        groupId = groupId,
                        groupName = groupName,
                        authorName = p.authorName,
                        isVideo = p.mediaType == "VIDEO",
                        caption = p.caption,
                        postId = p.id,
                        previewFile = previewFile
                    )
                }
            }
        }
        decoded.comments.forEach { c ->
            if (c.groupId == groupId) {
                val isNew = repository.upsertSyncedComment(c)
                if (isNew && c.authorDeviceId != me?.deviceId) {
                    notifier.showNewCommentNotification(
                        groupId = groupId,
                        groupName = groupName,
                        authorName = c.authorName,
                        text = c.text,
                        commentId = c.id
                    )
                }
            }
        }
        decoded.reactions.forEach { r -> if (r.groupId == groupId) repository.upsertSyncedReaction(r) }
        repository.updateGroupLastSynced(groupId)
        writeJson(output, 200, JSONObject().put("status", "merged"))
    }

    private suspend fun handleMediaGet(
        output: OutputStream,
        groupId: String,
        fileName: String,
        headers: Map<String, String>
    ) {
        val auth = verifyAuthorizedMember(groupId, headers, "GET", "/api/v1/media/$groupId/$fileName")
        if (auth == null) {
            writeJson(output, 403, JSONObject().put("error", "unauthorized"))
            return
        }
        val (groupKey, _) = auth
        val file = repository.mediaStorage.resolveAnyMediaFile(fileName)
        if (file == null) {
            writeJson(output, 404, JSONObject().put("error", "file_not_found"))
            return
        }
        val encrypted = CryptoUtils.encryptAesGcm(file.readBytes(), groupKey)
        writeBytes(output, 200, "application/octet-stream", encrypted)
    }

    private suspend fun handleMediaPost(
        output: OutputStream,
        groupId: String,
        fileName: String,
        headers: Map<String, String>,
        body: ByteArray
    ) {
        val auth = verifyAuthorizedMember(groupId, headers, "POST", "/api/v1/media/$groupId/$fileName")
        if (auth == null) {
            writeJson(output, 403, JSONObject().put("error", "unauthorized"))
            return
        }
        val (groupKey, _) = auth
        val mediaType = headers["x-oaw-media-type"] ?: "IMAGE"
        val isThumb = headers["x-oaw-thumb"] == "1"
        val plain = runCatching { CryptoUtils.decryptAesGcm(body, groupKey) }.getOrNull()
        if (plain == null) {
            writeJson(output, 400, JSONObject().put("error", "decrypt_failed"))
            return
        }
        repository.mediaStorage.saveSyncedBytes(mediaType, fileName, plain, isThumbnail = isThumb)

        // Update notification with the real image preview once received from another peer
        val me = repository.getProfileOnce()
        val matchingPost = repository.getPostsOnce(groupId).firstOrNull {
            it.mediaFileName == fileName || it.thumbFileName == fileName
        }
        if (matchingPost != null && matchingPost.authorDeviceId != me?.deviceId) {
            val shouldPreview = isThumb || (mediaType == "IMAGE" && matchingPost.thumbFileName.isNullOrBlank())
            if (shouldPreview) {
                val previewFile = if (isThumb) {
                    runCatching { repository.mediaStorage.getThumbFile(fileName) }.getOrNull()
                } else {
                    runCatching { repository.mediaStorage.getMediaFile(mediaType, fileName) }.getOrNull()
                }?.takeIf { it.exists() }
                val groupName = repository.getGroupOnce(groupId)?.name ?: "Gruppe"
                notifier.showNewMomentNotification(
                    groupId = groupId,
                    groupName = groupName,
                    authorName = matchingPost.authorName,
                    isVideo = matchingPost.mediaType == "VIDEO",
                    caption = matchingPost.caption,
                    postId = matchingPost.id,
                    previewFile = previewFile
                )
            }
        }
        writeJson(output, 200, JSONObject().put("status", "saved"))
    }

    private fun readUntilHeaderEnd(input: BufferedInputStream): ByteArray? {
        val buffer = ByteArrayOutputStream()
        var state = 0
        while (buffer.size() < MAX_HEADER_BYTES) {
            val b = input.read()
            if (b == -1) return null
            buffer.write(b)
            state = when {
                state == 0 && b == '\r'.code -> 1
                state == 1 && b == '\n'.code -> 2
                state == 2 && b == '\r'.code -> 3
                state == 3 && b == '\n'.code -> return buffer.toByteArray()
                b == '\r'.code -> 1
                else -> 0
            }
        }
        return null
    }

    private fun readExact(input: BufferedInputStream, length: Int): ByteArray {
        val out = ByteArray(length)
        var offset = 0
        while (offset < length) {
            val read = input.read(out, offset, length - offset)
            if (read == -1) break
            offset += read
        }
        return if (offset == length) out else out.copyOf(offset)
    }

    private fun writeJson(output: OutputStream, status: Int, json: JSONObject) {
        writeBytes(output, status, "application/json; charset=utf-8", json.toString().toByteArray(Charsets.UTF_8))
    }

    private fun writeBytes(output: OutputStream, status: Int, contentType: String, data: ByteArray) {
        val reason = when (status) {
            200 -> "OK"
            400 -> "Bad Request"
            403 -> "Forbidden"
            404 -> "Not Found"
            413 -> "Payload Too Large"
            else -> "Error"
        }
        val header = buildString {
            append("HTTP/1.1 $status $reason\r\n")
            append("Content-Type: $contentType\r\n")
            append("Content-Length: ${data.size}\r\n")
            append("Connection: close\r\n\r\n")
        }.toByteArray(Charsets.ISO_8859_1)
        output.write(header)
        output.write(data)
        output.flush()
    }
}
