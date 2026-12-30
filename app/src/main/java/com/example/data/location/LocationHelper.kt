package com.example.data.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class PlaceSelection(
    val name: String,
    val detail: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val countryCode: String? = null
)

object LocationHelper {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    suspend fun searchPlaces(rawQuery: String): List<PlaceSelection> = withContext(Dispatchers.IO) {
        val query = rawQuery.trim()
        if (query.length < 2) return@withContext emptyList()
        runCatching {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val url = "https://nominatim.openstreetmap.org/search?q=$encoded&format=json&addressdetails=1&limit=6&accept-language=de"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "OnceAWeek-Android/1.0")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext emptyList()
                val body = resp.body?.string().orEmpty()
                val arr = JSONArray(body)
                val out = mutableListOf<PlaceSelection>()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val lat = obj.optString("lat").toDoubleOrNull()
                    val lon = obj.optString("lon").toDoubleOrNull()
                    val displayName = obj.optString("display_name")
                    val shortName = formatShortName(obj, displayName)
                    val detail = displayName
                        .split(",")
                        .map { it.trim() }
                        .filter { it.isNotBlank() && !it.equals(shortName, ignoreCase = true) }
                        .take(2)
                        .joinToString(", ")
                    val cc = obj.optJSONObject("address")?.optString("country_code")?.trim()?.uppercase()?.takeIf { it.length == 2 }
                    out.add(
                        PlaceSelection(
                            name = shortName,
                            detail = detail,
                            latitude = lat,
                            longitude = lon,
                            countryCode = cc
                        )
                    )
                }
                out
            }
        }.getOrDefault(emptyList())
    }

    suspend fun reverseGeocode(latitude: Double, longitude: Double): PlaceSelection = withContext(Dispatchers.IO) {
        runCatching {
            val url = "https://nominatim.openstreetmap.org/reverse?lat=$latitude&lon=$longitude&format=json&addressdetails=1&accept-language=de"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "OnceAWeek-Android/1.0")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext PlaceSelection(
                        name = "Aktueller Ort",
                        latitude = latitude,
                        longitude = longitude
                    )
                }
                val obj = JSONObject(resp.body?.string().orEmpty())
                val displayName = obj.optString("display_name")
                val shortName = formatShortName(obj, displayName)
                val detail = displayName
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotBlank() && !it.equals(shortName, ignoreCase = true) }
                    .take(2)
                    .joinToString(", ")
                val cc = obj.optJSONObject("address")?.optString("country_code")?.trim()?.uppercase()?.takeIf { it.length == 2 }
                PlaceSelection(
                    name = shortName.ifBlank { "Aktueller Ort" },
                    detail = detail,
                    latitude = latitude,
                    longitude = longitude,
                    countryCode = cc
                )
            }
        }.getOrDefault(
            PlaceSelection(
                name = "Aktueller Ort",
                latitude = latitude,
                longitude = longitude
            )
        )
    }

    @SuppressLint("MissingPermission")
    fun getBestLastKnownLocation(context: Context): Location? {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        return providers.mapNotNull { provider ->
            runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
        }.maxByOrNull { it.time }
    }

    private fun formatShortName(obj: JSONObject, fallbackDisplayName: String): String {
        val named = obj.optString("name").trim()
        val addr = obj.optJSONObject("address")
        val city = addr?.optString("city")
            ?.ifBlank { addr.optString("town") }
            ?.ifBlank { addr.optString("village") }
            ?.ifBlank { addr.optString("municipality") }
            .orEmpty()
            .trim()
        return when {
            named.isNotBlank() && city.isNotBlank() && !named.equals(city, ignoreCase = true) -> "$named, $city"
            named.isNotBlank() -> named
            city.isNotBlank() -> city
            else -> fallbackDisplayName.substringBefore(",").trim().ifBlank { "Ort" }
        }
    }
}
