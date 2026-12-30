package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface OnceAWeekDao {
    // --- Profile ---
    @Query("SELECT * FROM user_profile WHERE id = 'local_user' LIMIT 1")
    fun observeProfile(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profile WHERE id = 'local_user' LIMIT 1")
    suspend fun getProfileOnce(): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: UserProfileEntity)

    // --- Groups ---
    @Query("SELECT * FROM groups ORDER BY isPinned DESC, createdAt DESC")
    fun observeGroups(): Flow<List<GroupEntity>>

    @Query("SELECT * FROM groups WHERE id = :groupId LIMIT 1")
    fun observeGroup(groupId: String): Flow<GroupEntity?>

    @Query("SELECT * FROM groups ORDER BY isPinned DESC, createdAt DESC")
    suspend fun getGroupsOnce(): List<GroupEntity>

    @Query("SELECT * FROM groups WHERE id = :groupId LIMIT 1")
    suspend fun getGroupOnce(groupId: String): GroupEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGroup(group: GroupEntity)

    @Update
    suspend fun updateGroup(group: GroupEntity)

    @Query("UPDATE groups SET isPinned = :pinned WHERE id = :groupId")
    suspend fun setGroupPinned(groupId: String, pinned: Boolean)

    @Query("UPDATE groups SET isArchived = :archived, isPinned = CASE WHEN :archived = 1 THEN 0 ELSE isPinned END WHERE id = :groupId")
    suspend fun setGroupArchived(groupId: String, archived: Boolean)

    @Query("UPDATE groups SET coverPhotoFileName = :fileName WHERE id = :groupId")
    suspend fun setGroupCoverPhoto(groupId: String, fileName: String?)

    @Query("DELETE FROM groups WHERE id = :groupId")
    suspend fun deleteGroup(groupId: String)

    // --- Members ---
    @Query("SELECT * FROM group_members WHERE groupId = :groupId ORDER BY role ASC, joinedAt ASC")
    fun observeMembers(groupId: String): Flow<List<GroupMemberEntity>>

    @Query("SELECT * FROM group_members ORDER BY joinedAt ASC")
    fun observeAllMembers(): Flow<List<GroupMemberEntity>>

    @Query("SELECT * FROM group_members WHERE groupId = :groupId ORDER BY joinedAt ASC")
    suspend fun getMembersOnce(groupId: String): List<GroupMemberEntity>

    @Query("SELECT * FROM group_members WHERE groupId = :groupId AND deviceId = :deviceId LIMIT 1")
    suspend fun getMemberOnce(groupId: String, deviceId: String): GroupMemberEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMember(member: GroupMemberEntity)

    @Query("DELETE FROM group_members WHERE groupId = :groupId")
    suspend fun deleteMembersForGroup(groupId: String)

    // --- Approval Votes ---
    @Query("SELECT * FROM approval_votes WHERE groupId = :groupId")
    fun observeApprovalVotes(groupId: String): Flow<List<ApprovalVoteEntity>>

    @Query("SELECT * FROM approval_votes WHERE groupId = :groupId")
    suspend fun getApprovalVotesOnce(groupId: String): List<ApprovalVoteEntity>

    @Query("SELECT * FROM approval_votes WHERE groupId = :groupId AND targetDeviceId = :targetDeviceId")
    suspend fun getVotesForTarget(groupId: String, targetDeviceId: String): List<ApprovalVoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVote(vote: ApprovalVoteEntity)

    @Query("DELETE FROM approval_votes WHERE groupId = :groupId")
    suspend fun deleteVotesForGroup(groupId: String)

    // --- Posts ---
    @Query("SELECT * FROM moment_posts WHERE groupId = :groupId ORDER BY createdAt DESC")
    fun observePosts(groupId: String): Flow<List<MomentPostEntity>>

    @Query("SELECT * FROM moment_posts ORDER BY createdAt DESC")
    fun observeAllPosts(): Flow<List<MomentPostEntity>>

    @Query("SELECT * FROM moment_posts WHERE groupId = :groupId ORDER BY createdAt DESC")
    suspend fun getPostsOnce(groupId: String): List<MomentPostEntity>

    @Query("SELECT * FROM moment_posts WHERE id = :postId LIMIT 1")
    suspend fun getPostOnce(postId: String): MomentPostEntity?

    @Query("SELECT * FROM moment_posts WHERE groupId = :groupId AND contentSha256 = :sha256 LIMIT 1")
    suspend fun findPostByHash(groupId: String, sha256: String): MomentPostEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPost(post: MomentPostEntity)

    @Query("UPDATE moment_posts SET albumId = :albumId WHERE id = :postId")
    suspend fun updatePostAlbum(postId: String, albumId: String?)

    @Query("UPDATE moment_posts SET locationName = :locationName, latitude = :latitude, longitude = :longitude, countryCode = :countryCode WHERE id = :postId")
    suspend fun updatePostLocation(postId: String, locationName: String?, latitude: Double?, longitude: Double?, countryCode: String? = null)

    @Query("UPDATE moment_posts SET albumId = NULL WHERE albumId = :albumId")
    suspend fun clearAlbumFromPosts(albumId: String)

    @Query("DELETE FROM moment_posts WHERE id = :postId")
    suspend fun deletePost(postId: String)

    @Query("DELETE FROM moment_posts WHERE groupId = :groupId")
    suspend fun deletePostsForGroup(groupId: String)

    // --- Comments ---
    @Query("SELECT * FROM comments WHERE groupId = :groupId ORDER BY createdAt ASC")
    fun observeComments(groupId: String): Flow<List<CommentEntity>>

    @Query("SELECT * FROM comments ORDER BY createdAt ASC")
    fun observeAllComments(): Flow<List<CommentEntity>>

    @Query("SELECT * FROM comments WHERE groupId = :groupId ORDER BY createdAt ASC")
    suspend fun getCommentsOnce(groupId: String): List<CommentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertComment(comment: CommentEntity)

    @Query("DELETE FROM comments WHERE postId = :postId")
    suspend fun deleteCommentsForPost(postId: String)

    @Query("DELETE FROM comments WHERE groupId = :groupId")
    suspend fun deleteCommentsForGroup(groupId: String)

    // --- Reactions ---
    @Query("SELECT * FROM reactions WHERE groupId = :groupId")
    fun observeReactions(groupId: String): Flow<List<ReactionEntity>>

    @Query("SELECT * FROM reactions")
    fun observeAllReactions(): Flow<List<ReactionEntity>>

    @Query("SELECT * FROM reactions WHERE groupId = :groupId")
    suspend fun getReactionsOnce(groupId: String): List<ReactionEntity>

    @Query("SELECT * FROM reactions WHERE targetType = :targetType AND targetId = :targetId AND authorDeviceId = :authorDeviceId AND emoji = :emoji LIMIT 1")
    suspend fun findReaction(targetType: String, targetId: String, authorDeviceId: String, emoji: String): ReactionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReaction(reaction: ReactionEntity)

    @Query("DELETE FROM reactions WHERE id = :reactionId")
    suspend fun deleteReaction(reactionId: String)

    @Query("DELETE FROM reactions WHERE groupId = :groupId")
    suspend fun deleteReactionsForGroup(groupId: String)

    // --- Albums ---
    @Query("SELECT * FROM albums WHERE groupId = :groupId ORDER BY COALESCE(startDateEpochDay, createdAt) DESC")
    fun observeAlbums(groupId: String): Flow<List<AlbumEntity>>

    @Query("SELECT * FROM albums ORDER BY createdAt DESC")
    fun observeAllAlbums(): Flow<List<AlbumEntity>>

    @Query("SELECT * FROM albums WHERE groupId = :groupId ORDER BY createdAt DESC")
    suspend fun getAlbumsOnce(groupId: String): List<AlbumEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAlbum(album: AlbumEntity)

    @Query("DELETE FROM albums WHERE id = :albumId")
    suspend fun deleteAlbum(albumId: String)

    @Query("DELETE FROM albums WHERE groupId = :groupId")
    suspend fun deleteAlbumsForGroup(groupId: String)

    // --- Peer Endpoints ---
    @Query("SELECT * FROM peer_endpoints WHERE groupId = :groupId ORDER BY isReachable DESC, lastReachableAt DESC")
    fun observeEndpoints(groupId: String): Flow<List<PeerEndpointEntity>>

    @Query("SELECT * FROM peer_endpoints WHERE groupId = :groupId")
    suspend fun getEndpointsOnce(groupId: String): List<PeerEndpointEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEndpoint(endpoint: PeerEndpointEntity)

    @Query("DELETE FROM peer_endpoints WHERE id = :endpointId")
    suspend fun deleteEndpoint(endpointId: String)

    @Query("DELETE FROM peer_endpoints WHERE groupId = :groupId")
    suspend fun deleteEndpointsForGroup(groupId: String)
}
