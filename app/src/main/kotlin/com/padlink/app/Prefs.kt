package com.padlink.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** App settings. Plain Compose state, saved to SharedPreferences with save(). */
object Prefs {
    private const val FILE = "padlink"
    private var appCtx: Context? = null

    var systemDark by mutableStateOf(true)
    var appearance by mutableIntStateOf(0)            // 0 system, 1 dark, 2 light
    var pointerSpeed by mutableFloatStateOf(1.7f)
    var accel by mutableStateOf(true)
    var naturalScroll by mutableStateOf(true)
    var scrollSpeed by mutableFloatStateOf(1f)
    var tapToClick by mutableStateOf(true)
    var dragHold by mutableStateOf(true)
    var haptics by mutableStateOf(true)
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
    var autoReconnect by mutableStateOf(true)
    var lastHost by mutableStateOf("")

    val isDark: Boolean get() = when (appearance) { 1 -> true; 2 -> false; else -> systemDark }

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
        autoReconnect = s.getBoolean("autoReconnect", true)
        lastHost = s.getString("lastHost", "") ?: ""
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
            .putBoolean("autoReconnect", autoReconnect)
            .putString("lastHost", lastHost)
            .apply()
    }
}
