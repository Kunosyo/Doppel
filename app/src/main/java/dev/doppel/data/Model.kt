package dev.doppel.data

import android.os.Build
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class Profile(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val manufacturer: String = "",
    val brand: String = "",
    val model: String = "",
    val device: String = "",
    val product: String = "",
    val board: String = "",
    val hardware: String = "",
    val fingerprint: String = "",
    val buildId: String = "",
    val display: String = "",
    val imei: String = "",
    val serial: String = "",
    val androidId: String = "",
    val gsfId: String = "",
)

data class Config(
    val profiles: List<Profile> = emptyList(),
    val assignments: Map<String, String> = emptyMap(), // package -> profile id
) {
    fun profileFor(pkg: String): Profile? = assignments[pkg]?.let { id -> profiles.firstOrNull { it.id == id } }
}

object Presets {
    /** Values read from the phone itself, so nothing is guessed. */
    fun thisPhone() = Profile(
        name = "This phone", manufacturer = Build.MANUFACTURER, brand = Build.BRAND, model = Build.MODEL,
        device = Build.DEVICE, product = Build.PRODUCT, board = Build.BOARD, hardware = Build.HARDWARE,
        fingerprint = Build.FINGERPRINT, buildId = Build.ID, display = Build.DISPLAY,
    )

    // Fingerprint/ID are left blank on purpose: blank = leave the real value alone.
    val all: List<Profile> = listOf(
        Profile(name = "Pixel 9 Pro XL", manufacturer = "Google", brand = "google", model = "Pixel 9 Pro XL",
            device = "komodo", product = "komodo", board = "komodo", hardware = "komodo"),
        Profile(name = "Galaxy S24 Ultra", manufacturer = "samsung", brand = "samsung", model = "SM-S928B",
            device = "e3q", product = "e3qxeea", board = "pineapple", hardware = "qcom"),
    )
}

object ConfigStore {
    const val PREFS = "doppel_config"
    const val KEY = "config"

    fun parse(json: String?): Config {
        if (json.isNullOrBlank()) return Config()
        return runCatching {
            val o = JSONObject(json)
            val ps = o.optJSONArray("profiles") ?: JSONArray()
            val profiles = (0 until ps.length()).map { i ->
                val p = ps.getJSONObject(i)
                Profile(p.getString("id"), p.optString("name"), p.optString("manufacturer"), p.optString("brand"),
                    p.optString("model"), p.optString("device"), p.optString("product"), p.optString("board"),
                    p.optString("hardware"), p.optString("fingerprint"), p.optString("buildId"), p.optString("display"),
                    p.optString("imei"), p.optString("serial"), p.optString("androidId"), p.optString("gsfId"))
            }
            val a = o.optJSONObject("assignments") ?: JSONObject()
            Config(profiles, a.keys().asSequence().associateWith { a.getString(it) })
        }.getOrDefault(Config())
    }

    fun toJson(c: Config): String = JSONObject().apply {
        put("profiles", JSONArray().also { arr ->
            c.profiles.forEach { p ->
                arr.put(JSONObject().apply {
                    put("id", p.id); put("name", p.name); put("manufacturer", p.manufacturer); put("brand", p.brand)
                    put("model", p.model); put("device", p.device); put("product", p.product); put("board", p.board)
                    put("hardware", p.hardware); put("fingerprint", p.fingerprint); put("buildId", p.buildId)
                    put("display", p.display); put("imei", p.imei); put("serial", p.serial)
                    put("androidId", p.androidId); put("gsfId", p.gsfId)
                })
            }
        })
        put("assignments", JSONObject(c.assignments))
    }.toString()

    @Suppress("DEPRECATION", "WorldReadableFiles")
    private fun prefs(ctx: android.content.Context) = try {
        // Only succeeds while the module is active in LSPosed; that is what lets hooked apps read it.
        ctx.getSharedPreferences(PREFS, android.content.Context.MODE_WORLD_READABLE)
    } catch (_: SecurityException) {
        ctx.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)
    }

    fun load(ctx: android.content.Context) = parse(prefs(ctx).getString(KEY, null))
    fun save(ctx: android.content.Context, c: Config) = prefs(ctx).edit().putString(KEY, toJson(c)).apply()
}
