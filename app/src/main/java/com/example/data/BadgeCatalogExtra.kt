package com.example.data

/**
 * 80 additional OnceAWeek badges (combined with the 20 core badges = 100 total).
 * All badges are evaluated from real local & synced activity data.
 */
object BadgeCatalogExtra {
    val badges: List<MemoryBadgeDefinition> = listOf(
        // 1. Moments & Fotokunst (+6)
        MemoryBadgeDefinition("moments_5", "Foto-Funke", "5 Momente geteilt", BadgeRarity.COMMON, BadgeCategory.MOMENTS, "📸", BadgeMetric.MOMENTS, 5),
        MemoryBadgeDefinition("moments_75", "Album-Meister", "75 Momente geteilt", BadgeRarity.EPIC, BadgeCategory.MOMENTS, "📚", BadgeMetric.MOMENTS, 75),
        MemoryBadgeDefinition("moments_150", "Silberne Kamera", "150 Momente geteilt", BadgeRarity.EPIC, BadgeCategory.MOMENTS, "📷", BadgeMetric.MOMENTS, 150),
        MemoryBadgeDefinition("moments_250", "Goldene Linse", "250 Momente geteilt", BadgeRarity.LEGENDARY, BadgeCategory.MOMENTS, "✨", BadgeMetric.MOMENTS, 250),
        MemoryBadgeDefinition("moments_365", "Ein Jahr in Bildern", "365 Momente geteilt", BadgeRarity.LEGENDARY, BadgeCategory.MOMENTS, "🗓️", BadgeMetric.MOMENTS, 365),
        MemoryBadgeDefinition("moments_500", "Lebendes Archiv", "500 Momente geteilt", BadgeRarity.LEGENDARY, BadgeCategory.MOMENTS, "🏛️", BadgeMetric.MOMENTS, 500),

        // 2. Videos & Filmrolle (+6)
        MemoryBadgeDefinition("videos_1", "Erste Szene", "1. Video geteilt", BadgeRarity.COMMON, BadgeCategory.MOMENTS, "🎬", BadgeMetric.VIDEOS, 1),
        MemoryBadgeDefinition("videos_5", "Kurzfilm-Fan", "5 Videos geteilt", BadgeRarity.COMMON, BadgeCategory.MOMENTS, "📹", BadgeMetric.VIDEOS, 5),
        MemoryBadgeDefinition("videos_15", "Regisseur", "15 Videos geteilt", BadgeRarity.RARE, BadgeCategory.MOMENTS, "🎥", BadgeMetric.VIDEOS, 15),
        MemoryBadgeDefinition("videos_30", "Kino-Auge", "30 Videos geteilt", BadgeRarity.EPIC, BadgeCategory.MOMENTS, "🍿", BadgeMetric.VIDEOS, 30),
        MemoryBadgeDefinition("videos_60", "Filmrolle", "60 Videos geteilt", BadgeRarity.EPIC, BadgeCategory.MOMENTS, "🎞️", BadgeMetric.VIDEOS, 60),
        MemoryBadgeDefinition("videos_100", "Oscar-Reif", "100 Videos geteilt", BadgeRarity.LEGENDARY, BadgeCategory.MOMENTS, "🏆", BadgeMetric.VIDEOS, 100),

        // 3. Fotos pur (+4)
        MemoryBadgeDefinition("photos_1", "Klick!", "1. Foto geteilt", BadgeRarity.COMMON, BadgeCategory.MOMENTS, "📸", BadgeMetric.PHOTOS, 1),
        MemoryBadgeDefinition("photos_20", "Polaroid-Stapel", "20 Fotos geteilt", BadgeRarity.RARE, BadgeCategory.MOMENTS, "🖼️", BadgeMetric.PHOTOS, 20),
        MemoryBadgeDefinition("photos_100", "Dunkelkammer", "100 Fotos geteilt", BadgeRarity.EPIC, BadgeCategory.MOMENTS, "🕯️", BadgeMetric.PHOTOS, 100),
        MemoryBadgeDefinition("photos_250", "Analog-Legende", "250 Fotos geteilt", BadgeRarity.LEGENDARY, BadgeCategory.MOMENTS, "👑", BadgeMetric.PHOTOS, 250),

        // 4. Gipfel-Streaks (+6)
        MemoryBadgeDefinition("streak_2", "Zweiter Schritt", "Höchste Serie: 2 Sendetage", BadgeRarity.COMMON, BadgeCategory.STREAKS, "🥾", BadgeMetric.BEST_STREAK, 2),
        MemoryBadgeDefinition("streak_6", "Wanderpfad", "Höchste Serie: 6 Sendetage", BadgeRarity.COMMON, BadgeCategory.STREAKS, "🌲", BadgeMetric.BEST_STREAK, 6),
        MemoryBadgeDefinition("streak_8", "Bergkamm", "Höchste Serie: 8 Sendetage", BadgeRarity.RARE, BadgeCategory.STREAKS, "⛰️", BadgeMetric.BEST_STREAK, 8),
        MemoryBadgeDefinition("streak_18", "Alpenpass", "Höchste Serie: 18 Sendetage", BadgeRarity.RARE, BadgeCategory.STREAKS, "🏔️", BadgeMetric.BEST_STREAK, 18),
        MemoryBadgeDefinition("streak_36", "Nebelmeer", "Höchste Serie: 36 Sendetage", BadgeRarity.EPIC, BadgeCategory.STREAKS, "☁️", BadgeMetric.BEST_STREAK, 36),
        MemoryBadgeDefinition("streak_78", "Gletscher-König", "Höchste Serie: 78 Sendetage", BadgeRarity.LEGENDARY, BadgeCategory.STREAKS, "❄️", BadgeMetric.BEST_STREAK, 78),

        // 5. Memory Points (+6)
        MemoryBadgeDefinition("mp_1", "Erster Punkt", "1 Memory Point gesammelt", BadgeRarity.COMMON, BadgeCategory.STREAKS, "▲", BadgeMetric.MEMORY_POINTS, 1),
        MemoryBadgeDefinition("mp_5", "Kleine Höhe", "5 Memory Points gesammelt", BadgeRarity.COMMON, BadgeCategory.STREAKS, "△", BadgeMetric.MEMORY_POINTS, 5),
        MemoryBadgeDefinition("mp_25", "Aussichtspunkt", "25 Memory Points gesammelt", BadgeRarity.RARE, BadgeCategory.STREAKS, "🔭", BadgeMetric.MEMORY_POINTS, 25),
        MemoryBadgeDefinition("mp_75", "Bergwacht", "75 Memory Points gesammelt", BadgeRarity.EPIC, BadgeCategory.STREAKS, "🛡️", BadgeMetric.MEMORY_POINTS, 75),
        MemoryBadgeDefinition("mp_150", "Matterhorn-Geist", "150 Memory Points gesammelt", BadgeRarity.LEGENDARY, BadgeCategory.STREAKS, "⛰️", BadgeMetric.MEMORY_POINTS, 150),
        MemoryBadgeDefinition("mp_250", "Everest-Legende", "250 Memory Points gesammelt", BadgeRarity.LEGENDARY, BadgeCategory.STREAKS, "👑", BadgeMetric.MEMORY_POINTS, 250),

        // 6. Länder & Weltreise (+7)
        MemoryBadgeDefinition("countries_1", "Heimat-Stempel", "Momente aus 1 Land", BadgeRarity.COMMON, BadgeCategory.TRAVEL, "🏳️", BadgeMetric.COUNTRIES_VISITED, 1),
        MemoryBadgeDefinition("countries_2", "Grenzübertritt", "Momente aus 2 Ländern", BadgeRarity.COMMON, BadgeCategory.TRAVEL, "🛂", BadgeMetric.COUNTRIES_VISITED, 2),
        MemoryBadgeDefinition("countries_3", "Dreiländereck", "Momente aus 3 Ländern", BadgeRarity.RARE, BadgeCategory.TRAVEL, "🚩", BadgeMetric.COUNTRIES_VISITED, 3),
        MemoryBadgeDefinition("countries_5", "5 Länder", "Momente aus 5 verschiedenen Ländern", BadgeRarity.RARE, BadgeCategory.TRAVEL, "✈️", BadgeMetric.COUNTRIES_VISITED, 5),
        MemoryBadgeDefinition("countries_10", "Reisepass voll", "Momente aus 10 Ländern", BadgeRarity.EPIC, BadgeCategory.TRAVEL, "📘", BadgeMetric.COUNTRIES_VISITED, 10),
        MemoryBadgeDefinition("countries_15", "Weltbürger", "Momente aus 15 Ländern", BadgeRarity.LEGENDARY, BadgeCategory.TRAVEL, "🌐", BadgeMetric.COUNTRIES_VISITED, 15),
        MemoryBadgeDefinition("countries_25", "Globus-Meister", "Momente aus 25 Ländern", BadgeRarity.LEGENDARY, BadgeCategory.TRAVEL, "👑", BadgeMetric.COUNTRIES_VISITED, 25),

        // 7. Orte & Karte (+6)
        MemoryBadgeDefinition("places_1", "Erste Stecknadel", "1 Ort auf der Karte markiert", BadgeRarity.COMMON, BadgeCategory.TRAVEL, "📌", BadgeMetric.PLACES_TAGGED, 1),
        MemoryBadgeDefinition("places_3", "Stadtplan", "3 Orte auf der Karte markiert", BadgeRarity.COMMON, BadgeCategory.TRAVEL, "🗺️", BadgeMetric.PLACES_TAGGED, 3),
        MemoryBadgeDefinition("places_10", "Pfadfinder", "10 Orte auf der Karte markiert", BadgeRarity.RARE, BadgeCategory.TRAVEL, "🧭", BadgeMetric.PLACES_TAGGED, 10),
        MemoryBadgeDefinition("places_25", "Kartograf", "25 Orte auf der Karte markiert", BadgeRarity.EPIC, BadgeCategory.TRAVEL, "📐", BadgeMetric.PLACES_TAGGED, 25),
        MemoryBadgeDefinition("places_50", "Atlas-Hüter", "50 Orte auf der Karte markiert", BadgeRarity.LEGENDARY, BadgeCategory.TRAVEL, "🌍", BadgeMetric.PLACES_TAGGED, 50),
        MemoryBadgeDefinition("places_100", "Kompass-Legende", "100 Orte auf der Karte markiert", BadgeRarity.LEGENDARY, BadgeCategory.TRAVEL, "⭐", BadgeMetric.PLACES_TAGGED, 100),

        // 8. Kontinente & Fernweh (+4)
        MemoryBadgeDefinition("continents_2", "Fernweh", "Momente auf 2 Kontinenten", BadgeRarity.RARE, BadgeCategory.TRAVEL, "🌏", BadgeMetric.CONTINENTS_VISITED, 2),
        MemoryBadgeDefinition("continents_3", "Drei Kontinente", "Momente auf 3 Kontinenten", BadgeRarity.EPIC, BadgeCategory.TRAVEL, "🌍", BadgeMetric.CONTINENTS_VISITED, 3),
        MemoryBadgeDefinition("continents_4", "Ozean-Überquerer", "Momente auf 4 Kontinenten", BadgeRarity.LEGENDARY, BadgeCategory.TRAVEL, "🚢", BadgeMetric.CONTINENTS_VISITED, 4),
        MemoryBadgeDefinition("continents_5", "Weltumrunder", "Momente auf 5 Kontinenten", BadgeRarity.LEGENDARY, BadgeCategory.TRAVEL, "🌎", BadgeMetric.CONTINENTS_VISITED, 5),

        // 9. Reise-Distanz & Spezial-Orte (+4)
        MemoryBadgeDefinition("hemispheres_2", "Äquator-Sprung", "Auf Nord- & Südhalbkugel geteilt", BadgeRarity.EPIC, BadgeCategory.TRAVEL, "🌐", BadgeMetric.HEMISPHERES, 2),
        MemoryBadgeDefinition("far_meridian", "Meridian-Reise", "Ort über 100° Ost oder West geteilt", BadgeRarity.RARE, BadgeCategory.TRAVEL, "🧭", BadgeMetric.FAR_MERIDIAN, 1),
        MemoryBadgeDefinition("distance_1000km", "1.000 km Reise", "1.000 km zwischen zwei Orten", BadgeRarity.RARE, BadgeCategory.TRAVEL, "🚄", BadgeMetric.MAX_DISTANCE_KM, 1000),
        MemoryBadgeDefinition("distance_5000km", "Langstrecke", "5.000 km zwischen zwei Orten", BadgeRarity.EPIC, BadgeCategory.TRAVEL, "🛫", BadgeMetric.MAX_DISTANCE_KM, 5000),

        // 10. Treue & Jubiläum (+6)
        MemoryBadgeDefinition("days_1", "Tag Eins", "1 Tag bei OnceAWeek", BadgeRarity.COMMON, BadgeCategory.TIME, "🌅", BadgeMetric.DAYS_ACTIVE, 1),
        MemoryBadgeDefinition("days_7", "Erste Woche", "Seit 7 Tagen dabei", BadgeRarity.COMMON, BadgeCategory.TIME, "📅", BadgeMetric.DAYS_ACTIVE, 7),
        MemoryBadgeDefinition("days_90", "Ein Quartal", "Seit 90 Tagen dabei", BadgeRarity.RARE, BadgeCategory.TIME, "⏳", BadgeMetric.DAYS_ACTIVE, 90),
        MemoryBadgeDefinition("days_180", "Halbes Jahr", "Seit 180 Tagen dabei", BadgeRarity.RARE, BadgeCategory.TIME, "🗓️", BadgeMetric.DAYS_ACTIVE, 180),
        MemoryBadgeDefinition("days_500", "500 Tage", "Seit 500 Tagen dabei", BadgeRarity.EPIC, BadgeCategory.TIME, "🎖️", BadgeMetric.DAYS_ACTIVE, 500),
        MemoryBadgeDefinition("days_1095", "3 Jahre dabei", "Seit 3 Jahren dabei", BadgeRarity.LEGENDARY, BadgeCategory.TIME, "👑", BadgeMetric.DAYS_ACTIVE, 1095),

        // 11. Gruppen (+4)
        MemoryBadgeDefinition("groups_1", "Angekommen", "In der 1. Gruppe aktiv", BadgeRarity.COMMON, BadgeCategory.COMMUNITY, "🚪", BadgeMetric.GROUP_COUNT, 1),
        MemoryBadgeDefinition("groups_3", "Kleine Gruppe", "Mitglied in 3 Gruppen", BadgeRarity.RARE, BadgeCategory.COMMUNITY, "👥", BadgeMetric.GROUP_COUNT, 3),
        MemoryBadgeDefinition("groups_8", "Netzwerker", "Mitglied in 8 Gruppen", BadgeRarity.EPIC, BadgeCategory.COMMUNITY, "🕸️", BadgeMetric.GROUP_COUNT, 8),
        MemoryBadgeDefinition("groups_10", "Gruppen-Gründer", "Mitglied in 10 Gruppen", BadgeRarity.LEGENDARY, BadgeCategory.COMMUNITY, "🏰", BadgeMetric.GROUP_COUNT, 10),

        // 12. Tageszeiten & Lichtstimmungen (+6)
        MemoryBadgeDefinition("early_bird_1", "Frühaufsteher", "Moment zwischen 5 und 8 Uhr", BadgeRarity.COMMON, BadgeCategory.TIME, "🌄", BadgeMetric.EARLY_BIRD, 1),
        MemoryBadgeDefinition("golden_hour_5", "Goldene Stunde", "5 Momente von 17 bis 20 Uhr", BadgeRarity.RARE, BadgeCategory.TIME, "🌇", BadgeMetric.GOLDEN_HOUR, 5),
        MemoryBadgeDefinition("night_owl_1", "Nachtschwärmer", "Moment zwischen 22 und 5 Uhr", BadgeRarity.COMMON, BadgeCategory.TIME, "🌙", BadgeMetric.NIGHT_OWL, 1),
        MemoryBadgeDefinition("night_owl_10", "Sternenhimmel", "10 Momente bei Nacht", BadgeRarity.RARE, BadgeCategory.TIME, "✨", BadgeMetric.NIGHT_OWL, 10),
        MemoryBadgeDefinition("weekend_5", "Wochenend-Held", "5 Momente am Wochenende", BadgeRarity.COMMON, BadgeCategory.TIME, "☕", BadgeMetric.WEEKEND_POSTS, 5),
        MemoryBadgeDefinition("sunday_10", "Sonntagskind", "10 Momente an Sonntagen", BadgeRarity.RARE, BadgeCategory.TIME, "☀️", BadgeMetric.SUNDAY_POSTS, 10),

        // 13. Jahreszeiten (+5)
        MemoryBadgeDefinition("season_spring", "Frühlingsgruß", "Moment im Frühling geteilt", BadgeRarity.COMMON, BadgeCategory.TIME, "🌸", BadgeMetric.SEASON_SPRING, 1),
        MemoryBadgeDefinition("season_summer", "Sommertraum", "Moment im Sommer geteilt", BadgeRarity.COMMON, BadgeCategory.TIME, "🏖️", BadgeMetric.SEASON_SUMMER, 1),
        MemoryBadgeDefinition("season_autumn", "Goldener Herbst", "Moment im Herbst geteilt", BadgeRarity.COMMON, BadgeCategory.TIME, "🍂", BadgeMetric.SEASON_AUTUMN, 1),
        MemoryBadgeDefinition("season_winter", "Winterzauber", "Moment im Winter geteilt", BadgeRarity.COMMON, BadgeCategory.TIME, "❄️", BadgeMetric.SEASON_WINTER, 1),
        MemoryBadgeDefinition("all_seasons", "Vier Jahreszeiten", "In Frühling, Sommer, Herbst & Winter", BadgeRarity.EPIC, BadgeCategory.TIME, "🌈", BadgeMetric.ALL_SEASONS, 4),

        // 14. Erzählkunst & Alben (+5)
        MemoryBadgeDefinition("caption_1", "Erste Worte", "1 Moment mit Beschreibung", BadgeRarity.COMMON, BadgeCategory.COMMUNITY, "✍️", BadgeMetric.CAPTIONS_WRITTEN, 1),
        MemoryBadgeDefinition("caption_15", "Geschichtenerzähler", "15 Momente mit Beschreibung", BadgeRarity.RARE, BadgeCategory.COMMUNITY, "📝", BadgeMetric.CAPTIONS_WRITTEN, 15),
        MemoryBadgeDefinition("albums_1", "Erstes Album", "1 Album erstellt", BadgeRarity.COMMON, BadgeCategory.COMMUNITY, "📔", BadgeMetric.ALBUMS_CREATED, 1),
        MemoryBadgeDefinition("albums_5", "Buchbinder", "5 Alben erstellt", BadgeRarity.RARE, BadgeCategory.COMMUNITY, "📚", BadgeMetric.ALBUMS_CREATED, 5),
        MemoryBadgeDefinition("albums_10", "Bibliothekar", "10 Alben erstellt", BadgeRarity.EPIC, BadgeCategory.COMMUNITY, "🏛️", BadgeMetric.ALBUMS_CREATED, 10),

        // 15. Gemeinschaft (+5)
        MemoryBadgeDefinition("comments_1", "Erster Kommentar", "1 Kommentar geschrieben", BadgeRarity.COMMON, BadgeCategory.COMMUNITY, "💬", BadgeMetric.COMMENTS_WRITTEN, 1),
        MemoryBadgeDefinition("comments_15", "Gesprächig", "15 Kommentare geschrieben", BadgeRarity.RARE, BadgeCategory.COMMUNITY, "💭", BadgeMetric.COMMENTS_WRITTEN, 15),
        MemoryBadgeDefinition("comments_50", "Gruppen-Stimme", "50 Kommentare geschrieben", BadgeRarity.EPIC, BadgeCategory.COMMUNITY, "📣", BadgeMetric.COMMENTS_WRITTEN, 50),
        MemoryBadgeDefinition("reactions_5", "Herzverteiler", "5 Reaktionen gegeben", BadgeRarity.COMMON, BadgeCategory.COMMUNITY, "❤️", BadgeMetric.REACTIONS_GIVEN, 5),
        MemoryBadgeDefinition("reactions_30", "Applaus-Meister", "30 Reaktionen gegeben", BadgeRarity.RARE, BadgeCategory.COMMUNITY, "👏", BadgeMetric.REACTIONS_GIVEN, 30)
    )
}
