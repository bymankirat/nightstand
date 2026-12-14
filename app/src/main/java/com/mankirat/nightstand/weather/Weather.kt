package com.mankirat.nightstand.weather

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.mankirat.nightstand.data.Settings
import com.mankirat.nightstand.data.Store
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

enum class Sky { CLEAR, PARTLY, CLOUDY, FOG, DRIZZLE, RAIN, SNOW, STORM }

fun skyOf(code: Int): Sky = when (code) {
    0, 1 -> Sky.CLEAR
    2 -> Sky.PARTLY
    3 -> Sky.CLOUDY
    45, 48 -> Sky.FOG
    51, 53, 55, 56, 57 -> Sky.DRIZZLE
    61, 63, 65, 66, 67, 80, 81, 82 -> Sky.RAIN
    71, 73, 75, 77, 85, 86 -> Sky.SNOW
    95, 96, 99 -> Sky.STORM
    else -> Sky.CLOUDY
}

fun describe(code: Int): String = when (code) {
    0 -> "Clear"
    1 -> "Mainly clear"
    2 -> "Partly cloudy"
    3 -> "Overcast"
    45, 48 -> "Fog"
    51, 53, 55 -> "Drizzle"
    56, 57 -> "Freezing drizzle"
    61 -> "Light rain"
    63 -> "Rain"
    65 -> "Heavy rain"
    66, 67 -> "Freezing rain"
    71 -> "Light snow"
    73 -> "Snow"
    75 -> "Heavy snow"
    77 -> "Snow grains"
    80 -> "Light showers"
    81 -> "Showers"
    82 -> "Heavy showers"
    85, 86 -> "Snow showers"
    95 -> "Thunderstorm"
    96, 99 -> "Thunderstorm with hail"
    else -> "—"
}

data class Hour(val time: String, val temp: Double, val code: Int, val isDay: Boolean)
data class Day(val date: LocalDate, val code: Int, val max: Double, val min: Double, val rain: Int)
data class Place(val name: String, val region: String, val country: String, val lat: Double, val lon: Double)

data class Weather(
    val place: String,
    val fetchedAt: Long,
    val temp: Double,
    val feels: Double,
    val humidity: Int,
    val wind: Double,
    val code: Int,
    val isDay: Boolean,
    val uv: Double?,
    val sunrise: LocalTime?,
    val sunset: LocalTime?,
    val hours: List<Hour>,
    val days: List<Day>,
    val windUnit: String,
)

object Http {
    fun get(url: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 10_000
        c.readTimeout = 15_000
        c.setRequestProperty("User-Agent", "Nightstand/1.0 (Android)")
        try {
            val code = c.responseCode
            if (code !in 200..299) throw IOException("Weather service error $code")
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }
}

/**
 * Weather from Open-Meteo (open-meteo.com): free, no account and no API key needed.
 * The last answer is cached in a file so the screen shows weather instantly and offline.
 */
object WeatherRepo {
    private fun file(ctx: Context) = File(ctx.filesDir, "weather.json")

    fun cached(ctx: Context): Weather? = try {
        val f = file(ctx)
        if (f.exists()) parse(JSONObject(f.readText())) else null
    } catch (e: Exception) {
        null
    }

    suspend fun refresh(ctx: Context, s: Settings): Weather = withContext(Dispatchers.IO) {
        var lat = s.lat
        var lon = s.lon
        var place = s.cityName
        var have = s.hasPlace
        if (s.useDeviceLocation) {
            val loc = LocationHelper.location(ctx)
            if (loc != null) {
                lat = loc.latitude
                lon = loc.longitude
                place = LocationHelper.placeName(ctx, lat, lon) ?: "My location"
                have = true
                val fLat = lat
                val fLon = lon
                val fPlace = place
                Store(ctx).updateSettings { it.copy(lat = fLat, lon = fLon, cityName = fPlace, hasPlace = true) }
            }
        }
        if (!have) throw IllegalStateException("Choose a city in Settings")
        val units = if (s.fahrenheit) "&temperature_unit=fahrenheit&wind_speed_unit=mph" else ""
        val url = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=" + String.format(Locale.US, "%.4f", lat) +
            "&longitude=" + String.format(Locale.US, "%.4f", lon) +
            "&current=temperature_2m,apparent_temperature,relative_humidity_2m,weather_code,wind_speed_10m,is_day" +
            "&hourly=temperature_2m,weather_code,is_day" +
            "&daily=weather_code,temperature_2m_max,temperature_2m_min,sunrise,sunset,uv_index_max,precipitation_probability_max" +
            "&forecast_days=7&timezone=auto" + units
        val o = JSONObject(Http.get(url))
        o.put("_place", place)
        o.put("_fetched", System.currentTimeMillis())
        o.put("_f", s.fahrenheit)
        file(ctx).writeText(o.toString())
        parse(o)
    }

    fun parse(o: JSONObject): Weather {
        val off = ZoneOffset.ofTotalSeconds(o.optInt("utc_offset_seconds", 0))
        val nowLocal = LocalDateTime.now(off)
        val c = o.getJSONObject("current")
        val h = o.getJSONObject("hourly")
        val d = o.getJSONObject("daily")

        val key = nowLocal.toString().take(13)
        val ht = h.getJSONArray("time")
        val hTemp = h.getJSONArray("temperature_2m")
        val hCode = h.getJSONArray("weather_code")
        val hDay = h.optJSONArray("is_day")
        var start = 0
        while (start < ht.length() - 1 && ht.getString(start).take(13) < key) start++
        val hours = (start until minOf(start + 24, ht.length())).map { i ->
            Hour(ht.getString(i).substring(11, 16), hTemp.optDouble(i), hCode.optInt(i), (hDay?.optInt(i, 1) ?: 1) == 1)
        }

        val dt = d.getJSONArray("time")
        val today = nowLocal.toLocalDate()
        var di = 0
        while (di < dt.length() - 1 && LocalDate.parse(dt.getString(di)).isBefore(today)) di++
        val dCode = d.getJSONArray("weather_code")
        val dMax = d.getJSONArray("temperature_2m_max")
        val dMin = d.getJSONArray("temperature_2m_min")
        val dRain = d.optJSONArray("precipitation_probability_max")
        val days = (di until minOf(di + 5, dt.length())).map { i ->
            Day(LocalDate.parse(dt.getString(i)), dCode.optInt(i), dMax.optDouble(i), dMin.optDouble(i), dRain?.optInt(i, 0) ?: 0)
        }

        fun time(name: String): LocalTime? = d.optJSONArray(name)?.optString(di)
            ?.takeIf { it.length >= 16 }?.let { LocalTime.parse(it.substring(11, 16)) }

        val uv = d.optJSONArray("uv_index_max")?.optDouble(di)?.takeIf { !it.isNaN() }
        val fetched = o.optLong("_fetched", 0L)
        // If the saved forecast is old, show the matching hour instead of the old "current" reading.
        val stale = System.currentTimeMillis() - fetched > 90 * 60_000L && hours.isNotEmpty()
        return Weather(
            place = o.optString("_place"),
            fetchedAt = fetched,
            temp = if (stale) hours[0].temp else c.optDouble("temperature_2m"),
            feels = c.optDouble("apparent_temperature"),
            humidity = c.optInt("relative_humidity_2m"),
            wind = c.optDouble("wind_speed_10m"),
            code = if (stale) hours[0].code else c.optInt("weather_code"),
            isDay = if (stale) hours[0].isDay else c.optInt("is_day", 1) == 1,
            uv = uv,
            sunrise = time("sunrise"),
            sunset = time("sunset"),
            hours = hours,
            days = days,
            windUnit = if (o.optBoolean("_f", false)) "mph" else "km/h",
        )
    }

    suspend fun search(q: String): List<Place> = withContext(Dispatchers.IO) {
        val url = "https://geocoding-api.open-meteo.com/v1/search?name=" +
            URLEncoder.encode(q.trim(), "UTF-8") + "&count=8&language=en&format=json"
        val a = JSONObject(Http.get(url)).optJSONArray("results") ?: return@withContext emptyList()
        (0 until a.length()).map { i ->
            val r = a.getJSONObject(i)
            Place(r.optString("name"), r.optString("admin1"), r.optString("country"), r.getDouble("latitude"), r.getDouble("longitude"))
        }
    }
}

/** Coarse location only, used once per weather refresh. No continuous GPS. */
object LocationHelper {
    @SuppressLint("MissingPermission")
    suspend fun location(ctx: Context): Location? {
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) return null
        val lm = ctx.getSystemService(LocationManager::class.java) ?: return null
        val last = lm.getProviders(true).mapNotNull { p ->
            try { lm.getLastKnownLocation(p) } catch (e: Exception) { null }
        }.maxByOrNull { it.time }
        if (last != null && System.currentTimeMillis() - last.time < 3 * 3_600_000L) return last
        if (Build.VERSION.SDK_INT >= 30 && lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
            val fresh = withTimeoutOrNull(15_000L) {
                suspendCancellableCoroutine<Location?> { cont ->
                    val cs = CancellationSignal()
                    cont.invokeOnCancellation { cs.cancel() }
                    try {
                        lm.getCurrentLocation(LocationManager.NETWORK_PROVIDER, cs, ctx.mainExecutor) { l ->
                            if (cont.isActive) cont.resume(l)
                        }
                    } catch (e: Exception) {
                        if (cont.isActive) cont.resume(null)
                    }
                }
            }
            if (fresh != null) return fresh
        }
        return last
    }

    @Suppress("DEPRECATION")
    fun placeName(ctx: Context, lat: Double, lon: Double): String? = try {
        if (!Geocoder.isPresent()) null
        else Geocoder(ctx, Locale.getDefault()).getFromLocation(lat, lon, 1)?.firstOrNull()?.let {
            it.locality ?: it.subAdminArea ?: it.adminArea
        }
    } catch (e: Exception) {
        null
    }
}

/** Refreshes the weather cache once an hour, only when there is a network. */
class WeatherWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result = try {
        WeatherRepo.refresh(applicationContext, Store(applicationContext).settingsNow())
        Result.success()
    } catch (e: IllegalStateException) {
        Result.success()
    } catch (e: Exception) {
        Result.retry()
    }

    companion object {
        fun schedule(ctx: Context) {
            val req = PeriodicWorkRequestBuilder<WeatherWorker>(1, TimeUnit.HOURS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(ctx).enqueueUniquePeriodicWork("weather", ExistingPeriodicWorkPolicy.KEEP, req)
        }
    }
}
