package com.mankirat.nightstand.data

import org.json.JSONArray
import org.json.JSONObject
import java.time.ZonedDateTime

val ALL_WIDGETS: Set<String> = linkedSetOf("weather", "music", "calendar", "alarms", "battery", "world", "shortcuts", "quick")

val WIDGET_NAMES = linkedMapOf(
    "weather" to "Weather",
    "music" to "Music",
    "calendar" to "Calendar and reminders",
    "alarms" to "Alarms",
    "battery" to "Battery",
    "world" to "World clocks",
    "shortcuts" to "Brave, websites and app shortcuts",
    "quick" to "Quick settings",
)

/** The swipeable full-screen faces, in order. */
val FACE_NAMES = linkedMapOf(
    "modular" to "Modular (time + 4 widgets)",
    "flow" to "Flow (moving art you can touch)",
    "analog" to "Analog clock",
    "digital" to "Digital clock",
    "weather" to "Weather",
    "calendar" to "Calendar",
    "music" to "Now Playing",
    "home" to "Home (controls and shortcuts)",
    "photos" to "Photos (picture frame)",
)
val DEFAULT_FACES = listOf("modular", "flow", "analog", "digital", "weather", "calendar", "music", "home")

val WALLPAPERS = linkedMapOf(
    "landscape" to "Landscape (follows the sun)",
    "aurora" to "Aurora lights",
    "photos" to "My photos",
    "black" to "Black (saves the most battery)",
)

val ACCENTS = listOf(
    0xFFFF9F0AL, 0xFFFF453AL, 0xFFFF375FL, 0xFFBF5AF2L, 0xFF5E5CE6L,
    0xFF0A84FFL, 0xFF64D2FFL, 0xFF30D158L, 0xFFFFD60AL, 0xFFFFFFFFL,
)

data class Site(val name: String, val url: String)

data class Settings(
    val theme: String = "amoled",
    val use24h: Boolean = true,
    val showSeconds: Boolean = false,
    val nightRed: Boolean = false,
    val ambientBrightness: Float = 0.05f,
    val dashBrightness: Float = -1f, // -1 = follow phone brightness
    val keepOnOnlyCharging: Boolean = true,
    val animations: Boolean = true,
    val liveMode: String = "charging", // moving background: "charging", "always" or "off"
    val autoNight: Boolean = true,
    val bedtimeH: Int = 23,
    val bedtimeM: Int = 0,
    val wakeH: Int = 7,
    val wakeM: Int = 0,
    val bedtimeReminder: Boolean = false,
    val useDeviceLocation: Boolean = false,
    val cityName: String = "Cork",
    val lat: Double = 51.8985,
    val lon: Double = -8.4756,
    val hasPlace: Boolean = true,
    val fahrenheit: Boolean = false,
    val musicPackage: String = "",
    val userName: String = "",
    val widgets: Set<String> = ALL_WIDGETS,
    val wallpaperUri: String = "",
    val worldZones: List<String> = listOf("Asia/Kolkata", "America/New_York"),
    val favApps: List<String> = emptyList(),
    val sites: List<Site> = listOf(Site("Google", "https://www.google.com"), Site("News", "https://news.google.com")),
    val returnNotification: Boolean = true,
    val timerEndAt: Long = 0L,
    val face: Int = 0,
    val accent: Long = 0xFFFF9F0AL,
    val faces: List<String> = DEFAULT_FACES,
    val photos: List<String> = emptyList(),
    val wallpaperStyle: String = "landscape", // landscape, aurora, photos, black
) {
    fun toJson(): String {
        val o = JSONObject()
        o.put("theme", theme)
        o.put("use24h", use24h)
        o.put("showSeconds", showSeconds)
        o.put("nightRed", nightRed)
        o.put("ambientBrightness", ambientBrightness.toDouble())
        o.put("dashBrightness", dashBrightness.toDouble())
        o.put("keepOnOnlyCharging", keepOnOnlyCharging)
        o.put("animations", animations)
        o.put("liveMode", liveMode)
        o.put("autoNight", autoNight)
        o.put("bedtimeH", bedtimeH)
        o.put("bedtimeM", bedtimeM)
        o.put("wakeH", wakeH)
        o.put("wakeM", wakeM)
        o.put("bedtimeReminder", bedtimeReminder)
        o.put("useDeviceLocation", useDeviceLocation)
        o.put("cityName", cityName)
        o.put("lat", lat)
        o.put("lon", lon)
        o.put("hasPlace", hasPlace)
        o.put("fahrenheit", fahrenheit)
        o.put("musicPackage", musicPackage)
        o.put("userName", userName)
        o.put("widgets", JSONArray(widgets.toList()))
        o.put("wallpaperUri", wallpaperUri)
        o.put("worldZones", JSONArray(worldZones))
        o.put("favApps", JSONArray(favApps))
        val sa = JSONArray()
        sites.forEach { sa.put(JSONObject().put("name", it.name).put("url", it.url)) }
        o.put("sites", sa)
        o.put("returnNotification", returnNotification)
        o.put("timerEndAt", timerEndAt)
        o.put("accent", accent)
        o.put("faces", JSONArray(faces))
        o.put("photos", JSONArray(photos))
        o.put("wallpaperStyle", wallpaperStyle)
        o.put("face", face)
        return o.toString()
    }

    companion object {
        fun fromJson(s: String?): Settings {
            val d = Settings()
            if (s.isNullOrBlank()) return d
            val o = try { JSONObject(s) } catch (e: Exception) { return d }
            return Settings(
                theme = o.optString("theme", d.theme),
                use24h = o.optBoolean("use24h", d.use24h),
                showSeconds = o.optBoolean("showSeconds", d.showSeconds),
                nightRed = o.optBoolean("nightRed", d.nightRed),
                ambientBrightness = o.optDouble("ambientBrightness", d.ambientBrightness.toDouble()).toFloat(),
                dashBrightness = o.optDouble("dashBrightness", d.dashBrightness.toDouble()).toFloat(),
                keepOnOnlyCharging = o.optBoolean("keepOnOnlyCharging", d.keepOnOnlyCharging),
                animations = o.optBoolean("animations", d.animations),
                liveMode = o.optString("liveMode", d.liveMode),
                autoNight = o.optBoolean("autoNight", d.autoNight),
                bedtimeH = o.optInt("bedtimeH", d.bedtimeH),
                bedtimeM = o.optInt("bedtimeM", d.bedtimeM),
                wakeH = o.optInt("wakeH", d.wakeH),
                wakeM = o.optInt("wakeM", d.wakeM),
                bedtimeReminder = o.optBoolean("bedtimeReminder", d.bedtimeReminder),
                useDeviceLocation = o.optBoolean("useDeviceLocation", d.useDeviceLocation),
                cityName = o.optString("cityName", d.cityName),
                lat = o.optDouble("lat", d.lat),
                lon = o.optDouble("lon", d.lon),
                hasPlace = o.optBoolean("hasPlace", d.hasPlace),
                fahrenheit = o.optBoolean("fahrenheit", d.fahrenheit),
                musicPackage = o.optString("musicPackage", d.musicPackage),
                userName = o.optString("userName", d.userName),
                widgets = o.optJSONArray("widgets")?.strings()?.toSet() ?: d.widgets,
                wallpaperUri = o.optString("wallpaperUri", d.wallpaperUri),
                worldZones = o.optJSONArray("worldZones")?.strings() ?: d.worldZones,
                favApps = o.optJSONArray("favApps")?.strings() ?: d.favApps,
                sites = o.optJSONArray("sites")?.let { a ->
                    (0 until a.length()).mapNotNull { i ->
                        a.optJSONObject(i)?.let { Site(it.optString("name"), it.optString("url")) }
                    }
                } ?: d.sites,
                returnNotification = o.optBoolean("returnNotification", d.returnNotification),
                timerEndAt = o.optLong("timerEndAt", 0L),
                accent = o.optLong("accent", d.accent),
                faces = o.optJSONArray("faces")?.strings()?.filter { it in FACE_NAMES } ?: d.faces,
                photos = o.optJSONArray("photos")?.strings() ?: d.photos,
                wallpaperStyle = o.optString("wallpaperStyle", d.wallpaperStyle),
                face = o.optInt("face", 0),
            )
        }
    }
}

fun JSONArray.strings(): List<String> = (0 until length()).map { optString(it) }

/** days uses java.time DayOfWeek numbers: 1 = Monday ... 7 = Sunday. Empty = rings once. */
data class Alarm(
    val id: Int,
    val hour: Int,
    val minute: Int,
    val label: String = "",
    val days: Set<Int> = emptySet(),
    val enabled: Boolean = true,
    val snoozeMin: Int = 9,
    val rampSec: Int = 60,
    val vibrate: Boolean = true,
    val sound: String = "",
) {
    fun nextTrigger(from: ZonedDateTime = ZonedDateTime.now()): ZonedDateTime {
        var t = from.withHour(hour).withMinute(minute).withSecond(0).withNano(0)
        if (!t.isAfter(from)) t = t.plusDays(1)
        if (days.isEmpty()) return t
        repeat(8) {
            if (t.dayOfWeek.value in days) return t
            t = t.plusDays(1)
        }
        return t
    }

    fun toJson(): JSONObject = JSONObject()
        .put("id", id).put("hour", hour).put("minute", minute).put("label", label)
        .put("days", JSONArray(days.toList())).put("enabled", enabled).put("snoozeMin", snoozeMin)
        .put("rampSec", rampSec).put("vibrate", vibrate).put("sound", sound)

    companion object {
        fun fromJson(o: JSONObject): Alarm = Alarm(
            id = o.optInt("id"),
            hour = o.optInt("hour", 7),
            minute = o.optInt("minute", 0),
            label = o.optString("label"),
            days = o.optJSONArray("days")?.let { a -> (0 until a.length()).map { a.optInt(it) }.toSet() } ?: emptySet(),
            enabled = o.optBoolean("enabled", true),
            snoozeMin = o.optInt("snoozeMin", 9),
            rampSec = o.optInt("rampSec", 60),
            vibrate = o.optBoolean("vibrate", true),
            sound = o.optString("sound"),
        )

        fun listToJson(list: List<Alarm>): String = JSONArray().apply { list.forEach { put(it.toJson()) } }.toString()

        fun listFromJson(s: String?): List<Alarm> {
            if (s.isNullOrBlank()) return emptyList()
            return try {
                val a = JSONArray(s)
                (0 until a.length()).map { fromJson(a.getJSONObject(it)) }
            } catch (e: Exception) {
                emptyList()
            }
        }
    }
}
