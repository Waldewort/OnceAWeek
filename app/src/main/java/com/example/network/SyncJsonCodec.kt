package com.example.network

import com.example.data.local.AlbumEntity
import com.example.data.local.ApprovalVoteEntity
import com.example.data.local.CommentEntity
import com.example.data.local.GroupMemberEntity
import com.example.data.local.MomentPostEntity
import com.example.data.local.ReactionEntity
import org.json.JSONArray
import org.json.JSONObject

object SyncJsonCodec {
    fun encodeGroupSnapshot(
        members: List<GroupMemberEntity>,
        votes: List<ApprovalVoteEntity>,
        albums: List<AlbumEntity>,
        posts: List<MomentPostEntity>,
        comments: List<CommentEntity>,
        reactions: List<ReactionEntity>
    ): String {
        val root = JSONObject()
        root.put("members", JSONArray().apply {
            members.forEach { m ->
                put(JSONObject().apply {
                    put("id", m.id)
                    put("groupId", m.groupId)
                    put("deviceId", m.deviceId)
                    put("displayName", m.displayName)
                    put("avatarEmoji", m.avatarEmoji)
                    put("bio", m.bio)
                    put("publicKeyBase64", m.publicKeyBase64)
                    put("role", m.role)
                    put("verificationCode", m.verificationCode ?: "")
                    put("lastEndpoint", m.lastEndpoint ?: "")
                    put("joinedAt", m.joinedAt)
                    put("lastSeenAt", m.lastSeenAt)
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
        root.put("votes", JSONArray().apply {
            votes.forEach { v ->
                put(JSONObject().apply {
                    put("id", v.id)
                    put("groupId", v.groupId)
                    put("targetDeviceId", v.targetDeviceId)
                    put("voterDeviceId", v.voterDeviceId)
                    put("approved", v.approved)
                    put("timestamp", v.timestamp)
                })
            }
        })
        root.put("albums", JSONArray().apply {
            albums.forEach { a ->
                put(JSONObject().apply {
                    put("id", a.id)
                    put("groupId", a.groupId)
                    put("title", a.title)
                    put("description", a.description)
                    put("startDateEpochDay", a.startDateEpochDay ?: -1L)
                    put("endDateEpochDay", a.endDateEpochDay ?: -1L)
                    put("createdByDeviceId", a.createdByDeviceId)
                    put("createdAt", a.createdAt)
                    put("updatedAt", a.updatedAt)
                })
            }
        })
        root.put("posts", JSONArray().apply {
            posts.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id)
                    put("groupId", p.groupId)
                    put("authorDeviceId", p.authorDeviceId)
                    put("authorName", p.authorName)
                    put("authorEmoji", p.authorEmoji)
                    put("mediaType", p.mediaType)
                    put("mediaFileName", p.mediaFileName)
                    put("thumbFileName", p.thumbFileName ?: "")
                    put("caption", p.caption)
                    put("albumId", p.albumId ?: "")
                    put("cycleDateEpochDay", p.cycleDateEpochDay)
                    put("createdAt", p.createdAt)
                    put("contentSha256", p.contentSha256)
                    put("durationMs", p.durationMs)
                    put("locationName", p.locationName ?: "")
                    if (p.latitude != null) put("latitude", p.latitude)
                    if (p.longitude != null) put("longitude", p.longitude)
                    put("countryCode", p.countryCode ?: "")
                    put("extraMediaJson", p.extraMediaJson)
                })
            }
        })
        root.put("comments", JSONArray().apply {
            comments.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("groupId", c.groupId)
                    put("postId", c.postId)
                    put("parentCommentId", c.parentCommentId ?: "")
                    put("authorDeviceId", c.authorDeviceId)
                    put("authorName", c.authorName)
                    put("authorEmoji", c.authorEmoji)
                    put("text", c.text)
                    put("createdAt", c.createdAt)
                })
            }
        })
        root.put("reactions", JSONArray().apply {
            reactions.forEach { r ->
                put(JSONObject().apply {
                    put("id", r.id)
                    put("groupId", r.groupId)
                    put("targetType", r.targetType)
                    put("targetId", r.targetId)
                    put("authorDeviceId", r.authorDeviceId)
                    put("authorName", r.authorName)
                    put("emoji", r.emoji)
                    put("createdAt", r.createdAt)
                })
            }
        })
        return root.toString()
    }

    data class DecodedSnapshot(
        val members: List<GroupMemberEntity>,
        val votes: List<ApprovalVoteEntity>,
        val albums: List<AlbumEntity>,
        val posts: List<MomentPostEntity>,
        val comments: List<CommentEntity>,
        val reactions: List<ReactionEntity>
    )

    fun decodeGroupSnapshot(jsonString: String): DecodedSnapshot {
        val root = JSONObject(jsonString)
        val members = mutableListOf<GroupMemberEntity>()
        root.optJSONArray("members")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                members.add(
                    GroupMemberEntity(
                        id = o.getString("id"),
                        groupId = o.getString("groupId"),
                        deviceId = o.getString("deviceId"),
                        displayName = o.getString("displayName"),
                        avatarEmoji = o.optString("avatarEmoji", "🙂"),
                        bio = o.optString("bio", ""),
                        publicKeyBase64 = o.optString("publicKeyBase64"),
                        role = o.optString("role"),
                        verificationCode = o.optString("verificationCode").ifBlank { null },
                        lastEndpoint = o.optString("lastEndpoint").ifBlank { null },
                        isLocalSelf = false,
                        joinedAt = o.optLong("joinedAt"),
                        lastSeenAt = o.optLong("lastSeenAt"),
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
        val votes = mutableListOf<ApprovalVoteEntity>()
        root.optJSONArray("votes")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                votes.add(
                    ApprovalVoteEntity(
                        id = o.getString("id"),
                        groupId = o.getString("groupId"),
                        targetDeviceId = o.getString("targetDeviceId"),
                        voterDeviceId = o.getString("voterDeviceId"),
                        approved = o.optBoolean("approved", false),
                        timestamp = o.optLong("timestamp")
                    )
                )
            }
        }
        val albums = mutableListOf<AlbumEntity>()
        root.optJSONArray("albums")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val start = o.optLong("startDateEpochDay", -1L).takeIf { it >= 0L }
                val end = o.optLong("endDateEpochDay", -1L).takeIf { it >= 0L }
                albums.add(
                    AlbumEntity(
                        id = o.getString("id"),
                        groupId = o.getString("groupId"),
                        title = o.getString("title"),
                        description = o.optString("description"),
                        startDateEpochDay = start,
                        endDateEpochDay = end,
                        createdByDeviceId = o.optString("createdByDeviceId"),
                        createdAt = o.optLong("createdAt"),
                        updatedAt = o.optLong("updatedAt")
                    )
                )
            }
        }
        val posts = mutableListOf<MomentPostEntity>()
        root.optJSONArray("posts")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                posts.add(
                    MomentPostEntity(
                        id = o.getString("id"),
                        groupId = o.getString("groupId"),
                        authorDeviceId = o.getString("authorDeviceId"),
                        authorName = o.getString("authorName"),
                        authorEmoji = o.optString("authorEmoji", "🙂"),
                        mediaType = o.optString("mediaType", "IMAGE"),
                        mediaFileName = o.getString("mediaFileName"),
                        thumbFileName = o.optString("thumbFileName").ifBlank { null },
                        caption = o.optString("caption"),
                        albumId = o.optString("albumId").ifBlank { null },
                        cycleDateEpochDay = o.optLong("cycleDateEpochDay"),
                        createdAt = o.optLong("createdAt"),
                        contentSha256 = o.optString("contentSha256"),
                        durationMs = o.optLong("durationMs", 0L),
                        locationName = o.optString("locationName").ifBlank { null },
                        latitude = if (o.has("latitude") && !o.isNull("latitude")) o.optDouble("latitude") else null,
                        longitude = if (o.has("longitude") && !o.isNull("longitude")) o.optDouble("longitude") else null,
                        countryCode = o.optString("countryCode").ifBlank { null },
                        extraMediaJson = o.optString("extraMediaJson", "[]").ifBlank { "[]" }
                    )
                )
            }
        }
        val comments = mutableListOf<CommentEntity>()
        root.optJSONArray("comments")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                comments.add(
                    CommentEntity(
                        id = o.getString("id"),
                        groupId = o.getString("groupId"),
                        postId = o.getString("postId"),
                        parentCommentId = o.optString("parentCommentId").ifBlank { null },
                        authorDeviceId = o.getString("authorDeviceId"),
                        authorName = o.getString("authorName"),
                        authorEmoji = o.optString("authorEmoji", "🙂"),
                        text = o.getString("text"),
                        createdAt = o.optLong("createdAt")
                    )
                )
            }
        }
        val reactions = mutableListOf<ReactionEntity>()
        root.optJSONArray("reactions")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                reactions.add(
                    ReactionEntity(
                        id = o.getString("id"),
                        groupId = o.getString("groupId"),
                        targetType = o.getString("targetType"),
                        targetId = o.getString("targetId"),
                        authorDeviceId = o.getString("authorDeviceId"),
                        authorName = o.getString("authorName"),
                        emoji = o.getString("emoji"),
                        createdAt = o.optLong("createdAt")
                    )
                )
            }
        }
        return DecodedSnapshot(members, votes, albums, posts, comments, reactions)
    }
}
