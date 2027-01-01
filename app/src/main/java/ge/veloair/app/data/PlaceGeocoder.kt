package ge.veloair.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class GeoPlaceResult(
    val displayNameKa: String,
    val subtitleKa: String,
    val lat: Double,
    val lon: Double
)

object PlaceGeocoder {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    suspend fun searchInGeorgia(query: String): List<GeoPlaceResult> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@withContext emptyList()
        val encoded = URLEncoder.encode(trimmed, "UTF-8")
        val url = "https://nominatim.openstreetmap.org/search" +
            "?q=$encoded&format=jsonv2&countrycodes=ge&limit=6&addressdetails=1&accept-language=ka"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "VeloAirGeorgia/1.3 (Android; air quality app)")
            .build()
        runCatching {
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use emptyList()
                val body = resp.body?.string() ?: return@use emptyList()
                val arr = JSONArray(body)
                val list = mutableListOf<GeoPlaceResult>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val lat = obj.optString("lat").toDoubleOrNull() ?: continue
                    val lon = obj.optString("lon").toDoubleOrNull() ?: continue
                    val name = obj.optString("name", "").trim()
                    val full = obj.optString("display_name", "").trim()
                    val parts = full.split(",").map { it.trim() }.filter { it.isNotBlank() }
                    val title = name.ifBlank { parts.firstOrNull() ?: trimmed }
                    val sub = parts.drop(1).take(2).joinToString(", ")
                    list.add(GeoPlaceResult(title, sub, lat, lon))
                }
                list
            }
        }.getOrDefault(emptyList())
    }

    suspend fun reverseGeocodeKa(lat: Double, lon: Double): String? = withContext(Dispatchers.IO) {
        val url = "https://nominatim.openstreetmap.org/reverse" +
            "?lat=$lat&lon=$lon&format=jsonv2&zoom=18&addressdetails=1&accept-language=ka"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "VeloAirGeorgia/1.3 (Android; air quality app)")
            .build()
        runCatching {
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val body = resp.body?.string() ?: return@use null
                val obj = JSONObject(body)
                val name = obj.optString("name", "").trim()
                val addr = obj.optJSONObject("address")
                val road = addr?.optString("road", "")?.trim().orEmpty()
                val house = addr?.optString("house_number", "")?.trim().orEmpty()
                val suburb = addr?.optString("suburb", "")?.trim().orEmpty()
                    .ifBlank { addr?.optString("neighbourhood", "")?.trim().orEmpty() }
                val city = addr?.optString("city", "")?.trim().orEmpty()
                    .ifBlank { addr?.optString("town", "")?.trim().orEmpty() }
                    .ifBlank { addr?.optString("village", "")?.trim().orEmpty() }

                val parts = mutableListOf<String>()
                if (name.isNotBlank() && name != road) parts.add(name)
                if (road.isNotBlank()) {
                    parts.add(if (house.isNotBlank()) "$road №$house" else road)
                }
                if (suburb.isNotBlank() && !parts.contains(suburb)) parts.add(suburb)
                if (city.isNotBlank() && parts.size < 2) parts.add(city)

                parts.joinToString(", ").ifBlank {
                    obj.optString("display_name", "").split(",").take(2).joinToString(", ").trim()
                }.ifBlank { null }
            }
        }.getOrNull()
    }
}
