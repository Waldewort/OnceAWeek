package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

object MemberRole {
    const val ACTIVE = "ACTIVE"
    const val PENDING_APPROVAL = "PENDING_APPROVAL"
    const val REJECTED = "REJECTED"
}

object MediaKind {
    const val IMAGE = "IMAGE"
    const val VIDEO = "VIDEO"
}

object ReactionTarget {
    const val POST = "POST"
    const val COMMENT = "COMMENT"
}

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: String = "local_user",
    val deviceId: String,
    val displayName: String,
    val bio: String = "",
    val avatarEmoji: String = "char_hiker",
    val avatarFileName: String? = null,
    val publicKeyBase64: String,
    val privateKeyBase64: String,
    val themeId: String = "POLAROID",
    val syncServerEnabled: Boolean = true,
    val serverPort: Int = 8421,
    val createdAt: Long = System.currentTimeMillis(),
    val selectedBadgesCsv: String = ""
)

@Entity(tableName = "groups")
data class GroupEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String = "",
    val coverEmoji: String = "🎞️",
    val groupKeyBase64: String,
    val inviteToken: String,
    // Comma-separated DayOfWeek numbers: 1=Mon .. 7=Sun (e.g. "7" = Sunday)
    val scheduleDaysCsv: String = "7",
    val scheduleHour: Int = 19,
    val scheduleMinute: Int = 0,
    val requireAllApprovals: Boolean = true,
    val pendingJoinState: String = "JOINED", // "JOINED" or "WAITING_APPROVAL"
    val pendingVerificationCode: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val lastSyncedAt: Long = 0L,
    val coverPhotoFileName: String? = null,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false
)

@Entity(
    tableName = "group_members",
    indices = [Index(value = ["groupId", "deviceId"], unique = true)]
)
data class GroupMemberEntity(
    @PrimaryKey val id: String,
    val groupId: String,
    val deviceId: String,
    val displayName: String,
    val avatarEmoji: String = "char_camper",
    val bio: String = "",
    val publicKeyBase64: String,
    val role: String = MemberRole.ACTIVE,
    val verificationCode: String? = null,
    val lastEndpoint: String? = null,
    val isLocalSelf: Boolean = false,
    val joinedAt: Long = System.currentTimeMillis(),
    val lastSeenAt: Long = System.currentTimeMillis(),
    val selectedBadgesCsv: String = "",
    val globalBestStreak: Int = 0,
    val globalMemoryPoints: Int = 0,
    val globalTotalMoments: Int = 0,
    val globalGroupCount: Int = 1,
    val memberSinceEpochMillis: Long = 0L,
    val globalCountriesCount: Int = 0,
    val globalContinentsCount: Int = 0,
    val globalPlacesCount: Int = 0
)

@Entity(
    tableName = "approval_votes",
    indices = [Index(value = ["groupId", "targetDeviceId", "voterDeviceId"], unique = true)]
)
data class ApprovalVoteEntity(
    @PrimaryKey val id: String,
    val groupId: String,
    val targetDeviceId: String,
    val voterDeviceId: String,
    val approved: Boolean,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "albums",
    indices = [Index(value = ["groupId"])]
)
data class AlbumEntity(
    @PrimaryKey val id: String,
    val groupId: String,
    val title: String,
    val description: String = "",
    val startDateEpochDay: Long? = null,
    val endDateEpochDay: Long? = null,
    val createdByDeviceId: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "moment_posts",
    indices = [Index(value = ["groupId", "createdAt"]), Index(value = ["groupId", "cycleDateEpochDay"])]
)
data class MomentPostEntity(
    @PrimaryKey val id: String,
    val groupId: String,
    val authorDeviceId: String,
    val authorName: String,
    val authorEmoji: String,
    val mediaType: String,
    val mediaFileName: String,
    val thumbFileName: String? = null,
    val caption: String = "",
    val albumId: String? = null,
    val cycleDateEpochDay: Long,
    val createdAt: Long = System.currentTimeMillis(),
    val contentSha256: String,
    val durationMs: Long = 0L,
    val locationName: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val countryCode: String? = null,
    val extraMediaJson: String = "[]"
)

data class StackMediaItem(
    val mediaType: String,
    val fileName: String,
    val thumbFileName: String? = null
)

fun MomentPostEntity.extraStackItems(): List<StackMediaItem> {
    if (extraMediaJson.isBlank() || extraMediaJson == "[]") return emptyList()
    return runCatching {
        val arr = org.json.JSONArray(extraMediaJson)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val file = obj.optString("file")
                if (file.isNotBlank()) {
                    add(
                        StackMediaItem(
                            mediaType = obj.optString("type", MediaKind.IMAGE),
                            fileName = file,
                            thumbFileName = obj.optString("thumb").ifBlank { null }
                        )
                    )
                }
            }
        }
    }.getOrDefault(emptyList())
}

fun MomentPostEntity.allStackMedia(): List<StackMediaItem> {
    val cover = StackMediaItem(mediaType = mediaType, fileName = mediaFileName, thumbFileName = thumbFileName)
    return listOf(cover) + extraStackItems()
}

@Entity(
    tableName = "comments",
    indices = [Index(value = ["postId", "createdAt"]), Index(value = ["groupId"])]
)
data class CommentEntity(
    @PrimaryKey val id: String,
    val groupId: String,
    val postId: String,
    val parentCommentId: String? = null,
    val authorDeviceId: String,
    val authorName: String,
    val authorEmoji: String,
    val text: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "reactions",
    indices = [
        Index(value = ["groupId"]),
        Index(value = ["targetType", "targetId", "authorDeviceId", "emoji"], unique = true)
    ]
)
data class ReactionEntity(
    @PrimaryKey val id: String,
    val groupId: String,
    val targetType: String,
    val targetId: String,
    val authorDeviceId: String,
    val authorName: String,
    val emoji: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "peer_endpoints",
    indices = [Index(value = ["groupId", "hostPort"], unique = true)]
)
data class PeerEndpointEntity(
    @PrimaryKey val id: String,
    val groupId: String,
    val label: String,
    val hostPort: String,
    val source: String = "MANUAL", // "MANUAL", "NSD", "INVITE"
    val lastReachableAt: Long = 0L,
    val isReachable: Boolean = false
)
