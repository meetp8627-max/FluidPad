package com.padlink.app

import kotlin.math.abs
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*

@Composable
private fun SectionTitle(text: String) {
    Label(text.uppercase(), Modifier.padding(start = 4.dp, bottom = 8.dp), size = 13.sp, color = Ios.secondary, spacing = 0.2.sp)
}

@Composable
fun RemotePage(hid: HidController) {
    val ctx = LocalContext.current
    val gyro = remember { hasGyro(ctx) }
    DisposableEffect(Unit) { Prefs.remoteVisible = true; onDispose { Prefs.remoteVisible = false } }
    var air by remember { mutableStateOf(false) }
    val rem = remember { FloatArray(2) }
    val neutral = remember { FloatArray(2) }
    var calibrated by remember { mutableStateOf(false) }
    LaunchedEffect(air) { calibrated = false; rem[0] = 0f; rem[1] = 0f }

    // Air mouse with a gyroscope: angular speed moves the cursor.
    GyroEffect(air && gyro) { wx, _, wz ->
        var dx = -wz; var dy = -wx
        if (Prefs.invertGyroX) dx = -dx
        if (Prefs.invertGyroY) dy = -dy
        if (abs(dx) < 0.03f) dx = 0f
        if (abs(dy) < 0.03f) dy = 0f
        val g = 20f * Prefs.airSens
        rem[0] += dx * g; rem[1] += dy * g
        val ix = rem[0].toInt(); val iy = rem[1].toInt()
        if (ix != 0 || iy != 0) { hid.mouseMove(ix, iy); rem[0] -= ix; rem[1] -= iy }
    }
    // Fallback without a gyroscope: tilt works like a joystick for the cursor.
    AccelEffect(air && !gyro) { ax, ay, _ ->
        if (!calibrated) { neutral[0] = ax; neutral[1] = ay; calibrated = true; return@AccelEffect }
        var dx = -(ax - neutral[0]) / 9.81f
        var dy = -(ay - neutral[1]) / 9.81f
        if (Prefs.invertGyroX) dx = -dx
        if (Prefs.invertGyroY) dy = -dy
        if (abs(dx) < 0.05f) dx = 0f
        if (abs(dy) < 0.05f) dy = 0f
        val g = 40f * Prefs.airSens
        rem[0] += dx * g; rem[1] += dy * g
        val ix = rem[0].toInt(); val iy = rem[1].toInt()
        if (ix != 0 || iy != 0) { hid.mouseMove(ix, iy); rem[0] -= ix; rem[1] -= iy }
    }

    val card = Continuous(24.dp)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
        SettingGroup(footer = "Volume up = previous slide, volume down = next. Works while this tab is open and the screen is on.") {
            SettingRow("Volume buttons change slides", null, separator = false) {
                IosSwitch(Prefs.volumeKeys) { Prefs.volumeKeys = it; Prefs.save() }
            }
        }
        SectionTitle("Presentation")
        Row(Modifier.fillMaxWidth().height(110.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Key("‹  Previous", Modifier.weight(1f).fillMaxHeight(), KeyStyle.Card, card, 19.sp, FontWeight.Medium,
                onDown = { hid.keyDown(0x50) }, onUp = { hid.keyUp() })
            Key("Next  ›", Modifier.weight(1f).fillMaxHeight(), KeyStyle.Card, card, 19.sp, FontWeight.Medium,
                onDown = { hid.keyDown(0x4F) }, onUp = { hid.keyUp() })
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth().height(52.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Key("Start (F5)", Modifier.weight(1f).fillMaxHeight(), KeyStyle.Card, card, 15.sp, FontWeight.Medium, onDown = { hid.keyDown(0x3E) }, onUp = { hid.keyUp() })
            Key("Black screen", Modifier.weight(1f).fillMaxHeight(), KeyStyle.Card, card, 15.sp, FontWeight.Medium, onDown = { hid.keyDown(0x05) }, onUp = { hid.keyUp() })
            Key("End (Esc)", Modifier.weight(1f).fillMaxHeight(), KeyStyle.Card, card, 15.sp, FontWeight.Medium, onDown = { hid.keyDown(0x29) }, onUp = { hid.keyUp() })
        }
        Spacer(Modifier.height(24.dp))

        SectionTitle("Media")
        Row(Modifier.fillMaxWidth().height(52.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Key("Previous", Modifier.weight(1f).fillMaxHeight(), KeyStyle.Card, card, 15.sp, FontWeight.Medium, onDown = { hid.mediaDown(5) }, onUp = { hid.mediaUp() })
            Key("Play / Pause", Modifier.weight(1.3f).fillMaxHeight(), KeyStyle.Card, card, 15.sp, FontWeight.Medium, onDown = { hid.mediaDown(3) }, onUp = { hid.mediaUp() })
            Key("Next", Modifier.weight(1f).fillMaxHeight(), KeyStyle.Card, card, 15.sp, FontWeight.Medium, onDown = { hid.mediaDown(4) }, onUp = { hid.mediaUp() })
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth().height(52.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Key("Mute", Modifier.weight(1f).fillMaxHeight(), KeyStyle.Card, card, 15.sp, FontWeight.Medium, onDown = { hid.mediaDown(2) }, onUp = { hid.mediaUp() })
            Key("Volume −", Modifier.weight(1f).fillMaxHeight(), KeyStyle.Card, card, 15.sp, FontWeight.Medium, onDown = { hid.mediaDown(1) }, onUp = { hid.mediaUp() })
            Key("Volume +", Modifier.weight(1f).fillMaxHeight(), KeyStyle.Card, card, 15.sp, FontWeight.Medium, onDown = { hid.mediaDown(0) }, onUp = { hid.mediaUp() })
        }
        Spacer(Modifier.height(24.dp))

        SectionTitle("Air mouse")
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Key("Hold to aim", Modifier.size(150.dp), KeyStyle.Glass, CircleShape, 17.sp, FontWeight.SemiBold,
                active = air, onDown = { air = true }, onUp = { air = false })
        }
        Spacer(Modifier.height(10.dp))
        Label(
            if (gyro) "Hold the button and point your phone like a laser pointer: screen up, top edge toward the screen."
            else "This phone has no gyroscope, so tilt it instead: hold the button, then tilt toward where the cursor should go.",
            Modifier.fillMaxWidth().padding(horizontal = 12.dp), size = 13.sp, color = Ios.secondary, spacing = 0.sp,
            align = TextAlign.Center, maxLines = 3,
        )
        Spacer(Modifier.height(24.dp))
    }
}
