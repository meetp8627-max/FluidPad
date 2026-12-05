package com.fluidstuffs.padhid

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarItem
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

val Gold = Color(0xFFE6B94D)
private val OnGold = Color(0xFF1A1405)
private val Oxblood = Color(0xFF7A1F2B)

/** HyperOS (Miuix) dark scheme, re-keyed to the FluidPad gold accent on true black. */
private val FluidColors = darkColorScheme(
    primary = Gold,
    onPrimary = OnGold,
    primaryVariant = Color(0xFFC99A2E),
    onPrimaryVariant = Color(0xFFF5E2A8),
    primaryContainer = Color(0xFFB8892B),
    onPrimaryContainer = OnGold,
    background = Color.Black,
    surface = Color.Black,
    surfaceVariant = Color(0xFF111113),
    surfaceContainer = Color(0xFF151517),
    surfaceContainerHigh = Color(0xFF1D1D21),
    surfaceContainerHighest = Color(0xFF26262B),
)

// ------------------------------------------------ icons (Material paths, drawn in code)
private fun icon(name: String, path: String, evenOdd: Boolean = false): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).addPath(
        pathData = addPathNodes(path),
        pathFillType = if (evenOdd) PathFillType.EvenOdd else PathFillType.NonZero,
        fill = SolidColor(Color.Black),
    ).build()

private object FpIcons {
    val Touchpad = icon(
        "touchpad",
        "M4,4h16a2,2 0 0 1 2,2v12a2,2 0 0 1 -2,2H4a2,2 0 0 1 -2,-2V6a2,2 0 0 1 2,-2zM4,6v8h16V6H4zM4,16v2h7v-2H4zM13,16v2h7v-2h-7z",
        evenOdd = true,
    )
    val Keyboard = icon(
        "keyboard",
        "M20,5L4,5c-1.1,0 -1.99,0.9 -1.99,2L2,17c0,1.1 0.9,2 2,2h16c1.1,0 2,-0.9 2,-2L22,7c0,-1.1 -0.9,-2 -2,-2zM11,8h2v2h-2L11,8zM11,11h2v2h-2v-2zM8,8h2v2L8,10L8,8zM8,11h2v2L8,13v-2zM5,11h2v2L5,13v-2zM5,8h2v2L5,10L5,8zM8,17h8v-2L8,15v2zM16,13h-2v-2h2v2zM16,10h-2L14,8h2v2zM19,13h-2v-2h2v2zM19,10h-2L17,8h2v2z",
    )
    val Gamepad = icon(
        "gamepad",
        "M21,6H3c-1.1,0 -2,0.9 -2,2v8c0,1.1 0.9,2 2,2h18c1.1,0 1.99,-0.9 1.99,-2L23,8c0,-1.1 -0.9,-2 -2,-2zM11,13H8v3H6v-3H3v-2h3V8h2v3h3v2zM15.5,15c-0.83,0 -1.5,-0.67 -1.5,-1.5s0.67,-1.5 1.5,-1.5 1.5,0.67 1.5,1.5 -0.67,1.5 -1.5,1.5zM19.5,12c-0.83,0 -1.5,-0.67 -1.5,-1.5S18.67,9 19.5,9s1.5,0.67 1.5,1.5 -0.67,1.5 -1.5,1.5z",
    )
}

// ------------------------------------------------ root
@Composable
fun FluidPadApp(hid: HidController, landscape: Boolean, onLandscape: (Boolean) -> Unit, onDiscoverable: () -> Unit) {
    MiuixTheme(colors = FluidColors) {
        var tab by remember { mutableIntStateOf(0) }
        BackHandler(enabled = landscape) { onLandscape(false) }
        if (landscape) {
            LandscapePad(hid) { onLandscape(false) }
        } else {
            Column(Modifier.fillMaxSize().background(Color.Black).statusBarsPadding()) {
                Header(hid, onDiscoverable)
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    when (tab) { 0 -> Touchpad(hid); 1 -> Keys(hid); else -> Pad(hid) { onLandscape(true) } }
                }
                NavigationBar {
                    NavigationBarItem(selected = tab == 0, onClick = { tab = 0 }, icon = FpIcons.Touchpad, label = "Touchpad")
                    NavigationBarItem(selected = tab == 1, onClick = { tab = 1 }, icon = FpIcons.Keyboard, label = "Keys")
                    NavigationBarItem(selected = tab == 2, onClick = { tab = 2 }, icon = FpIcons.Gamepad, label = "Gamepad")
                }
            }
        }
    }
}

@Composable
fun Pill(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(50))
            .background(if (selected) Gold else MiuixTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(text, fontSize = 13.sp, color = if (selected) OnGold else MiuixTheme.colorScheme.onSurface)
    }
}

@Composable
fun Header(hid: HidController, onDiscoverable: () -> Unit) {
    LaunchedEffect(hid.status) { hid.refreshBonded() }
    val speed = if (hid.connected && hid.sendMs > 0) " · ${hid.sendMs} ms" else ""
    Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("FluidPad", color = Gold, fontFamily = FontFamily.Serif, fontSize = 28.sp, letterSpacing = 0.5.sp)
            Spacer(Modifier.weight(1f))
            Box(Modifier.size(8.dp).clip(CircleShape).background(if (hid.connected) Gold else Oxblood))
            Spacer(Modifier.width(8.dp))
            Text(hid.status + speed, fontSize = 12.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, maxLines = 1)
        }
        Row(Modifier.padding(top = 12.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("Make discoverable", false, onDiscoverable)
            hid.bonded.forEach { d -> Pill(hid.nameOf(d), hid.hostAddress == d.address) { hid.connect(d) } }
        }
    }
}

@Composable
fun HoldKey(
    label: String,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp),
    active: Boolean = false,
    onDown: () -> Unit,
    onUp: () -> Unit,
) {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (pressed) 0.93f else 1f, spring(dampingRatio = 0.6f, stiffness = 900f), label = "key")
    val lit = active || pressed
    Box(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .background(if (lit) Gold else MiuixTheme.colorScheme.surfaceContainerHigh)
            .pointerInput(Unit) {
                detectTapGestures(onPress = { pressed = true; onDown(); tryAwaitRelease(); pressed = false; onUp() })
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = if (lit) OnGold else MiuixTheme.colorScheme.onSurface)
    }
}

// ------------------------------------------------ Touchpad
@Composable
fun TouchSurface(hid: HidController, modifier: Modifier, label: String) {
    val sens = 1.7f
    Box(
        modifier
            .clip(RoundedCornerShape(26.dp))
            .background(MiuixTheme.colorScheme.surfaceContainer)
            .background(Brush.radialGradient(listOf(Gold.copy(alpha = 0.09f), Color.Transparent)))
            .pointerInput(Unit) {
                var remX = 0f; var remY = 0f; var scrollAcc = 0f
                awaitEachGesture {
                    awaitFirstDown()
                    val t0 = System.currentTimeMillis()
                    var maxFingers = 1; var moved = 0f
                    do {
                        val ev = awaitPointerEvent()
                        var n = 0; var sumDy = 0f; var first: PointerInputChange? = null
                        for (c in ev.changes) if (c.pressed) { n++; sumDy += c.positionChange().y; if (first == null) first = c }
                        maxFingers = max(maxFingers, n)
                        if (n >= 2) {
                            scrollAcc += (sumDy / n) / 14f
                            val k = scrollAcc.toInt()
                            if (k != 0) { hid.mouseMove(0, 0, k); scrollAcc -= k }
                            moved += 99f
                        } else if (n == 1 && first != null) {
                            val d = first.positionChange()
                            val mag = abs(d.x) + abs(d.y)
                            moved += mag
                            // mild pointer acceleration: fast flicks cover more screen per report
                            val gain = sens * (1f + min(mag / 25f, 1.2f))
                            remX += d.x * gain; remY += d.y * gain
                            val ix = remX.toInt(); val iy = remY.toInt()
                            if (ix != 0 || iy != 0) { hid.mouseMove(ix, iy); remX -= ix; remY -= iy }
                        }
                        for (c in ev.changes) c.consume()
                    } while (ev.changes.any { it.pressed })
                    val quick = System.currentTimeMillis() - t0 < 260
                    if (moved < 14f && quick) hid.click(1)
                    else if (maxFingers >= 2 && moved < 120f && quick) hid.click(2)
                }
            },
        contentAlignment = Alignment.BottomCenter,
    ) {
        Text(label, fontSize = 11.sp, letterSpacing = 1.sp, color = MiuixTheme.colorScheme.onSurfaceVariantActions, modifier = Modifier.padding(12.dp))
    }
}

@Composable
fun Touchpad(hid: HidController) {
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TouchSurface(hid, Modifier.weight(1f).fillMaxWidth(), "tap to click · two fingers to scroll")
        Row(Modifier.fillMaxWidth().height(64.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HoldKey("Left", Modifier.weight(1f).fillMaxHeight(), onDown = { hid.mouseButton(1, true) }, onUp = { hid.mouseButton(1, false) })
            HoldKey("Right", Modifier.weight(1f).fillMaxHeight(), onDown = { hid.mouseButton(2, true) }, onUp = { hid.mouseButton(2, false) })
        }
    }
}

// ------------------------------------------------ Keyboard
data class K(val label: String, val usage: Int, val w: Float = 1f, val mod: Int = 0)

private fun letters(s: String) = s.map { K(it.uppercase(), 0x04 + (it - 'a')) }
private val rows: List<List<K>> = listOf(
    listOf(K("Esc", 0x29, 1.3f)) + (1..9).map { K("$it", 0x1D + it) } + K("0", 0x27) + K("⌫", 0x2A, 1.3f),
    listOf(K("Tab", 0x2B, 1.3f)) + letters("qwertyuiop"),
    letters("asdfghjkl") + K("⏎", 0x28, 1.5f),
    listOf(K("⇧", 0, 1.5f, 0x02)) + letters("zxcvbnm") + K(",", 0x36) + K(".", 0x37),
    listOf(
        K("Ctrl", 0, 1.2f, 0x01), K("Win", 0, 1.2f, 0x08), K("Alt", 0, 1.2f, 0x04), K("Space", 0x2C, 3.6f),
        K("←", 0x50), K("↓", 0x51), K("↑", 0x52), K("→", 0x4F),
    ),
)

@Composable
fun Keys(hid: HidController) {
    Column(Modifier.fillMaxSize().padding(horizontal = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        rows.forEach { row ->
            Row(Modifier.fillMaxWidth().height(54.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                row.forEach { k ->
                    if (k.mod != 0)
                        HoldKey(k.label, Modifier.weight(k.w).fillMaxHeight(), active = (hid.mods and k.mod) != 0,
                            onDown = { hid.toggleMod(k.mod) }, onUp = {})
                    else
                        HoldKey(k.label, Modifier.weight(k.w).fillMaxHeight(),
                            onDown = { hid.keyDown(k.usage) }, onUp = { hid.keyUp() })
                }
            }
        }
        Text(
            "Tap ⇧ / Ctrl / Alt / Win first, then a key, for combos like Ctrl+C.",
            fontSize = 11.sp, color = MiuixTheme.colorScheme.onSurfaceVariantActions, modifier = Modifier.padding(8.dp),
        )
    }
}

// ------------------------------------------------ Gamepad pieces
@Composable
fun Stick(size: Dp, onMove: (Int, Int) -> Unit) {
    var off by remember { mutableStateOf(Offset.Zero) }
    val maxR = with(LocalDensity.current) { size.toPx() / 2f * 0.62f }
    Box(
        Modifier.size(size).clip(CircleShape).background(MiuixTheme.colorScheme.surfaceContainer)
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
                .size(size * 0.42f).clip(CircleShape)
                .background(Brush.radialGradient(listOf(Gold, Color(0xFF8A6A1E))))
        )
    }
}

@Composable
fun DPad(hid: HidController, k: Dp) {
    val b = Modifier.size(k)
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        HoldKey("▲", b, onDown = { hid.padDpad(1, true) }, onUp = { hid.padDpad(1, false) })
        Row(horizontalArrangement = Arrangement.spacedBy(k + 6.dp)) {
            HoldKey("◀", b, onDown = { hid.padDpad(8, true) }, onUp = { hid.padDpad(8, false) })
            HoldKey("▶", b, onDown = { hid.padDpad(2, true) }, onUp = { hid.padDpad(2, false) })
        }
        HoldKey("▼", b, onDown = { hid.padDpad(4, true) }, onUp = { hid.padDpad(4, false) })
    }
}

/** labels = top, left, right, bottom  (pad bits 3, 2, 1, 0) */
@Composable
fun FaceButtons(hid: HidController, k: Dp, labels: List<String>) {
    val b = Modifier.size(k)
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        HoldKey(labels[0], b, CircleShape, onDown = { hid.padButton(3, true) }, onUp = { hid.padButton(3, false) })
        Row(horizontalArrangement = Arrangement.spacedBy(k + 6.dp)) {
            HoldKey(labels[1], b, CircleShape, onDown = { hid.padButton(2, true) }, onUp = { hid.padButton(2, false) })
            HoldKey(labels[2], b, CircleShape, onDown = { hid.padButton(1, true) }, onUp = { hid.padButton(1, false) })
        }
        HoldKey(labels[3], b, CircleShape, onDown = { hid.padButton(0, true) }, onUp = { hid.padButton(0, false) })
    }
}

@Composable
fun Shoulders(hid: HidController, left: Boolean, trigLabel: String, bumpLabel: String, w: Dp, h: Dp) {
    val m = Modifier.size(width = w, height = h)
    val bit = if (left) 4 else 5
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (left) {
            HoldKey(trigLabel, m, onDown = { hid.padTrigger(true, 255) }, onUp = { hid.padTrigger(true, 0) })
            HoldKey(bumpLabel, m, onDown = { hid.padButton(bit, true) }, onUp = { hid.padButton(bit, false) })
        } else {
            HoldKey(bumpLabel, m, onDown = { hid.padButton(bit, true) }, onUp = { hid.padButton(bit, false) })
            HoldKey(trigLabel, m, onDown = { hid.padTrigger(false, 255) }, onUp = { hid.padTrigger(false, 0) })
        }
    }
}

private val XboxFace = listOf("Y", "X", "B", "A")
private val PsFace = listOf("△", "□", "○", "✕")

// ------------------------------------------------ Gamepad (portrait)
@Composable
fun Pad(hid: HidController, onLandscape: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.End) {
            Pill("Landscape ⤢", false, onLandscape)
        }
        Row(
            Modifier.weight(1f).fillMaxWidth().padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceEvenly) {
                Shoulders(hid, true, "LT", "LB", 64.dp, 44.dp)
                Stick(128.dp) { x, y -> hid.padStick(true, x, y) }
                DPad(hid, 50.dp)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                HoldKey("Back", Modifier.size(width = 56.dp, height = 36.dp), onDown = { hid.padButton(6, true) }, onUp = { hid.padButton(6, false) })
                Spacer(Modifier.height(10.dp))
                HoldKey("Start", Modifier.size(width = 56.dp, height = 36.dp), onDown = { hid.padButton(7, true) }, onUp = { hid.padButton(7, false) })
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceEvenly) {
                Shoulders(hid, false, "RT", "RB", 64.dp, 44.dp)
                FaceButtons(hid, 50.dp, XboxFace)
                Stick(128.dp) { x, y -> hid.padStick(false, x, y) }
            }
        }
    }
}

// ------------------------------------------------ Gamepad (landscape, PS5-style)
@Composable
fun LandscapePad(hid: HidController, onExit: () -> Unit) {
    Row(
        Modifier.fillMaxSize().background(Color.Black).displayCutoutPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
            Shoulders(hid, true, "L2", "L1", 72.dp, 38.dp)
            DPad(hid, 42.dp)
            Stick(104.dp) { x, y -> hid.padStick(true, x, y) }
        }
        Column(
            Modifier.fillMaxHeight().weight(1f).padding(horizontal = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                HoldKey("Create", Modifier.size(width = 64.dp, height = 34.dp), onDown = { hid.padButton(6, true) }, onUp = { hid.padButton(6, false) })
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(if (hid.connected) Gold else Oxblood))
                    Spacer(Modifier.width(6.dp))
                    Text(hid.status, fontSize = 11.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, maxLines = 1)
                }
                HoldKey("Options", Modifier.size(width = 64.dp, height = 34.dp), onDown = { hid.padButton(7, true) }, onUp = { hid.padButton(7, false) })
            }
            TouchSurface(hid, Modifier.fillMaxWidth().weight(1f).padding(vertical = 10.dp), "touchpad")
            HoldKey("Exit landscape", Modifier.size(width = 130.dp, height = 34.dp), onDown = onExit, onUp = {})
        }
        Column(Modifier.fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
            Shoulders(hid, false, "R2", "R1", 72.dp, 38.dp)
            FaceButtons(hid, 42.dp, PsFace)
            Stick(104.dp) { x, y -> hid.padStick(false, x, y) }
        }
    }
}
