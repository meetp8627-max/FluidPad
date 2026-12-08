package com.padlink.app

import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.roundToInt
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
fun Stick(diameter: Dp, onMove: (Int, Int) -> Unit) {
    var off by remember { mutableStateOf(Offset.Zero) }
    val maxR = with(androidx.compose.ui.platform.LocalDensity.current) { diameter.toPx() / 2f * 0.6f }
    Box(
        Modifier.size(diameter)
            .background(Ios.ring, CircleShape)
            .border(0.6.dp, Ios.glassEdge, CircleShape)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = { off = Offset.Zero; onMove(0, 0) },
                    onDragCancel = { off = Offset.Zero; onMove(0, 0) },
                ) { change, drag ->
                    change.consume()
                    var o = off + drag
                    val len = o.getDistance()
                    if (len > maxR) o = o * (maxR / len)
                    off = o
                    onMove((o.x / maxR * 127).toInt(), (o.y / maxR * 127).toInt())
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.offset { IntOffset(off.x.roundToInt(), off.y.roundToInt()) }
                .size(diameter * 0.44f)
                .background(Brush.verticalGradient(listOf(Ios.knobTop, Ios.knobBottom)), CircleShape)
                .border(0.5.dp, Color(0x22000000), CircleShape)
        )
    }
}

@Composable
fun DPad(hid: HidController, k: Dp) {
    val b = Modifier.size(k)
    val r = Continuous(12.dp)
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Key("▲", b, KeyStyle.Glass, r, 13.sp, onDown = { hid.padDpad(1, true) }, onUp = { hid.padDpad(1, false) })
        Row(horizontalArrangement = Arrangement.spacedBy(k + 6.dp)) {
            Key("◀", b, KeyStyle.Glass, r, 13.sp, onDown = { hid.padDpad(8, true) }, onUp = { hid.padDpad(8, false) })
            Key("▶", b, KeyStyle.Glass, r, 13.sp, onDown = { hid.padDpad(2, true) }, onUp = { hid.padDpad(2, false) })
        }
        Key("▼", b, KeyStyle.Glass, r, 13.sp, onDown = { hid.padDpad(4, true) }, onUp = { hid.padDpad(4, false) })
    }
}

private fun faceLabels(style: Int) = when (style) { 1 -> listOf("△", "□", "○", "✕"); 2 -> listOf("X", "Y", "A", "B"); else -> listOf("Y", "X", "B", "A") }
/** pad bit for (top, left, right, bottom). Nintendo layout swaps A/B and X/Y so labels keep their meaning. */
private fun faceBits(style: Int) = if (style == 2) listOf(2, 3, 0, 1) else listOf(3, 2, 1, 0)
private fun shoulderLabels(style: Int) = when (style) { 1 -> listOf("L2", "L1", "R2", "R1"); 2 -> listOf("ZL", "L", "ZR", "R"); else -> listOf("LT", "LB", "RT", "RB") }
private fun centerLabels(style: Int) = when (style) { 1 -> listOf("Create", "Options"); 2 -> listOf("−", "+"); else -> listOf("View", "Menu") }

@Composable
fun FaceButtons(hid: HidController, k: Dp, style: Int) {
    val labels = faceLabels(style); val bits = faceBits(style)
    val b = Modifier.size(k)
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Key(labels[0], b, KeyStyle.Glass, CircleShape, 18.sp, FontWeight.Medium, onDown = { hid.padButton(bits[0], true) }, onUp = { hid.padButton(bits[0], false) })
        Row(horizontalArrangement = Arrangement.spacedBy(k + 6.dp)) {
            Key(labels[1], b, KeyStyle.Glass, CircleShape, 18.sp, FontWeight.Medium, onDown = { hid.padButton(bits[1], true) }, onUp = { hid.padButton(bits[1], false) })
            Key(labels[2], b, KeyStyle.Glass, CircleShape, 18.sp, FontWeight.Medium, onDown = { hid.padButton(bits[2], true) }, onUp = { hid.padButton(bits[2], false) })
        }
        Key(labels[3], b, KeyStyle.Glass, CircleShape, 18.sp, FontWeight.Medium, onDown = { hid.padButton(bits[3], true) }, onUp = { hid.padButton(bits[3], false) })
    }
}

@Composable
fun Shoulders(hid: HidController, left: Boolean, style: Int, w: Dp, h: Dp) {
    val l = shoulderLabels(style)
    val m = Modifier.size(width = w, height = h)
    val bit = if (left) 4 else 5
    val pill = RoundedCornerShape(50)
    val trigLabel = if (left) l[0] else l[2]
    val bumpLabel = if (left) l[1] else l[3]
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (left) {
            Key(trigLabel, m, KeyStyle.Glass, pill, 14.sp, FontWeight.SemiBold, onDown = { hid.padTrigger(true, 255) }, onUp = { hid.padTrigger(true, 0) })
            Key(bumpLabel, m, KeyStyle.Glass, pill, 14.sp, FontWeight.SemiBold, onDown = { hid.padButton(bit, true) }, onUp = { hid.padButton(bit, false) })
        } else {
            Key(bumpLabel, m, KeyStyle.Glass, pill, 14.sp, FontWeight.SemiBold, onDown = { hid.padButton(bit, true) }, onUp = { hid.padButton(bit, false) })
            Key(trigLabel, m, KeyStyle.Glass, pill, 14.sp, FontWeight.SemiBold, onDown = { hid.padTrigger(false, 255) }, onUp = { hid.padTrigger(false, 0) })
        }
    }
}

/** Tilt steering (accelerometer, works on every phone) and gyro aiming (only if the phone has a gyroscope). */
@Composable
fun PadMotion(hid: HidController) {
    val ctx = LocalContext.current
    val view = LocalView.current
    val gyro = remember { hasGyro(ctx) }
    var neutral by remember { mutableStateOf<Float?>(null) }
    LaunchedEffect(Prefs.tiltSteer) { neutral = null }
    AccelEffect(Prefs.tiltSteer) { ax, ay, _ ->
        val phi = atan2(ax, ay)
        val n = neutral ?: phi
        if (neutral == null) neutral = phi
        var d = phi - n
        val pi = PI.toFloat()
        if (d > pi) d -= 2f * pi
        if (d < -pi) d += 2f * pi
        val sign = if (Prefs.invertTilt) 1f else -1f
        var v = (sign * d / (0.7854f / Prefs.tiltSens) * 127f).roundToInt()
        if (abs(v) < 6) v = 0
        hid.padSteer(v)
    }
    DisposableEffect(Prefs.tiltSteer) { onDispose { hid.padSteer(0) } }

    GyroEffect(Prefs.gyroAim && gyro) { wx, wy, _ ->
        val rot = view.display?.rotation ?: 0
        var sx: Float; var sy: Float
        when (rot) {
            0 -> { sx = -wy; sy = -wx }
            1 -> { sx = -wx; sy = wy }
            2 -> { sx = wy; sy = wx }
            else -> { sx = wx; sy = -wy }
        }
        if (Prefs.invertGyroX) sx = -sx
        if (Prefs.invertGyroY) sy = -sy
        val g = 90f * Prefs.gyroSens
        val ix = if (abs(sx) < 0.02f) 0 else (sx * g).roundToInt()
        val iy = if (abs(sy) < 0.02f) 0 else (sy * g).roundToInt()
        hid.padGyro(ix, iy)
    }
    DisposableEffect(Prefs.gyroAim) { onDispose { hid.padGyro(0, 0) } }
}

@Composable
fun BoxScope.ProfileSheet(visible: Boolean, onClose: () -> Unit) {
    IosSheet(visible, onClose) {
        var name by remember { mutableStateOf("") }
        val all = Prefs.allProfiles()
        Label("Profiles", size = 28.sp, weight = FontWeight.Bold, spacing = 0.3.sp, family = SfDisplay)
        Spacer(Modifier.height(12.dp))
        Column(Modifier.fillMaxWidth().background(Ios.row, Continuous(18.dp))) {
            all.forEachIndexed { i, p ->
                ListRow(p.name, detail = if (p.builtIn) "Preset" else "", checked = p.name == Prefs.activeProfile, separator = i < all.size - 1) {
                    Prefs.applyProfile(p); onClose()
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        Label("SAVE CURRENT SETTINGS AS", Modifier.padding(start = 16.dp, bottom = 8.dp), size = 13.sp, color = Ios.secondary, spacing = 0.2.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f).background(Ios.row, Continuous(14.dp)).padding(horizontal = 14.dp, vertical = 14.dp)) {
                IosTextField(name, { name = it }, "Game or profile name")
            }
            Key("Save", Modifier.size(width = 84.dp, height = 50.dp), KeyStyle.Primary, Continuous(14.dp), 16.sp, FontWeight.SemiBold,
                onDown = { if (name.isNotBlank()) { Prefs.saveProfile(name.trim()); name = ""; onClose() } })
        }
        val cur = all.firstOrNull { it.name == Prefs.activeProfile }
        if (cur != null && !cur.builtIn) {
            Spacer(Modifier.height(14.dp))
            Column(Modifier.fillMaxWidth().background(Ios.row, Continuous(18.dp))) {
                ListRow("Delete \"${cur.name}\"", titleColor = Color(0xFFFF453A), separator = false) { Prefs.deleteProfile(cur.name); onClose() }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
fun GamepadPage(hid: HidController, onLandscape: () -> Unit) {
    PadMotion(hid)
    var sheet by remember { mutableStateOf(false) }
    val style = Prefs.gamepadStyle
    val s = Prefs.buttonScale
    val pill = RoundedCornerShape(50)
    val c = centerLabels(style)
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Chip("Profile: ${Prefs.activeProfile}  ⌄", false) { sheet = true }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Key("Tilt", Modifier.size(width = 60.dp, height = 32.dp), KeyStyle.Glass, pill, 14.sp, FontWeight.Medium,
                        active = Prefs.tiltSteer, onDown = { Prefs.tiltSteer = !Prefs.tiltSteer })
                    TintedButton("Landscape", onLandscape)
                }
            }
            Row(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceEvenly) {
                    Shoulders(hid, true, style, 64.dp, 42.dp)
                    Stick(128.dp) { x, y -> hid.padStick(true, x, y) }
                    DPad(hid, 50.dp * s)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Key(c[0], Modifier.size(width = 58.dp, height = 34.dp), KeyStyle.Glass, pill, 13.sp, FontWeight.Medium, onDown = { hid.padButton(6, true) }, onUp = { hid.padButton(6, false) })
                    Spacer(Modifier.height(10.dp))
                    Key(c[1], Modifier.size(width = 58.dp, height = 34.dp), KeyStyle.Glass, pill, 13.sp, FontWeight.Medium, onDown = { hid.padButton(7, true) }, onUp = { hid.padButton(7, false) })
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceEvenly) {
                    Shoulders(hid, false, style, 64.dp, 42.dp)
                    FaceButtons(hid, 50.dp * s, style)
                    Stick(128.dp) { x, y -> hid.padStick(false, x, y) }
                }
            }
        }
        ProfileSheet(sheet) { sheet = false }
    }
}

@Composable
fun LandscapePad(hid: HidController, onExit: () -> Unit) {
    PadMotion(hid)
    val ctx = LocalContext.current
    val gyro = remember { hasGyro(ctx) }
    val style = Prefs.gamepadStyle
    val s = Prefs.buttonScale
    val c = centerLabels(style)
    val pill = RoundedCornerShape(50)
    Row(
        Modifier.fillMaxSize().background(Ios.bg).displayCutoutPadding().padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
            Shoulders(hid, true, style, 72.dp, 38.dp)
            DPad(hid, 42.dp * s)
            Stick(104.dp) { x, y -> hid.padStick(true, x, y) }
        }
        Column(
            Modifier.fillMaxHeight().weight(1f).padding(horizontal = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Key(c[0], Modifier.size(width = 64.dp, height = 32.dp), KeyStyle.Glass, pill, 13.sp, FontWeight.Medium, onDown = { hid.padButton(6, true) }, onUp = { hid.padButton(6, false) })
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).background(if (hid.connected) Ios.green else Ios.gray, CircleShape))
                    Spacer(Modifier.width(6.dp))
                    Label(if (hid.connected) (hid.hostName ?: "Connected") else "Not Connected", size = 12.sp, color = Ios.secondary, spacing = 0.sp)
                }
                Key(c[1], Modifier.size(width = 64.dp, height = 32.dp), KeyStyle.Glass, pill, 13.sp, FontWeight.Medium, onDown = { hid.padButton(7, true) }, onUp = { hid.padButton(7, false) })
            }
            TouchSurface(hid, Modifier.fillMaxWidth().weight(1f).padding(vertical = 10.dp), "Touchpad")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Key("Tilt", Modifier.size(width = 56.dp, height = 32.dp), KeyStyle.Glass, pill, 13.sp, FontWeight.Medium,
                    active = Prefs.tiltSteer, onDown = { Prefs.tiltSteer = !Prefs.tiltSteer })
                if (gyro) Key("Gyro", Modifier.size(width = 56.dp, height = 32.dp), KeyStyle.Glass, pill, 13.sp, FontWeight.Medium,
                    active = Prefs.gyroAim, onDown = { Prefs.gyroAim = !Prefs.gyroAim })
                TintedButton("Done", onExit)
            }
        }
        Column(Modifier.fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
            Shoulders(hid, false, style, 72.dp, 38.dp)
            FaceButtons(hid, 42.dp * s, style)
            Stick(104.dp) { x, y -> hid.padStick(false, x, y) }
        }
    }
}
