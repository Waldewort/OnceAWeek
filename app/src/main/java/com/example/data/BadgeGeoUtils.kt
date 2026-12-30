package com.example.data

import com.example.data.local.MomentPostEntity
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Offline country / continent / travel-distance helpers for geo badges.
 * Relies on Nominatim ISO-2 countryCode when present and falls back to explicit
 * country names inside locationName (never guessing border countries blindly).
 */
object BadgeGeoUtils {

    private val countryNameToIso: Map<String, String> = mapOf(
        // Europe
        "deutschland" to "DE", "germany" to "DE", "berlin" to "DE", "münchen" to "DE", "hamburg" to "DE", "köln" to "DE", "frankfurt" to "DE",
        "österreich" to "AT", "austria" to "AT", "wien" to "AT", "salzburg" to "AT", "innsbruck" to "AT",
        "schweiz" to "CH", "switzerland" to "CH", "zürich" to "CH", "genf" to "CH", "bern" to "CH", "basel" to "CH",
        "frankreich" to "FR", "france" to "FR", "paris" to "FR", "lyon" to "FR", "nizza" to "FR", "marseille" to "FR",
        "italien" to "IT", "italy" to "IT", "rom" to "IT", "rome" to "IT", "mailand" to "IT", "venedig" to "IT", "florenz" to "IT", "neapel" to "IT",
        "spanien" to "ES", "spain" to "ES", "madrid" to "ES", "barcelona" to "ES", "mallorca" to "ES", "sevilla" to "ES", "valencia" to "ES",
        "portugal" to "PT", "lissabon" to "PT", "lisbon" to "PT", "porto" to "PT",
        "niederlande" to "NL", "holland" to "NL", "netherlands" to "NL", "amsterdam" to "NL", "rotterdam" to "NL",
        "belgien" to "BE", "belgium" to "BE", "brüssel" to "BE", "antwerpen" to "BE", "brügge" to "BE",
        "luxemburg" to "LU", "luxembourg" to "LU",
        "dänemark" to "DK", "denmark" to "DK", "kopenhagen" to "DK",
        "schweden" to "SE", "sweden" to "SE", "stockholm" to "SE", "göteborg" to "SE",
        "norwegen" to "NO", "norway" to "NO", "oslo" to "NO", "bergen" to "NO", "tromsø" to "NO",
        "finnland" to "FI", "finland" to "FI", "helsinki" to "FI",
        "island" to "IS", "iceland" to "IS", "reykjavik" to "IS",
        "großbritannien" to "GB", "england" to "GB", "schottland" to "GB", "wales" to "GB", "uk" to "GB", "united kingdom" to "GB", "london" to "GB", "edinburgh" to "GB",
        "irland" to "IE", "ireland" to "IE", "dublin" to "IE",
        "polen" to "PL", "poland" to "PL", "warschau" to "PL", "krakau" to "PL", "danzig" to "PL",
        "tschechien" to "CZ", "czech" to "CZ", "czechia" to "CZ", "prag" to "CZ", "prague" to "CZ",
        "slowakei" to "SK", "slovakia" to "SK", "bratislava" to "SK",
        "ungarn" to "HU", "hungary" to "HU", "budapest" to "HU",
        "kroatien" to "HR", "croatia" to "HR", "split" to "HR", "dubrovnik" to "HR", "zagreb" to "HR",
        "slowenien" to "SI", "slovenia" to "SI", "ljubljana" to "SI",
        "griechenland" to "GR", "greece" to "GR", "athen" to "GR", "santorini" to "GR", "kreta" to "GR",
        "türkei" to "TR", "turkey" to "TR", "türkiye" to "TR", "istanbul" to "TR", "antalya" to "TR",
        "rumänien" to "RO", "romania" to "RO", "bukarest" to "RO",
        "bulgarien" to "BG", "bulgaria" to "BG", "sofia" to "BG",
        "serbien" to "RS", "serbia" to "RS", "belgrad" to "RS",
        "bosnien" to "BA", "montenegro" to "ME", "albanien" to "AL", "albania" to "AL",
        "estland" to "EE", "lettland" to "LV", "litauen" to "LT",
        "malta" to "MT", "zypern" to "CY", "cyprus" to "CY",
        "ukraine" to "UA", "russland" to "RU", "russia" to "RU",
        "monaco" to "MC", "andorra" to "AD", "liechtenstein" to "LI", "vatikan" to "VA",
        // Americas
        "usa" to "US", "vereinigte staaten" to "US", "united states" to "US", "new york" to "US", "los angeles" to "US", "san francisco" to "US", "miami" to "US", "chicago" to "US",
        "kanada" to "CA", "canada" to "CA", "toronto" to "CA", "vancouver" to "CA", "montreal" to "CA",
        "mexiko" to "MX", "mexico" to "MX", "cancún" to "MX",
        "brasilien" to "BR", "brazil" to "BR", "rio" to "BR",
        "argentinien" to "AR", "argentina" to "AR", "buenos aires" to "AR",
        "chile" to "CL", "peru" to "PE", "kolumbien" to "CO", "colombia" to "CO",
        "costa rica" to "CR", "kuba" to "CU", "cuba" to "CU", "ecuador" to "EC", "bolivien" to "BO", "uruguay" to "UY", "panama" to "PA",
        // Asia
        "japan" to "JP", "tokio" to "JP", "tokyo" to "JP", "kyoto" to "JP", "osaka" to "JP",
        "südkorea" to "KR", "korea" to "KR", "seoul" to "KR",
        "china" to "CN", "peking" to "CN", "beijing" to "CN", "shanghai" to "CN", "hongkong" to "CN",
        "thailand" to "TH", "bangkok" to "TH", "phuket" to "TH", "chiang mai" to "TH",
        "vietnam" to "VN", "hanoi" to "VN",
        "indonesien" to "ID", "indonesia" to "ID", "bali" to "ID", "jakarta" to "ID",
        "singapur" to "SG", "singapore" to "SG",
        "malaysia" to "MY", "kuala lumpur" to "MY",
        "philippinen" to "PH", "philippines" to "PH",
        "indien" to "IN", "india" to "IN", "mumbai" to "IN", "delhi" to "IN",
        "nepal" to "NP", "sri lanka" to "LK", "taiwan" to "TW", "kambodscha" to "KH", "laos" to "LA",
        "vae" to "AE", "dubai" to "AE", "abu dhabi" to "AE", "israel" to "IL", "jordanien" to "JO", "oman" to "OM", "katar" to "QA",
        // Africa
        "ägypten" to "EG", "egypt" to "EG", "kairo" to "EG",
        "marokko" to "MA", "morocco" to "MA", "marrakesch" to "MA",
        "tunesien" to "TN", "tunisia" to "TN",
        "südafrika" to "ZA", "south africa" to "ZA", "kapstadt" to "ZA", "cape town" to "ZA",
        "kenia" to "KE", "kenya" to "KE", "tansania" to "TZ", "tanzania" to "TZ", "sansibar" to "TZ",
        "namibia" to "NA", "botswana" to "BW", "madagaskar" to "MG", "mauritius" to "MU", "seychellen" to "SC",
        // Oceania
        "australien" to "AU", "australia" to "AU", "sydney" to "AU", "melbourne" to "AU",
        "neuseeland" to "NZ", "new zealand" to "NZ", "auckland" to "NZ",
        "fidschi" to "FJ", "fiji" to "FJ"
    )

    private val isoToContinent: Map<String, String> = buildMap {
        listOf(
            "DE", "AT", "CH", "FR", "IT", "ES", "PT", "NL", "BE", "LU", "DK", "SE", "NO", "FI", "IS",
            "GB", "IE", "PL", "CZ", "SK", "HU", "HR", "SI", "GR", "RO", "BG", "RS", "BA", "ME", "AL",
            "EE", "LV", "LT", "MT", "CY", "UA", "RU", "MC", "AD", "LI", "VA", "SM", "MD", "MK", "BY", "XK"
        ).forEach { put(it, "EU") }

        listOf("US", "CA", "MX", "CR", "CU", "PA", "GT", "BZ", "HN", "SV", "NI", "JM", "DO", "HT", "BS", "BB", "TT")
            .forEach { put(it, "NA") }

        listOf("BR", "AR", "CL", "PE", "CO", "EC", "BO", "UY", "PY", "VE", "GY", "SR")
            .forEach { put(it, "SA") }

        listOf(
            "JP", "KR", "CN", "TH", "VN", "ID", "SG", "MY", "PH", "IN", "NP", "LK", "TW", "KH", "LA",
            "AE", "IL", "JO", "OM", "QA", "TR", "SA", "KW", "BH", "GE", "AM", "AZ", "KZ", "UZ", "MN", "MM", "BN", "MV", "BT"
        ).forEach { put(it, "AS") }

        listOf("EG", "MA", "TN", "ZA", "KE", "TZ", "NA", "BW", "MG", "MU", "SC", "DZ", "NG", "GH", "ET", "SN", "CV", "UG", "RW", "ZW", "ZM", "MZ")
            .forEach { put(it, "AF") }

        listOf("AU", "NZ", "FJ", "PG", "WS", "TO", "VU", "PF")
            .forEach { put(it, "OC") }
    }

    fun resolveCountryCode(post: MomentPostEntity): String? {
        post.countryCode?.trim()?.uppercase()?.takeIf { it.length == 2 }?.let { return it }
        val text = post.locationName?.lowercase()?.trim() ?: return null
        if (text.isEmpty()) return null
        val parts = text.split(",", "-", "/", "•").map { it.trim() }
        // Check exact tokens first (most reliable)
        parts.forEach { part ->
            countryNameToIso[part]?.let { return it }
        }
        // Fallback: check word-boundary match for longer known names
        for ((keyword, iso) in countryNameToIso) {
            if (keyword.length >= 4 && Regex("\\b${Regex.escape(keyword)}\\b").containsMatchIn(text)) {
                return iso
            }
        }
        return null
    }

    fun resolveContinent(countryCode: String): String? = isoToContinent[countryCode.uppercase()]

    fun maxDistanceKm(posts: List<MomentPostEntity>): Int {
        val coords = posts.mapNotNull { p ->
            val lat = p.latitude
            val lon = p.longitude
            if (lat != null && lon != null) lat to lon else null
        }
        if (coords.size < 2) return 0
        // Cap quadratic scan for large archives cleanly by sampling extremes + recent points
        val sample = if (coords.size <= 120) coords else buildList {
            add(coords.minBy { it.first })
            add(coords.maxBy { it.first })
            add(coords.minBy { it.second })
            add(coords.maxBy { it.second })
            addAll(coords.take(80))
        }.distinct()
        var maxKm = 0.0
        for (i in sample.indices) {
            for (j in i + 1 until sample.size) {
                val d = haversineKm(sample[i].first, sample[i].second, sample[j].first, sample[j].second)
                if (d > maxKm) maxKm = d
            }
        }
        return maxKm.toInt()
    }

    private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }
}
