package com.example.data.backup

import android.content.Context
import android.net.Uri
import com.example.data.local.AlbumEntity
import com.example.data.local.ApprovalVoteEntity
import com.example.data.local.CommentEntity
import com.example.data.local.GroupEntity
import com.example.data.local.GroupMemberEntity
import com.example.data.local.MomentPostEntity
import com.example.data.local.OnceAWeekDao
import com.example.data.local.PeerEndpointEntity
import com.example.data.local.ReactionEntity
import com.example.data.local.UserProfileEntity
import com.example.data.media.MediaStorageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.SecureRandom
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

data class BackupStats(
    val groups: Int,
    val posts: Int,
    val mediaFiles: Int
)

/**
 * Password-protected AES-256-GCM encrypted local backup (.oawbak).
 * Format: MAGIC(6) + VERSION(1) + SALT(16) + IV(12) + AES_GCM_CIPHERTEXT(ZIP of database.json + media files)
 * Strictly serverless: exported and imported via Android Storage Access Framework (zero broad permissions).
 */
object BackupManager {
    private val MAGIC = byteArrayOf('O'.code.toByte(), 'A'.code.toByte(), 'W'.code.toByte(), 'B'.code.toByte(), 'A'.code.toByte(), 'K'.code.toByte())
    private const val FORMAT_VERSION: Byte = 1
    private const val SALT_LEN = 16
    private const val IV_LEN = 12
    private const val PBKDF2_ITERATIONS = 100_000

    private fun deriveKey(password: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password.toCharArray(), salt, PBKDF2_ITERATIONS, 256)
        val keyBytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        return SecretKeySpec(keyBytes, "AES")
    }

    suspend fun exportEncryptedBackup(
        context: Context,
        targetUri: Uri,
        password: String,
        dao: OnceAWeekDao,
        mediaStorage: MediaStorageManager
    ): Result<BackupStats> = withContext(Dispatchers.IO) {
        runCatching {
            require(password.length >= 4) { "Passwort muss mindestens 4 Zeichen haben." }

            val profile = dao.getProfileOnce()
            val groups = dao.getGroupsOnce()
            val allMembers = mutableListOf<GroupMemberEntity>()
            val allVotes = mutableListOf<ApprovalVoteEntity>()
            val allAlbums = mutableListOf<AlbumEntity>()
            val allPosts = mutableListOf<MomentPostEntity>()
            val allComments = mutableListOf<CommentEntity>()
            val allReactions = mutableListOf<ReactionEntity>()
            val allEndpoints = mutableListOf<PeerEndpointEntity>()

            groups.forEach { g ->
                allMembers += dao.getMembersOnce(g.id)
                allVotes += dao.getApprovalVotesOnce(g.id)
                allAlbums += dao.getAlbumsOnce(g.id)
                allPosts += dao.getPostsOnce(g.id)
                allComments += dao.getCommentsOnce(g.id)
                allReactions += dao.getReactionsOnce(g.id)
                allEndpoints += dao.getEndpointsOnce(g.id)
            }

            val rootJson = JSONObject().apply {
                put("backupVersion", 1)
                put("exportedAt", System.currentTimeMillis())
                if (profile != null) {
                    put("profile", JSONObject().apply {
                        put("id", profile.id)
                        put("deviceId", profile.deviceId)
                        put("displayName", profile.displayName)
                        put("bio", profile.bio)
                        put("avatarEmoji", profile.avatarEmoji)
                        put("avatarFileName", profile.avatarFileName ?: "")
                        put("publicKeyBase64", profile.publicKeyBase64)
                        put("privateKeyBase64", profile.privateKeyBase64)
                        put("themeId", profile.themeId)
                        put("serverPort", profile.serverPort)
                        put("createdAt", profile.createdAt)
                        put("selectedBadgesCsv", profile.selectedBadgesCsv)
                    })
                }
                put("groups", JSONArray().apply {
                    groups.forEach { g ->
                        put(JSONObject().apply {
                            put("id", g.id)
                            put("name", g.name)
                            put("description", g.description)
                            put("coverEmoji", g.coverEmoji)
                            put("groupKeyBase64", g.groupKeyBase64)
                            put("inviteToken", g.inviteToken)
                            put("scheduleDaysCsv", g.scheduleDaysCsv)
                            put("scheduleHour", g.scheduleHour)
                            put("scheduleMinute", g.scheduleMinute)
                            put("requireAllApprovals", g.requireAllApprovals)
                            put("pendingJoinState", g.pendingJoinState)
                            put("pendingVerificationCode", g.pendingVerificationCode ?: "")
                            put("createdAt", g.createdAt)
                            put("lastSyncedAt", g.lastSyncedAt)
                            put("coverPhotoFileName", g.coverPhotoFileName ?: "")
                            put("isPinned", g.isPinned)
                            put("isArchived", g.isArchived)
                        })
                    }
                })
                put("members", JSONArray().apply {
                    allMembers.forEach { m ->
                        put(JSONObject().apply {
                            put("id", m.id); put("groupId", m.groupId); put("deviceId", m.deviceId)
                            put("displayName", m.displayName); put("avatarEmoji", m.avatarEmoji)
                            put("bio", m.bio); put("publicKeyBase64", m.publicKeyBase64)
                            put("role", m.role); put("verificationCode", m.verificationCode ?: "")
                            put("lastEndpoint", m.lastEndpoint ?: ""); put("isLocalSelf", m.isLocalSelf)
                            put("joinedAt", m.joinedAt); put("lastSeenAt", m.lastSeenAt)
                            put("selectedBadgesCsv", m.selectedBadgesCsv)
                            put("globalBestStreak", m.globalBestStreak)
                            put("globalMemoryPoints", m.globalMemoryPoints)
                            put("globalTotalMoments", m.globalTotalMoments)
                            put("globalGroupCount", m.globalGroupCount)
                            put("memberSinceEpochMillis", m.memberSinceEpochMillis)
                            put("globalCountriesCount", m.globalCountriesCount)
                            put("globalContinentsCount", m.globalContinentsCount)
                            put("globalPlacesCount", m.globalPlacesCount)
                        })
                    }
                })
                put("votes", JSONArray().apply {
                    allVotes.forEach { v ->
                        put(JSONObject().apply {
                            put("id", v.id); put("groupId", v.groupId)
                            put("targetDeviceId", v.targetDeviceId); put("voterDeviceId", v.voterDeviceId)
                            put("approved", v.approved); put("timestamp", v.timestamp)
                        })
                    }
                })
                put("albums", JSONArray().apply {
                    allAlbums.forEach { a ->
                        put(JSONObject().apply {
                            put("id", a.id); put("groupId", a.groupId); put("title", a.title)
                            put("description", a.description)
                            put("startDateEpochDay", a.startDateEpochDay ?: -1L)
                            put("endDateEpochDay", a.endDateEpochDay ?: -1L)
                            put("createdByDeviceId", a.createdByDeviceId)
                            put("createdAt", a.createdAt); put("updatedAt", a.updatedAt)
                        })
                    }
                })
                put("posts", JSONArray().apply {
                    allPosts.forEach { p ->
                        put(JSONObject().apply {
                            put("id", p.id); put("groupId", p.groupId)
                            put("authorDeviceId", p.authorDeviceId); put("authorName", p.authorName)
                            put("authorEmoji", p.authorEmoji); put("mediaType", p.mediaType)
                            put("mediaFileName", p.mediaFileName); put("thumbFileName", p.thumbFileName ?: "")
                            put("caption", p.caption); put("albumId", p.albumId ?: "")
                            put("cycleDateEpochDay", p.cycleDateEpochDay); put("createdAt", p.createdAt)
                            put("contentSha256", p.contentSha256); put("durationMs", p.durationMs)
                            put("locationName", p.locationName ?: "")
                            if (p.latitude != null) put("latitude", p.latitude)
                            if (p.longitude != null) put("longitude", p.longitude)
                            put("countryCode", p.countryCode ?: "")
                            put("extraMediaJson", p.extraMediaJson)
                        })
                    }
                })
                put("comments", JSONArray().apply {
                    allComments.forEach { c ->
                        put(JSONObject().apply {
                            put("id", c.id); put("groupId", c.groupId); put("postId", c.postId)
                            put("parentCommentId", c.parentCommentId ?: "")
                            put("authorDeviceId", c.authorDeviceId); put("authorName", c.authorName)
                            put("authorEmoji", c.authorEmoji); put("text", c.text)
                            put("createdAt", c.createdAt)
                        })
                    }
                })
                put("reactions", JSONArray().apply {
                    allReactions.forEach { r ->
                        put(JSONObject().apply {
                            put("id", r.id); put("groupId", r.groupId); put("targetType", r.targetType)
                            put("targetId", r.targetId); put("authorDeviceId", r.authorDeviceId)
                            put("authorName", r.authorName); put("emoji", r.emoji)
                            put("createdAt", r.createdAt)
                        })
                    }
                })
                put("endpoints", JSONArray().apply {
                    allEndpoints.forEach { e ->
                        put(JSONObject().apply {
                            put("id", e.id); put("groupId", e.groupId); put("label", e.label)
                            put("hostPort", e.hostPort); put("source", e.source)
                            put("lastReachableAt", e.lastReachableAt); put("isReachable", e.isReachable)
                        })
                    }
                })
            }

            // Zip database.json + all media subdirectories
            val zipBytes = ByteArrayOutputStream()
            var mediaCount = 0
            ZipOutputStream(zipBytes).use { zos ->
                zos.putNextEntry(ZipEntry("database.json"))
                zos.write(rootJson.toString().toByteArray(Charsets.UTF_8))
                zos.closeEntry()

                val mediaRoot = File(context.filesDir, "media")
                listOf("photos", "videos", "thumbs", "avatars").forEach { sub ->
                    val dir = File(mediaRoot, sub)
                    if (dir.exists() && dir.isDirectory) {
                        dir.listFiles()?.forEach { file ->
                            if (file.isFile) {
                                zos.putNextEntry(ZipEntry("media/$sub/${file.name}"))
                                file.inputStream().use { it.copyTo(zos) }
                                zos.closeEntry()
                                mediaCount++
                            }
                        }
                    }
                }
            }

            val salt = ByteArray(SALT_LEN).also { SecureRandom().nextBytes(it) }
            val iv = ByteArray(IV_LEN).also { SecureRandom().nextBytes(it) }
            val key = deriveKey(password, salt)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
            val encrypted = cipher.doFinal(zipBytes.toByteArray())

            context.contentResolver.openOutputStream(targetUri)?.use { out ->
                out.write(MAGIC)
                out.write(byteArrayOf(FORMAT_VERSION))
                out.write(salt)
                out.write(iv)
                out.write(encrypted)
                out.flush()
            } ?: error("Zieldatei konnte nicht beschrieben werden.")

            BackupStats(groups = groups.size, posts = allPosts.size, mediaFiles = mediaCount)
        }
    }

    suspend fun importEncryptedBackup(
        context: Context,
        sourceUri: Uri,
        password: String,
        dao: OnceAWeekDao
    ): Result<BackupStats> = withContext(Dispatchers.IO) {
        runCatching {
            require(password.isNotEmpty()) { "Bitte Passwort eingeben." }
            val raw = context.contentResolver.openInputStream(sourceUri)?.use { it.readBytes() }
                ?: error("Backup-Datei konnte nicht gelesen werden.")

            val headerSize = MAGIC.size + 1 + SALT_LEN + IV_LEN
            require(raw.size > headerSize) { "Ungültige Backup-Datei." }
            val magic = raw.copyOfRange(0, MAGIC.size)
            require(magic.contentEquals(MAGIC)) { "Dies ist keine gültige OnceAWeek-Backup-Datei." }

            val saltStart = MAGIC.size + 1
            val salt = raw.copyOfRange(saltStart, saltStart + SALT_LEN)
            val ivStart = saltStart + SALT_LEN
            val iv = raw.copyOfRange(ivStart, ivStart + IV_LEN)
            val cipherBytes = raw.copyOfRange(ivStart + IV_LEN, raw.size)

            val key = deriveKey(password, salt)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
            val plainZip = try {
                cipher.doFinal(cipherBytes)
            } catch (_: Exception) {
                error("Falsches Passwort oder beschädigte Backup-Datei.")
            }

            var dbJsonString: String? = null
            var restoredMedia = 0
            val mediaRoot = File(context.filesDir, "media").apply { mkdirs() }
            val rootCanonical = mediaRoot.canonicalPath + File.separator

            ZipInputStream(ByteArrayInputStream(plainZip)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val name = entry.name
                    if (!entry.isDirectory) {
                        if (name == "database.json") {
                            dbJsonString = zis.readBytes().toString(Charsets.UTF_8)
                        } else if (name.startsWith("media/")) {
                            val rel = name.removePrefix("media/")
                            if (!rel.contains("..")) {
                                val target = File(mediaRoot, rel).canonicalFile
                                if (target.path.startsWith(rootCanonical)) {
                                    target.parentFile?.mkdirs()
                                    target.outputStream().use { zis.copyTo(it) }
                                    restoredMedia++
                                }
                            }
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }

            val json = JSONObject(dbJsonString ?: error("Datenbank im Backup fehlt."))
            json.optJSONObject("profile")?.let { p ->
                dao.upsertProfile(
                    UserProfileEntity(
                        id = p.optString("id", "local_user"),
                        deviceId = p.getString("deviceId"),
                        displayName = p.getString("displayName"),
                        bio = p.optString("bio", ""),
                        avatarEmoji = p.optString("avatarEmoji", "char_hiker"),
                        avatarFileName = p.optString("avatarFileName").ifBlank { null },
                        publicKeyBase64 = p.getString("publicKeyBase64"),
                        privateKeyBase64 = p.getString("privateKeyBase64"),
                        themeId = p.optString("themeId", "POLAROID"),
                        syncServerEnabled = true,
                        serverPort = p.optInt("serverPort", 8421),
                        createdAt = p.optLong("createdAt", System.currentTimeMillis()),
                        selectedBadgesCsv = p.optString("selectedBadgesCsv", "")
                    )
                )
            }

            var groupCount = 0
            json.optJSONArray("groups")?.let { arr ->
                groupCount = arr.length()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.upsertGroup(
                        GroupEntity(
                            id = o.getString("id"), name = o.getString("name"),
                            description = o.optString("description"), coverEmoji = o.optString("coverEmoji", "🎞️"),
                            groupKeyBase64 = o.optString("groupKeyBase64"), inviteToken = o.optString("inviteToken"),
                            scheduleDaysCsv = o.optString("scheduleDaysCsv", "7"),
                            scheduleHour = o.optInt("scheduleHour", 19), scheduleMinute = o.optInt("scheduleMinute", 0),
                            requireAllApprovals = o.optBoolean("requireAllApprovals", true),
                            pendingJoinState = o.optString("pendingJoinState", "JOINED"),
                            pendingVerificationCode = o.optString("pendingVerificationCode").ifBlank { null },
                            createdAt = o.optLong("createdAt"), lastSyncedAt = o.optLong("lastSyncedAt"),
                            coverPhotoFileName = o.optString("coverPhotoFileName").ifBlank { null },
                            isPinned = o.optBoolean("isPinned", false), isArchived = o.optBoolean("isArchived", false)
                        )
                    )
                }
            }

            json.optJSONArray("members")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.upsertMember(
                        GroupMemberEntity(
                            id = o.getString("id"), groupId = o.getString("groupId"),
                            deviceId = o.getString("deviceId"), displayName = o.getString("displayName"),
                            avatarEmoji = o.optString("avatarEmoji", "char_camper"), bio = o.optString("bio", ""),
                            publicKeyBase64 = o.optString("publicKeyBase64"), role = o.optString("role"),
                            verificationCode = o.optString("verificationCode").ifBlank { null },
                            lastEndpoint = o.optString("lastEndpoint").ifBlank { null },
                            isLocalSelf = o.optBoolean("isLocalSelf", false),
                            joinedAt = o.optLong("joinedAt"), lastSeenAt = o.optLong("lastSeenAt"),
                            selectedBadgesCsv = o.optString("selectedBadgesCsv", ""),
                            globalBestStreak = o.optInt("globalBestStreak", 0),
                            globalMemoryPoints = o.optInt("globalMemoryPoints", 0),
                            globalTotalMoments = o.optInt("globalTotalMoments", 0),
                            globalGroupCount = o.optInt("globalGroupCount", 1),
                            memberSinceEpochMillis = o.optLong("memberSinceEpochMillis", 0L),
                            globalCountriesCount = o.optInt("globalCountriesCount", 0),
                            globalContinentsCount = o.optInt("globalContinentsCount", 0),
                            globalPlacesCount = o.optInt("globalPlacesCount", 0)
                        )
                    )
                }
            }

            json.optJSONArray("votes")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.upsertVote(
                        ApprovalVoteEntity(
                            id = o.getString("id"), groupId = o.getString("groupId"),
                            targetDeviceId = o.getString("targetDeviceId"), voterDeviceId = o.getString("voterDeviceId"),
                            approved = o.optBoolean("approved", false), timestamp = o.optLong("timestamp")
                        )
                    )
                }
            }

            json.optJSONArray("albums")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.upsertAlbum(
                        AlbumEntity(
                            id = o.getString("id"), groupId = o.getString("groupId"),
                            title = o.getString("title"), description = o.optString("description"),
                            startDateEpochDay = o.optLong("startDateEpochDay", -1L).takeIf { it >= 0L },
                            endDateEpochDay = o.optLong("endDateEpochDay", -1L).takeIf { it >= 0L },
                            createdByDeviceId = o.optString("createdByDeviceId"),
                            createdAt = o.optLong("createdAt"), updatedAt = o.optLong("updatedAt")
                        )
                    )
                }
            }

            var postCount = 0
            json.optJSONArray("posts")?.let { arr ->
                postCount = arr.length()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.upsertPost(
                        MomentPostEntity(
                            id = o.getString("id"), groupId = o.getString("groupId"),
                            authorDeviceId = o.getString("authorDeviceId"), authorName = o.getString("authorName"),
                            authorEmoji = o.optString("authorEmoji", "🙂"), mediaType = o.optString("mediaType", "IMAGE"),
                            mediaFileName = o.getString("mediaFileName"),
                            thumbFileName = o.optString("thumbFileName").ifBlank { null },
                            caption = o.optString("caption"), albumId = o.optString("albumId").ifBlank { null },
                            cycleDateEpochDay = o.optLong("cycleDateEpochDay"), createdAt = o.optLong("createdAt"),
                            contentSha256 = o.optString("contentSha256"), durationMs = o.optLong("durationMs", 0L),
                            locationName = o.optString("locationName").ifBlank { null },
                            latitude = if (o.has("latitude") && !o.isNull("latitude")) o.optDouble("latitude") else null,
                            longitude = if (o.has("longitude") && !o.isNull("longitude")) o.optDouble("longitude") else null,
                            countryCode = o.optString("countryCode").ifBlank { null },
                            extraMediaJson = o.optString("extraMediaJson", "[]").ifBlank { "[]" }
                        )
                    )
                }
            }

            json.optJSONArray("comments")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.upsertComment(
                        CommentEntity(
                            id = o.getString("id"), groupId = o.getString("groupId"),
                            postId = o.getString("postId"),
                            parentCommentId = o.optString("parentCommentId").ifBlank { null },
                            authorDeviceId = o.getString("authorDeviceId"), authorName = o.getString("authorName"),
                            authorEmoji = o.optString("authorEmoji", "🙂"), text = o.getString("text"),
                            createdAt = o.optLong("createdAt")
                        )
                    )
                }
            }

            json.optJSONArray("reactions")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.upsertReaction(
                        ReactionEntity(
                            id = o.getString("id"), groupId = o.getString("groupId"),
                            targetType = o.getString("targetType"), targetId = o.getString("targetId"),
                            authorDeviceId = o.getString("authorDeviceId"), authorName = o.getString("authorName"),
                            emoji = o.getString("emoji"), createdAt = o.optLong("createdAt")
                        )
                    )
                }
            }

            json.optJSONArray("endpoints")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.upsertEndpoint(
                        PeerEndpointEntity(
                            id = o.getString("id"), groupId = o.getString("groupId"),
                            label = o.getString("label"), hostPort = o.getString("hostPort"),
                            source = o.optString("source", "MANUAL"),
                            lastReachableAt = o.optLong("lastReachableAt"),
                            isReachable = o.optBoolean("isReachable", false)
                        )
                    )
                }
            }

            BackupStats(groups = groupCount, posts = postCount, mediaFiles = restoredMedia)
        }
    }
}
