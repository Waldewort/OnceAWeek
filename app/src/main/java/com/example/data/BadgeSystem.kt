package com.example.data

import androidx.compose.ui.graphics.Color
import com.example.data.local.AlbumEntity
import com.example.data.local.CommentEntity
import com.example.data.local.GroupEntity
import com.example.data.local.GroupMemberEntity
import com.example.data.local.MediaKind
import com.example.data.local.MemberRole
import com.example.data.local.MomentPostEntity
import com.example.data.local.ReactionEntity
import com.example.data.local.UserProfileEntity
import java.util.Calendar

enum class BadgeRarity(
    val label: String,
    val sortOrder: Int,
    val accentColor: Color,
    val containerColor: Color,
    val rimStart: Color,
    val rimEnd: Color
) {
    COMMON(
        label = "Gewöhnlich",
        sortOrder = 0,
        accentColor = Color(0xFF4F5D6B),
        containerColor = Color(0xFFE9EDF1),
        rimStart = Color(0xFF8C9AA8),
        rimEnd = Color(0xFF5D6B78)
    ),
    RARE(
        label = "Selten",
        sortOrder = 1,
        accentColor = Color(0xFF147493),
        containerColor = Color(0xFFD6EEF6),
        rimStart = Color(0xFF39A9CB),
        rimEnd = Color(0xFF0E6482)
    ),
    EPIC(
        label = "Episch",
        sortOrder = 2,
        accentColor = Color(0xFF6B42B8),
        containerColor = Color(0xFFECE2FA),
        rimStart = Color(0xFF9F7AEA),
        rimEnd = Color(0xFF5B31A6)
    ),
    LEGENDARY(
        label = "Legendär",
        sortOrder = 3,
        accentColor = Color(0xFFB57206),
        containerColor = Color(0xFFFBF0CE),
        rimStart = Color(0xFFF5C451),
        rimEnd = Color(0xFFB97305)
    )
}

enum class BadgeCategory(val label: String) {
    MOMENTS("Momente"),
    STREAKS("Gipfel & Punkte"),
    TRAVEL("Welt & Länder"),
    TIME("Zeit & Saison"),
    COMMUNITY("Gruppen & Alben")
}

enum class BadgeSeries(
    val title: String,
    val category: BadgeCategory,
    val sortOrder: Int
) {
    MOMENTS_TOTAL("Momente gesamt", BadgeCategory.MOMENTS, 0),
    PHOTOS("Fotos", BadgeCategory.MOMENTS, 1),
    VIDEOS("Videos", BadgeCategory.MOMENTS, 2),
    STREAKS("Gipfel-Serien", BadgeCategory.STREAKS, 3),
    MEMORY_POINTS("Memory Points", BadgeCategory.STREAKS, 4),
    COUNTRIES("Länder", BadgeCategory.TRAVEL, 5),
    PLACES("Orte & Karte", BadgeCategory.TRAVEL, 6),
    WORLD_DISTANCE("Kontinente & Fernreisen", BadgeCategory.TRAVEL, 7),
    LOYALTY("Treue & Jubiläum", BadgeCategory.TIME, 8),
    TIME_OF_DAY("Tageszeiten & Wochenende", BadgeCategory.TIME, 9),
    SEASONS("Jahreszeiten", BadgeCategory.TIME, 10),
    GROUPS("Gruppen", BadgeCategory.COMMUNITY, 11),
    ALBUMS("Alben & Geschichten", BadgeCategory.COMMUNITY, 12),
    SOCIAL("Kommentare & Reaktionen", BadgeCategory.COMMUNITY, 13)
}

enum class BadgeSortMode(val label: String) {
    SERIES("Reihenfolge"),
    PROGRESS("Fortschritt"),
    RARITY("Seltenheit")
}

enum class BadgeMetric {
    MOMENTS,
    PHOTOS,
    VIDEOS,
    BEST_STREAK,
    MEMORY_POINTS,
    DAYS_ACTIVE,
    GROUP_COUNT,
    PLACES_TAGGED,
    COUNTRIES_VISITED,
    CONTINENTS_VISITED,
    HEMISPHERES,
    FAR_MERIDIAN,
    MAX_DISTANCE_KM,
    EARLY_BIRD,
    GOLDEN_HOUR,
    NIGHT_OWL,
    WEEKEND_POSTS,
    SUNDAY_POSTS,
    SEASON_SPRING,
    SEASON_SUMMER,
    SEASON_AUTUMN,
    SEASON_WINTER,
    ALL_SEASONS,
    CAPTIONS_WRITTEN,
    ALBUMS_CREATED,
    COMMENTS_WRITTEN,
    REACTIONS_GIVEN
}

data class MemoryBadgeDefinition(
    val id: String,
    val title: String,
    val conditionText: String,
    val rarity: BadgeRarity,
    val category: BadgeCategory,
    val symbol: String,
    val metric: BadgeMetric,
    val target: Int
) {
    val series: BadgeSeries
        get() = when (metric) {
            BadgeMetric.MOMENTS -> BadgeSeries.MOMENTS_TOTAL
            BadgeMetric.PHOTOS -> BadgeSeries.PHOTOS
            BadgeMetric.VIDEOS -> BadgeSeries.VIDEOS
            BadgeMetric.BEST_STREAK -> BadgeSeries.STREAKS
            BadgeMetric.MEMORY_POINTS -> BadgeSeries.MEMORY_POINTS
            BadgeMetric.COUNTRIES_VISITED -> BadgeSeries.COUNTRIES
            BadgeMetric.PLACES_TAGGED -> BadgeSeries.PLACES
            BadgeMetric.CONTINENTS_VISITED,
            BadgeMetric.HEMISPHERES,
            BadgeMetric.FAR_MERIDIAN,
            BadgeMetric.MAX_DISTANCE_KM -> BadgeSeries.WORLD_DISTANCE
            BadgeMetric.DAYS_ACTIVE -> BadgeSeries.LOYALTY
            BadgeMetric.EARLY_BIRD,
            BadgeMetric.GOLDEN_HOUR,
            BadgeMetric.NIGHT_OWL,
            BadgeMetric.WEEKEND_POSTS,
            BadgeMetric.SUNDAY_POSTS -> BadgeSeries.TIME_OF_DAY
            BadgeMetric.SEASON_SPRING,
            BadgeMetric.SEASON_SUMMER,
            BadgeMetric.SEASON_AUTUMN,
            BadgeMetric.SEASON_WINTER,
            BadgeMetric.ALL_SEASONS -> BadgeSeries.SEASONS
            BadgeMetric.GROUP_COUNT -> BadgeSeries.GROUPS
            BadgeMetric.CAPTIONS_WRITTEN,
            BadgeMetric.ALBUMS_CREATED -> BadgeSeries.ALBUMS
            BadgeMetric.COMMENTS_WRITTEN,
            BadgeMetric.REACTIONS_GIVEN -> BadgeSeries.SOCIAL
        }
}

data class GlobalMemberStats(
    val currentBestStreak: Int = 0,
    val longestBestStreak: Int = 0,
    val memoryPoints: Int = 0,
    val totalMoments: Int = 0,
    val totalPhotos: Int = 0,
    val totalVideos: Int = 0,
    val groupCount: Int = 0,
    val placesCount: Int = 0,
    val countriesCount: Int = 0,
    val continentsCount: Int = 0,
    val hemispheresCount: Int = 0,
    val farMeridianCount: Int = 0,
    val maxDistanceKm: Int = 0,
    val earlyBirdCount: Int = 0,
    val goldenHourCount: Int = 0,
    val nightOwlCount: Int = 0,
    val weekendPostsCount: Int = 0,
    val sundayPostsCount: Int = 0,
    val springPostsCount: Int = 0,
    val summerPostsCount: Int = 0,
    val autumnPostsCount: Int = 0,
    val winterPostsCount: Int = 0,
    val distinctSeasonsCount: Int = 0,
    val captionsCount: Int = 0,
    val albumsCreatedCount: Int = 0,
    val commentsWrittenCount: Int = 0,
    val reactionsGivenCount: Int = 0,
    val daysSinceJoined: Int = 0,
    val joinedAtMillis: Long = 0L,
    val selectedBadgeIds: List<String> = emptyList()
)

data class EvaluatedBadge(
    val definition: MemoryBadgeDefinition,
    val currentValue: Int,
    val isUnlocked: Boolean
) {
    val progressFraction: Float
        get() = if (definition.target <= 0) 1f
        else (currentValue.toFloat() / definition.target.toFloat()).coerceIn(0f, 1f)
}

object BadgeCatalog {
    const val MAX_SHOWCASE_BADGES = 5

    private val coreBadges: List<MemoryBadgeDefinition> = listOf(
        // Moments & First Photo
        MemoryBadgeDefinition("first_moment", "Erster Gipfel", "1. Bild oder Video geteilt", BadgeRarity.COMMON, BadgeCategory.MOMENTS, "📷", BadgeMetric.MOMENTS, 1),
        MemoryBadgeDefinition("moments_10", "Sammler", "10 Momente geteilt", BadgeRarity.COMMON, BadgeCategory.MOMENTS, "🖼️", BadgeMetric.MOMENTS, 10),
        MemoryBadgeDefinition("moments_25", "Chronist", "25 Momente geteilt", BadgeRarity.RARE, BadgeCategory.MOMENTS, "📖", BadgeMetric.MOMENTS, 25),
        MemoryBadgeDefinition("moments_50", "Meisterlinse", "50 Momente geteilt", BadgeRarity.EPIC, BadgeCategory.MOMENTS, "🎞️", BadgeMetric.MOMENTS, 50),
        MemoryBadgeDefinition("moments_100", "Jahrhundert-Auge", "100 Momente geteilt", BadgeRarity.LEGENDARY, BadgeCategory.MOMENTS, "👑", BadgeMetric.MOMENTS, 100),

        // Peak Streak across all groups
        MemoryBadgeDefinition("streak_3", "Basislager", "Höchste Serie: 3 Sendetage", BadgeRarity.COMMON, BadgeCategory.STREAKS, "⛺", BadgeMetric.BEST_STREAK, 3),
        MemoryBadgeDefinition("streak_12", "Gipfelstürmer", "Höchste Serie: 12 Sendetage", BadgeRarity.RARE, BadgeCategory.STREAKS, "⛰️", BadgeMetric.BEST_STREAK, 12),
        MemoryBadgeDefinition("streak_26", "Halbjahres-Pass", "Höchste Serie: 26 Sendetage", BadgeRarity.EPIC, BadgeCategory.STREAKS, "🏔️", BadgeMetric.BEST_STREAK, 26),
        MemoryBadgeDefinition("streak_52", "Jahres-Gipfel 52", "Höchste Serie: 52 Sendetage", BadgeRarity.LEGENDARY, BadgeCategory.STREAKS, "🏅", BadgeMetric.BEST_STREAK, 52),
        MemoryBadgeDefinition("streak_104", "Doppel-Gipfel 104", "Höchste Serie: 104 Sendetage", BadgeRarity.LEGENDARY, BadgeCategory.STREAKS, "💎", BadgeMetric.BEST_STREAK, 104),

        // Total Memory Points across all groups
        MemoryBadgeDefinition("mp_10", "10 Memory Points", "10 Memory Points gesammelt", BadgeRarity.COMMON, BadgeCategory.STREAKS, "▲", BadgeMetric.MEMORY_POINTS, 10),
        MemoryBadgeDefinition("mp_52", "52 Memory Points", "52 Memory Points gesammelt", BadgeRarity.EPIC, BadgeCategory.STREAKS, "✨", BadgeMetric.MEMORY_POINTS, 52),
        MemoryBadgeDefinition("mp_104", "104 Memory Points", "104 Memory Points gesammelt", BadgeRarity.LEGENDARY, BadgeCategory.STREAKS, "🌟", BadgeMetric.MEMORY_POINTS, 104),

        // Loyalty (time since joining)
        MemoryBadgeDefinition("days_30", "1 Monat dabei", "Seit 30 Tagen aktiv", BadgeRarity.COMMON, BadgeCategory.TIME, "🌱", BadgeMetric.DAYS_ACTIVE, 30),
        MemoryBadgeDefinition("days_365", "1 Jahr dabei", "Seit 365 Tagen dabei", BadgeRarity.EPIC, BadgeCategory.TIME, "🎂", BadgeMetric.DAYS_ACTIVE, 365),
        MemoryBadgeDefinition("days_730", "2 Jahre dabei", "Seit 730 Tagen dabei", BadgeRarity.LEGENDARY, BadgeCategory.TIME, "🏆", BadgeMetric.DAYS_ACTIVE, 730),

        // Groups & Community
        MemoryBadgeDefinition("groups_2", "Gruppen-Freund", "Mitglied in 2 Gruppen", BadgeRarity.COMMON, BadgeCategory.COMMUNITY, "🤝", BadgeMetric.GROUP_COUNT, 2),
        MemoryBadgeDefinition("groups_5", "5 Gruppen", "Mitglied in 5 Gruppen", BadgeRarity.RARE, BadgeCategory.COMMUNITY, "🧭", BadgeMetric.GROUP_COUNT, 5),

        // Places
        MemoryBadgeDefinition("places_5", "Entdecker", "5 Orte auf der Karte markiert", BadgeRarity.RARE, BadgeCategory.TRAVEL, "📍", BadgeMetric.PLACES_TAGGED, 5),
        MemoryBadgeDefinition("places_15", "Weltenbummler", "15 Orte auf der Karte markiert", BadgeRarity.EPIC, BadgeCategory.TRAVEL, "🌍", BadgeMetric.PLACES_TAGGED, 15)
    )

    // 20 core + 80 extended = 100 badges total
    val allBadges: List<MemoryBadgeDefinition> = coreBadges + BadgeCatalogExtra.badges

    private val byId = allBadges.associateBy { it.id }

    fun findById(id: String): MemoryBadgeDefinition? = byId[id]

    fun parseSelectedBadgeIds(csv: String?): List<String> {
        if (csv.isNullOrBlank()) return emptyList()
        return csv.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() && byId.containsKey(it) }
            .distinct()
            .take(MAX_SHOWCASE_BADGES)
    }

    fun formatSelectedBadgeIds(ids: List<String>): String =
        ids.filter { byId.containsKey(it) }
            .distinct()
            .take(MAX_SHOWCASE_BADGES)
            .joinToString(",")

    fun evaluateAll(stats: GlobalMemberStats): List<EvaluatedBadge> {
        return allBadges.map { def ->
            val value = when (def.metric) {
                BadgeMetric.MOMENTS -> stats.totalMoments
                BadgeMetric.PHOTOS -> stats.totalPhotos
                BadgeMetric.VIDEOS -> stats.totalVideos
                BadgeMetric.BEST_STREAK -> maxOf(stats.currentBestStreak, stats.longestBestStreak)
                BadgeMetric.MEMORY_POINTS -> stats.memoryPoints
                BadgeMetric.DAYS_ACTIVE -> stats.daysSinceJoined
                BadgeMetric.GROUP_COUNT -> stats.groupCount
                BadgeMetric.PLACES_TAGGED -> stats.placesCount
                BadgeMetric.COUNTRIES_VISITED -> stats.countriesCount
                BadgeMetric.CONTINENTS_VISITED -> stats.continentsCount
                BadgeMetric.HEMISPHERES -> stats.hemispheresCount
                BadgeMetric.FAR_MERIDIAN -> stats.farMeridianCount
                BadgeMetric.MAX_DISTANCE_KM -> stats.maxDistanceKm
                BadgeMetric.EARLY_BIRD -> stats.earlyBirdCount
                BadgeMetric.GOLDEN_HOUR -> stats.goldenHourCount
                BadgeMetric.NIGHT_OWL -> stats.nightOwlCount
                BadgeMetric.WEEKEND_POSTS -> stats.weekendPostsCount
                BadgeMetric.SUNDAY_POSTS -> stats.sundayPostsCount
                BadgeMetric.SEASON_SPRING -> stats.springPostsCount
                BadgeMetric.SEASON_SUMMER -> stats.summerPostsCount
                BadgeMetric.SEASON_AUTUMN -> stats.autumnPostsCount
                BadgeMetric.SEASON_WINTER -> stats.winterPostsCount
                BadgeMetric.ALL_SEASONS -> stats.distinctSeasonsCount
                BadgeMetric.CAPTIONS_WRITTEN -> stats.captionsCount
                BadgeMetric.ALBUMS_CREATED -> stats.albumsCreatedCount
                BadgeMetric.COMMENTS_WRITTEN -> stats.commentsWrittenCount
                BadgeMetric.REACTIONS_GIVEN -> stats.reactionsGivenCount
            }
            EvaluatedBadge(
                definition = def,
                currentValue = value,
                isUnlocked = value >= def.target
            )
        }.sortedWith(naturalBadgeComparator)
    }

    private fun subMetricOrder(metric: BadgeMetric): Int = when (metric) {
        BadgeMetric.CONTINENTS_VISITED -> 0
        BadgeMetric.HEMISPHERES -> 1
        BadgeMetric.FAR_MERIDIAN -> 2
        BadgeMetric.MAX_DISTANCE_KM -> 3
        BadgeMetric.EARLY_BIRD -> 0
        BadgeMetric.GOLDEN_HOUR -> 1
        BadgeMetric.NIGHT_OWL -> 2
        BadgeMetric.WEEKEND_POSTS -> 3
        BadgeMetric.SUNDAY_POSTS -> 4
        BadgeMetric.SEASON_SPRING -> 0
        BadgeMetric.SEASON_SUMMER -> 1
        BadgeMetric.SEASON_AUTUMN -> 2
        BadgeMetric.SEASON_WINTER -> 3
        BadgeMetric.ALL_SEASONS -> 4
        BadgeMetric.CAPTIONS_WRITTEN -> 0
        BadgeMetric.ALBUMS_CREATED -> 1
        BadgeMetric.COMMENTS_WRITTEN -> 0
        BadgeMetric.REACTIONS_GIVEN -> 1
        else -> 0
    }

    val naturalBadgeComparator: Comparator<EvaluatedBadge> =
        compareBy<EvaluatedBadge>(
            { it.definition.series.sortOrder },
            { subMetricOrder(it.definition.metric) },
            { it.definition.target },
            { it.definition.rarity.sortOrder },
            { it.definition.title }
        )

    fun groupedBySeries(list: List<EvaluatedBadge>): Map<BadgeSeries, List<EvaluatedBadge>> {
        return list
            .sortedWith(naturalBadgeComparator)
            .groupBy { it.definition.series }
            .toSortedMap(compareBy { it.sortOrder })
    }

    fun computeShowcaseBadges(stats: GlobalMemberStats): List<MemoryBadgeDefinition> {
        val evaluated = evaluateAll(stats)
        val unlockedMap = evaluated.filter { it.isUnlocked }.associateBy { it.definition.id }
        val chosen = stats.selectedBadgeIds.mapNotNull { unlockedMap[it]?.definition }
        if (chosen.isNotEmpty()) return chosen.take(MAX_SHOWCASE_BADGES)
        return evaluated
            .filter { it.isUnlocked }
            .sortedWith(
                compareByDescending<EvaluatedBadge> { it.definition.rarity.sortOrder }
                    .thenByDescending { it.definition.target }
            )
            .take(MAX_SHOWCASE_BADGES)
            .map { it.definition }
    }

    fun computeGlobalStatsForDevice(
        deviceId: String,
        groups: List<GroupEntity>,
        allMembers: List<GroupMemberEntity>,
        allPosts: List<MomentPostEntity>,
        allComments: List<CommentEntity> = emptyList(),
        allReactions: List<ReactionEntity> = emptyList(),
        allAlbums: List<AlbumEntity> = emptyList(),
        localProfile: UserProfileEntity? = null,
        today: Long = DateScheduleUtils.todayEpochDay()
    ): GlobalMemberStats {
        val joinedGroups = groups.filter { it.pendingJoinState == "JOINED" }
        val groupMap = joinedGroups.associateBy { it.id }

        val memberRows = allMembers.filter { it.deviceId == deviceId && it.role == MemberRole.ACTIVE }
        val userPosts = allPosts.filter { it.authorDeviceId == deviceId }

        var currentBestStreak = 0
        var longestBestStreak = 0
        var totalMemoryPoints = 0

        val postsByGroup = userPosts.groupBy { it.groupId }
        joinedGroups.forEach { group ->
            val groupPosts = postsByGroup[group.id].orEmpty()
            if (groupPosts.isNotEmpty()) {
                val days = groupPosts.map { it.cycleDateEpochDay }.toSet()
                val rhythm = DateScheduleUtils.calculateMemberRhythm(group.scheduleDaysCsv, days, today)
                if (rhythm.currentStreak > currentBestStreak) currentBestStreak = rhythm.currentStreak
                if (rhythm.longestStreak > longestBestStreak) longestBestStreak = rhythm.longestStreak
                totalMemoryPoints += rhythm.totalDueDaysHit + (groupPosts.size - rhythm.totalDueDaysHit).coerceAtLeast(0)
            }
        }

        val photosCount = userPosts.count { it.mediaType == MediaKind.IMAGE }
        val videosCount = userPosts.count { it.mediaType == MediaKind.VIDEO }
        val captionsCount = userPosts.count { it.caption.isNotBlank() }

        // Geo stats
        val distinctPlaces = userPosts
            .mapNotNull { it.locationName?.trim()?.lowercase()?.takeIf(String::isNotEmpty) }
            .toSet().size
        val countryCodes = userPosts.mapNotNull { BadgeGeoUtils.resolveCountryCode(it) }.toSet()
        val continentCodes = countryCodes.mapNotNull { BadgeGeoUtils.resolveContinent(it) }.toSet()
        val hasNorth = userPosts.any { (it.latitude ?: 0.0) > 0.5 }
        val hasSouth = userPosts.any { (it.latitude ?: 0.0) < -0.5 }
        val hemispheres = (if (hasNorth) 1 else 0) + (if (hasSouth) 1 else 0)
        val farMeridian = if (userPosts.any { val lon = it.longitude; lon != null && kotlin.math.abs(lon) >= 100.0 }) 1 else 0
        val maxDistanceKm = BadgeGeoUtils.maxDistanceKm(userPosts)

        // Time-of-day & season stats
        val cal = Calendar.getInstance()
        var earlyBird = 0
        var goldenHour = 0
        var nightOwl = 0
        var weekendPosts = 0
        var sundayPosts = 0
        var spring = 0
        var summer = 0
        var autumn = 0
        var winter = 0
        userPosts.forEach { post ->
            cal.timeInMillis = post.createdAt
            val hour = cal.get(Calendar.HOUR_OF_DAY)
            val dow = cal.get(Calendar.DAY_OF_WEEK)
            val month = cal.get(Calendar.MONTH) + 1 // 1..12
            if (hour in 5..7) earlyBird++
            if (hour in 17..19) goldenHour++
            if (hour >= 22 || hour <= 4) nightOwl++
            if (dow == Calendar.SATURDAY || dow == Calendar.SUNDAY) weekendPosts++
            if (dow == Calendar.SUNDAY) sundayPosts++
            when (month) {
                3, 4, 5 -> spring++
                6, 7, 8 -> summer++
                9, 10, 11 -> autumn++
                else -> winter++
            }
        }
        val distinctSeasons = listOf(spring, summer, autumn, winter).count { it > 0 }

        val albumsCreated = allAlbums.count { it.createdByDeviceId == deviceId }
        val commentsWritten = allComments.count { it.authorDeviceId == deviceId }
        val reactionsGiven = allReactions.count { it.authorDeviceId == deviceId }

        // Fallback/max merge with synced values from remote devices
        val syncedBestStreak = memberRows.maxOfOrNull { it.globalBestStreak } ?: 0
        val syncedMemoryPoints = memberRows.maxOfOrNull { it.globalMemoryPoints } ?: 0
        val syncedTotalMoments = memberRows.maxOfOrNull { it.globalTotalMoments } ?: 0
        val syncedGroupCount = memberRows.maxOfOrNull { it.globalGroupCount } ?: 0
        val syncedCountriesCount = memberRows.maxOfOrNull { it.globalCountriesCount } ?: 0
        val syncedContinentsCount = memberRows.maxOfOrNull { it.globalContinentsCount } ?: 0
        val syncedPlacesCount = memberRows.maxOfOrNull { it.globalPlacesCount } ?: 0
        val syncedJoinedAt = memberRows.mapNotNull { it.memberSinceEpochMillis.takeIf { ts -> ts > 0L } }.minOrNull()

        val earliestJoinMillis = listOfNotNull(
            localProfile?.takeIf { it.deviceId == deviceId }?.createdAt,
            syncedJoinedAt,
            memberRows.map { it.joinedAt }.minOrNull(),
            userPosts.map { it.createdAt }.minOrNull()
        ).minOrNull() ?: System.currentTimeMillis()

        val daysActive = (today - DateScheduleUtils.epochDayFromMillis(earliestJoinMillis)).toInt().coerceAtLeast(0)

        val localGroupCount = (memberRows.map { it.groupId }.toSet() + postsByGroup.keys.filter { it in groupMap }).size
            .coerceAtLeast(if (localProfile?.deviceId == deviceId) joinedGroups.size else 1)

        val selectedCsv = when {
            localProfile?.deviceId == deviceId -> localProfile.selectedBadgesCsv
            else -> memberRows.firstOrNull { it.selectedBadgesCsv.isNotBlank() }?.selectedBadgesCsv.orEmpty()
        }

        return GlobalMemberStats(
            currentBestStreak = maxOf(currentBestStreak, syncedBestStreak),
            longestBestStreak = maxOf(longestBestStreak, currentBestStreak, syncedBestStreak),
            memoryPoints = maxOf(totalMemoryPoints, syncedMemoryPoints),
            totalMoments = maxOf(userPosts.size, syncedTotalMoments),
            totalPhotos = photosCount,
            totalVideos = videosCount,
            groupCount = maxOf(localGroupCount, syncedGroupCount),
            placesCount = maxOf(distinctPlaces, syncedPlacesCount),
            countriesCount = maxOf(countryCodes.size, syncedCountriesCount),
            continentsCount = maxOf(continentCodes.size, syncedContinentsCount),
            hemispheresCount = hemispheres,
            farMeridianCount = farMeridian,
            maxDistanceKm = maxDistanceKm,
            earlyBirdCount = earlyBird,
            goldenHourCount = goldenHour,
            nightOwlCount = nightOwl,
            weekendPostsCount = weekendPosts,
            sundayPostsCount = sundayPosts,
            springPostsCount = spring,
            summerPostsCount = summer,
            autumnPostsCount = autumn,
            winterPostsCount = winter,
            distinctSeasonsCount = distinctSeasons,
            captionsCount = captionsCount,
            albumsCreatedCount = albumsCreated,
            commentsWrittenCount = commentsWritten,
            reactionsGivenCount = reactionsGiven,
            daysSinceJoined = daysActive,
            joinedAtMillis = earliestJoinMillis,
            selectedBadgeIds = parseSelectedBadgeIds(selectedCsv)
        )
    }
}
