package com.padlink.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject

/** kind: 0 = shortcut (modifiers + key), 1 = type text. */
class Macro(val id: Long, val name: String, val kind: Int, val mods: Int, val key: Int, val text: String)

class PadProfile(
    val name: String, val style: Int, val scale: Float, val tiltSens: Float, val invertTilt: Boolean,
    val tilt: Boolean, val gyroAim: Boolean, val gyroSens: Float, val invX: Boolean, val invY: Boolean,
    val builtIn: Boolean,
)

/** App settings. Plain Compose state, saved to SharedPreferences. */
object Prefs {
    private const val FILE = "padlink"
    private var appCtx: Context? = null
    private var idSeq = System.currentTimeMillis()
    private val osMap = HashMap<String, Int>()

    var systemDark by mutableStateOf(true)
    var appearance by mutableIntStateOf(0)            // 0 system, 1 dark, 2 light
    var pointerSpeed by mutableFloatStateOf(1.7f)
    var accel by mutableStateOf(true)
    var naturalScroll by mutableStateOf(true)
    var scrollSpeed by mutableFloatStateOf(1f)
    var tapToClick by mutableStateOf(true)
    var dragHold by mutableStateOf(true)
    var haptics by mutableStateOf(true)
    var clickSound by mutableStateOf(false)
    var keepAwake by mutableStateOf(false)
    var gamepadStyle by mutableIntStateOf(1)           // 0 Xbox, 1 PlayStation, 2 Nintendo
    var buttonScale by mutableFloatStateOf(1f)
    var tiltSteer by mutableStateOf(false)             // runtime toggle, not saved
    var tiltSens by mutableFloatStateOf(1f)
    var invertTilt by mutableStateOf(false)
    var gyroAim by mutableStateOf(false)
    var gyroSens by mutableFloatStateOf(1f)
    var invertGyroX by mutableStateOf(false)
    var invertGyroY by mutableStateOf(false)
    var airSens by mutableFloatStateOf(1f)
    var volumeKeys by mutableStateOf(false)
    var remoteVisible by mutableStateOf(false)         // runtime: Remote tab is on screen
    var autoReconnect by mutableStateOf(true)
    var lastHost by mutableStateOf("")
    var hostOs by mutableIntStateOf(0)                 // 0 Windows, 1 macOS, 2 Linux, 3 Android
    var currentHost by mutableStateOf<String?>(null)
    var activeProfile by mutableStateOf("Default")
    val macros = mutableStateListOf<Macro>()
    val userProfiles = mutableStateListOf<PadProfile>()

    val isDark: Boolean get() = when (appearance) { 1 -> true; 2 -> false; else -> systemDark }

    // ---------------------------------------------------------------- host OS (remembered per device)
    fun osFor(addr: String): Int? = osMap[addr]
    fun guessOs(name: String): Int? {
        val n = name.lowercase()
        return when {
            n.contains("mac") || n.contains("iphone") || n.contains("ipad") || n.contains("apple") -> 1
            n.contains("ubuntu") || n.contains("linux") || n.contains("debian") || n.contains("fedora") || n.contains("arch") -> 2
            n.contains("pixel") || n.contains("galaxy") || n.contains("android") || n.contains("redmi") || n.contains("poco") -> 3
            else -> null
        }
    }
    fun setOs(os: Int) {
        hostOs = os
        currentHost?.let { osMap[it] = os }
        save()
    }

    // ---------------------------------------------------------------- macros
    fun nextId(): Long { idSeq += 1; return idSeq }
    fun saveMacro(m: Macro) {
        val i = macros.indexOfFirst { it.id == m.id }
        if (i >= 0) macros[i] = m else macros.add(m)
        writeMacros()
    }
    fun deleteMacro(id: Long) { macros.removeAll { it.id == id }; writeMacros() }
    fun moveMacro(id: Long, delta: Int) {
        val i = macros.indexOfFirst { it.id == id }
        val j = i + delta
        if (i < 0 || j < 0 || j >= macros.size) return
        val m = macros.removeAt(i)
        macros.add(j, m)
        writeMacros()
    }
    private fun writeMacros() {
        val arr = JSONArray()
        for (m in macros) {
            arr.put(JSONObject().put("id", m.id).put("name", m.name).put("kind", m.kind).put("mods", m.mods).put("key", m.key).put("text", m.text))
        }
        appCtx?.getSharedPreferences(FILE, Context.MODE_PRIVATE)?.edit()?.putString("macros", arr.toString())?.apply()
    }

    // ---------------------------------------------------------------- gamepad profiles
    fun builtInProfiles(): List<PadProfile> = listOf(
        PadProfile("Default", 1, 1f, 1f, false, false, false, 1f, false, false, true),
        PadProfile("Racing", 1, 1f, 1.3f, false, true, false, 1f, false, false, true),
        PadProfile("Shooter", 0, 1.1f, 1f, false, false, true, 1.2f, false, false, true),
        PadProfile("Retro", 2, 1f, 1f, false, false, false, 1f, false, false, true),
    )
    fun allProfiles(): List<PadProfile> = builtInProfiles() + userProfiles.toList()

    fun applyProfile(p: PadProfile) {
        gamepadStyle = p.style; buttonScale = p.scale; tiltSens = p.tiltSens; invertTilt = p.invertTilt
        tiltSteer = p.tilt; gyroAim = p.gyroAim; gyroSens = p.gyroSens; invertGyroX = p.invX; invertGyroY = p.invY
        activeProfile = p.name
        save()
    }
    fun saveProfile(rawName: String) {
        val clash = builtInProfiles().any { it.name == rawName }
        val name = if (clash) "$rawName 2" else rawName
        val p = PadProfile(name, gamepadStyle, buttonScale, tiltSens, invertTilt, tiltSteer, gyroAim, gyroSens, invertGyroX, invertGyroY, false)
        val i = userProfiles.indexOfFirst { it.name == name }
        if (i >= 0) userProfiles[i] = p else userProfiles.add(p)
        activeProfile = name
        writeProfiles()
        save()
    }
    fun deleteProfile(name: String) {
        userProfiles.removeAll { it.name == name }
        if (activeProfile == name) activeProfile = "Default"
        writeProfiles()
        save()
    }
    private fun writeProfiles() {
        val arr = JSONArray()
        for (p in userProfiles) {
            arr.put(
                JSONObject().put("name", p.name).put("style", p.style).put("scale", p.scale.toDouble())
                    .put("tiltSens", p.tiltSens.toDouble()).put("invertTilt", p.invertTilt).put("tilt", p.tilt)
                    .put("gyroAim", p.gyroAim).put("gyroSens", p.gyroSens.toDouble()).put("invX", p.invX).put("invY", p.invY)
            )
        }
        appCtx?.getSharedPreferences(FILE, Context.MODE_PRIVATE)?.edit()?.putString("profiles", arr.toString())?.apply()
    }

    // ---------------------------------------------------------------- load / save
    fun load(c: Context) {
        appCtx = c.applicationContext
        val s = c.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        appearance = s.getInt("appearance", 0)
        pointerSpeed = s.getFloat("pointerSpeed", 1.7f)
        accel = s.getBoolean("accel", true)
        naturalScroll = s.getBoolean("naturalScroll", true)
        scrollSpeed = s.getFloat("scrollSpeed", 1f)
        tapToClick = s.getBoolean("tapToClick", true)
        dragHold = s.getBoolean("dragHold", true)
        haptics = s.getBoolean("haptics", true)
        clickSound = s.getBoolean("clickSound", false)
        keepAwake = s.getBoolean("keepAwake", false)
        gamepadStyle = s.getInt("gamepadStyle", 1)
        buttonScale = s.getFloat("buttonScale", 1f)
        tiltSens = s.getFloat("tiltSens", 1f)
        invertTilt = s.getBoolean("invertTilt", false)
        gyroAim = s.getBoolean("gyroAim", false)
        gyroSens = s.getFloat("gyroSens", 1f)
        invertGyroX = s.getBoolean("invertGyroX", false)
        invertGyroY = s.getBoolean("invertGyroY", false)
        airSens = s.getFloat("airSens", 1f)
        volumeKeys = s.getBoolean("volumeKeys", false)
        autoReconnect = s.getBoolean("autoReconnect", true)
        lastHost = s.getString("lastHost", "") ?: ""
        hostOs = s.getInt("hostOs", 0)
        activeProfile = s.getString("activeProfile", "Default") ?: "Default"
        osMap.clear()
        for (part in (s.getString("osMap", "") ?: "").split(";")) {
            val kv = part.split("=")
            if (kv.size == 2) kv[1].toIntOrNull()?.let { osMap[kv[0]] = it }
        }
        macros.clear()
        val ms = s.getString("macros", null)
        if (ms == null) {
            for (p in presetsFor(0).take(6)) macros.add(Macro(nextId(), p.name, 0, p.mods, p.key, ""))
            writeMacros()
        } else {
            try {
                val arr = JSONArray(ms)
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    macros.add(Macro(o.getLong("id"), o.getString("name"), o.optInt("kind", 0), o.optInt("mods", 0), o.optInt("key", 0), o.optString("text", "")))
                }
            } catch (_: Exception) {
            }
        }
        userProfiles.clear()
        val ps = s.getString("profiles", null)
        if (ps != null) {
            try {
                val arr = JSONArray(ps)
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    userProfiles.add(
                        PadProfile(
                            o.getString("name"), o.optInt("style", 1), o.optDouble("scale", 1.0).toFloat(),
                            o.optDouble("tiltSens", 1.0).toFloat(), o.optBoolean("invertTilt", false), o.optBoolean("tilt", false),
                            o.optBoolean("gyroAim", false), o.optDouble("gyroSens", 1.0).toFloat(),
                            o.optBoolean("invX", false), o.optBoolean("invY", false), false,
                        )
                    )
                }
            } catch (_: Exception) {
            }
        }
    }

    fun save() {
        val c = appCtx ?: return
        c.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
            .putInt("appearance", appearance)
            .putFloat("pointerSpeed", pointerSpeed)
            .putBoolean("accel", accel)
            .putBoolean("naturalScroll", naturalScroll)
            .putFloat("scrollSpeed", scrollSpeed)
            .putBoolean("tapToClick", tapToClick)
            .putBoolean("dragHold", dragHold)
            .putBoolean("haptics", haptics)
            .putBoolean("clickSound", clickSound)
            .putBoolean("keepAwake", keepAwake)
            .putInt("gamepadStyle", gamepadStyle)
            .putFloat("buttonScale", buttonScale)
            .putFloat("tiltSens", tiltSens)
            .putBoolean("invertTilt", invertTilt)
            .putBoolean("gyroAim", gyroAim)
            .putFloat("gyroSens", gyroSens)
            .putBoolean("invertGyroX", invertGyroX)
            .putBoolean("invertGyroY", invertGyroY)
            .putFloat("airSens", airSens)
            .putBoolean("volumeKeys", volumeKeys)
            .putBoolean("autoReconnect", autoReconnect)
            .putString("lastHost", lastHost)
            .putInt("hostOs", hostOs)
            .putString("activeProfile", activeProfile)
            .putString("osMap", osMap.entries.joinToString(";") { it.key + "=" + it.value })
            .apply()
    }
}
