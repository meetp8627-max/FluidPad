package com.padlink.app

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
private fun SwitchRow(title: String, checked: Boolean, subtitle: String? = null, separator: Boolean = true, onChange: (Boolean) -> Unit) {
    SettingRow(title, subtitle, separator) { IosSwitch(checked) { onChange(it); Prefs.save() } }
}

@Composable
private fun SliderRow(title: String, valueText: String, value: Float, range: ClosedFloatingPointRange<Float>, separator: Boolean = true, onChange: (Float) -> Unit) {
    Column {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Label(title, Modifier.weight(1f))
                Label(valueText, color = Ios.secondary)
            }
            Spacer(Modifier.height(4.dp))
            IosSlider(value, range, onChange) { Prefs.save() }
        }
        if (separator) Box(Modifier.padding(start = 16.dp).fillMaxWidth().height(0.5.dp).background(Ios.separator))
    }
}

private fun fmt(v: Float) = "%.1f×".format(v)

@Composable
fun SettingsPage(hid: HidController) {
    val ctx = LocalContext.current
    val gyro = remember { hasGyro(ctx) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
        Label("Settings", Modifier.padding(top = 4.dp, bottom = 14.dp, start = 4.dp), size = 34.sp, weight = FontWeight.Bold, spacing = 0.4.sp, family = SfDisplay)

        SettingGroup("Appearance") {
            Box(Modifier.padding(12.dp)) { Segmented(listOf("System", "Dark", "Light"), Prefs.appearance) { Prefs.appearance = it; Prefs.save() } }
        }

        SettingGroup("Host computer", footer = "Sets shortcuts and three-finger gestures for the device you control. PadLink remembers it for each device.") {
            Box(Modifier.padding(12.dp)) { Segmented(OS_NAMES, Prefs.hostOs) { Prefs.setOs(it) } }
        }

        SettingGroup("Trackpad", footer = "Three-finger swipes use the shortcuts of the selected host. Pinch zooms with Ctrl + scroll (Cmd on a Mac).") {
            SliderRow("Pointer speed", fmt(Prefs.pointerSpeed), Prefs.pointerSpeed, 0.8f..3.5f) { Prefs.pointerSpeed = it }
            SwitchRow("Pointer acceleration", Prefs.accel) { Prefs.accel = it }
            SwitchRow("Natural scrolling", Prefs.naturalScroll) { Prefs.naturalScroll = it }
            SliderRow("Scroll speed", fmt(Prefs.scrollSpeed), Prefs.scrollSpeed, 0.5f..3f) { Prefs.scrollSpeed = it }
            SwitchRow("Tap to click", Prefs.tapToClick) { Prefs.tapToClick = it }
            SwitchRow("Tap, then hold to drag", Prefs.dragHold, "Double-tap also double-clicks", separator = false) { Prefs.dragHold = it }
        }

        SettingGroup("Feel") {
            SwitchRow("Haptic feedback", Prefs.haptics) { Prefs.haptics = it }
            SwitchRow("Key click sounds", Prefs.clickSound, "Uses your phone's touch sounds") { Prefs.clickSound = it }
            SwitchRow("Keep screen on", Prefs.keepAwake, separator = false) { Prefs.keepAwake = it }
        }

        SettingGroup("Gamepad", footer = "Tilt steering turns the phone like a steering wheel and works on every phone. Flip the invert switches if a direction feels backwards.") {
            Box(Modifier.padding(12.dp)) { Segmented(listOf("Xbox", "PlayStation", "Nintendo"), Prefs.gamepadStyle) { Prefs.gamepadStyle = it; Prefs.save() } }
            Box(Modifier.padding(start = 16.dp).fillMaxWidth().height(0.5.dp).background(Ios.separator))
            SliderRow("Button size", fmt(Prefs.buttonScale), Prefs.buttonScale, 0.8f..1.25f) { Prefs.buttonScale = it }
            SwitchRow("Tilt steering", Prefs.tiltSteer) { Prefs.tiltSteer = it }
            SliderRow("Tilt sensitivity", fmt(Prefs.tiltSens), Prefs.tiltSens, 0.5f..2.5f) { Prefs.tiltSens = it }
            SwitchRow("Invert steering", Prefs.invertTilt) { Prefs.invertTilt = it }
            if (gyro) {
                SwitchRow("Gyro aiming", Prefs.gyroAim, "Moves the right stick") { Prefs.gyroAim = it }
                SliderRow("Gyro sensitivity", fmt(Prefs.gyroSens), Prefs.gyroSens, 0.3f..3f) { Prefs.gyroSens = it }
            } else {
                SettingRow("Gyro aiming", "This phone has no gyroscope", separator = true) { Label("Unavailable", color = Ios.secondary) }
            }
            SwitchRow("Invert motion X", Prefs.invertGyroX) { Prefs.invertGyroX = it }
            SwitchRow("Invert motion Y", Prefs.invertGyroY, separator = false) { Prefs.invertGyroY = it }
        }

        SettingGroup("Remote") {
            SliderRow("Air mouse sensitivity", fmt(Prefs.airSens), Prefs.airSens, 0.3f..3f, separator = false) { Prefs.airSens = it }
        }

        SettingGroup("Connection", footer = "PadLink reconnects to the last computer when it starts. A background notification keeps the link alive with the screen off. Tap Quit in it to stop.") {
            SwitchRow("Reconnect automatically", Prefs.autoReconnect) { Prefs.autoReconnect = it }
            SettingRow("Last device", if (Prefs.lastHost.isEmpty()) "None saved" else "Saved", separator = false) {
                Box(Modifier.pointerInput(Unit) { detectTapGestures { Prefs.lastHost = ""; Prefs.save() } }) {
                    Label("Forget", color = Ios.blue)
                }
            }
        }

        SettingGroup("About", footer = "Typeface: Inter, © The Inter Project Authors, SIL Open Font License.") {
            SettingRow("PadLink", "Trackpad, keyboard, gamepad and remote over Bluetooth", separator = false) { Label("2.2", color = Ios.secondary) }
        }
        Spacer(Modifier.height(8.dp))
    }
}
