package com.fluidstuffs.padhid

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.irisui.core.IrisIcon
import dev.irisui.core.IrisIcons
import dev.irisui.core.IrisText
import dev.irisui.core.IrisTheme
import dev.irisui.core.irisDarkColors
import dev.irisui.effects.TouchDragAxes
import dev.irisui.effects.touchMotion
import dev.irisui.navigation.IrisChip
import dev.irisui.ui.IrisApp
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

val Gold = Color(0xFFE6B94D)
private val OnGold = Color(0xFF1A1405)

@Composable
fun FluidPadApp(hid: HidController, landscape: Boolean, onLandscape: (Boolean) -> Unit, onDiscoverable: () -> Unit) {
    IrisApp(darkTheme = true, colors = irisDarkColors().copy(accent = Gold, onAccent = OnGold)) {
        var tab by remember { mutableIntStateOf(0) }
        BackHandler(enabled = landscape) { onLandscape(false) }
        if (landscape) {
            LandscapePad(hid) { onLandscape(false) }
        } else {
            // Flat, blur-free layout on purpose: glass blur is too heavy for low-end GPUs.
            Column(Modifier.fillMaxSize().background(Color.Black).statusBarsPadding()) {
                Header(hid, onDiscoverable)
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    when (tab) { 0 -> Touchpad(hid); 1 -> Keys(hid); else -> Pad(hid) { onLandscape(true) } }
                }
                NavBar(tab) { tab = it }
            }
        }
    }
}

@Composable
fun NavBar(tab: Int, onTab: (Int) -> Unit) {
    val items = remember {
        listOf(
            Triple("Touchpad", IrisIcons.Tune, IrisIcons.Tune),
            Triple("Keys", IrisIcons.Grid, IrisIcons.GridFilled),
            Triple("Gamepad", IrisIcons.Star, IrisIcons.StarFilled),
        )
    }
    Row(
        Modifier.navigationBarsPadding().padding(horizontal = 24.dp, vertical = 10.dp)
            .fillMaxWidth().height(60.dp)
            .clip(IrisTheme.shapes.pill).background(IrisTheme.colors.surface)
    ) {
        items.forEachIndexed { i, (label, icon, filled) ->
            val c = if (tab == i) Gold else IrisTheme.colors.contentSecondary
            Column(
                Modifier.weight(1f).fillMaxHeight().pointerInput(Unit) { detectTapGestures { onTab(i) } },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                IrisIcon(if (tab == i) filled else icon, label, tint = c, size = 22.dp)
                IrisText(label, style = IrisTheme.typography.body.copy(fontSize = 10.sp), color = c)
            }
        }
    }
}

@Composable
fun Header(hid: HidController, onDiscoverable: () -> Unit) {
    LaunchedEffect(hid.status) { hid.refreshBonded() }
    Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IrisText(
                "FluidPad",
                style = IrisTheme.typography.body.copy(fontFamily = FontFamily.Serif, fontSize = 28.sp, letterSpacing = 0.5.sp),
                color = Gold,
            )
            Spacer(Modifier.weight(1f))
            Box(Modifier.size(8.dp).clip(CircleShape).background(if (hid.connected) Gold else Color(0xFF7A1F2B)))
            Spacer(Modifier.width(8.dp))
            IrisText(hid.status, style = IrisTheme.typography.body.copy(fontSize = 12.sp), color = IrisTheme.colors.contentSecondary)
        }
        Row(Modifier.padding(top = 12.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IrisChip("Make discoverable", selected = false, onClick = onDiscoverable)
            hid.bonded.forEach { d ->
                IrisChip(hid.nameOf(d), selected = hid.hostAddress == d.address, onClick = { hid.connect(d) })
            }
        }
    }
}

@Composable
fun HoldKey(
    label: String,
    modifier: Modifier = Modifier,
    shape: Shape = IrisTheme.shapes.field,
    active: Boolean = false,
    onDown: () -> Unit,
    onUp: () -> Unit,
) {
    Box(
        modifier
            .touchMotion(shape = shape, dragAxes = TouchDragAxes.None, claimAxes = TouchDragAxes.None)
            .clip(shape)
            .background(if (active) Gold else IrisTheme.colors.surface)
            .pointerInput(Unit) {
                detectTapGestures(onPress = { onDown(); tryAwaitRelease(); onUp() })
            },
        contentAlignment = Alignment.Center,
    ) {
        IrisText(
            label,
            style = IrisTheme.typography.body.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium),
            color = if (active) OnGold else Color.Unspecified,
        )
    }
}

// ------------------------------------------------ Touchpad
@Composable
fun TouchSurface(hid: HidController, modifier: Modifier, label: String) {
    val sens = 1.7f
    Box(
        modifier
            .clip(IrisTheme.shapes.card)
            .background(IrisTheme.colors.surface)
            .drawBehind { drawRect(Brush.radialGradient(listOf(Gold.copy(alpha = 0.09f), Color.Transparent))) }
            .pointerInput(Unit) {
                var remX = 0f; var remY = 0f; var scrollAcc = 0f
                awaitEachGesture {
                    awaitFirstDown()
                    val t0 = System.currentTimeMillis()
                    var maxFingers = 1; var moved = 0f
                    do {
                        val ev = awaitPointerEvent()
                        val down = ev.changes.filter { it.pressed }
                        maxFingers = max(maxFingers, down.size)
                        if (down.size >= 2) {
                            scrollAcc += down.map { it.positionChange().y }.average().toFloat() / 14f
                            val n = scrollAcc.toInt()
                            if (n != 0) { hid.mouseMove(0, 0, n); scrollAcc -= n }
                            moved += 99f
                        } else if (down.size == 1) {
                            val d = down[0].positionChange()
                            moved += abs(d.x) + abs(d.y)
                            remX += d.x * sens; remY += d.y * sens
                            val ix = remX.toInt(); val iy = remY.toInt()
                            if (ix != 0 || iy != 0) { hid.mouseMove(ix, iy); remX -= ix; remY -= iy }
                        }
                        ev.changes.forEach { it.consume() }
                    } while (ev.changes.any { it.pressed })
                    val quick = System.currentTimeMillis() - t0 < 260
                    if (moved < 14f && quick) hid.click(1)
                    else if (maxFingers >= 2 && moved < 120f && quick) hid.click(2)
                }
            },
        contentAlignment = Alignment.BottomCenter,
    ) {
        IrisText(
            label,
            style = IrisTheme.typography.body.copy(fontSize = 11.sp, letterSpacing = 1.sp),
            color = IrisTheme.colors.contentTertiary,
            modifier = Modifier.padding(12.dp),
        )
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
        IrisText(
            "Tap ⇧ / Ctrl / Alt / Win first, then a key, for combos like Ctrl+C.",
            style = IrisTheme.typography.body.copy(fontSize = 11.sp),
            color = IrisTheme.colors.contentTertiary,
            modifier = Modifier.padding(8.dp),
        )
    }
}

// ------------------------------------------------ Gamepad pieces
@Composable
fun Stick(size: Dp, onMove: (Int, Int) -> Unit) {
    var off by remember { mutableStateOf(Offset.Zero) }
    val maxR = with(LocalDensity.current) { size.toPx() / 2f * 0.62f }
    Box(
        Modifier.size(size).clip(CircleShape).background(IrisTheme.colors.surface)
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
    val trig: @Composable () -> Unit = {
        HoldKey(trigLabel, m, onDown = { hid.padTrigger(left, 255) }, onUp = { hid.padTrigger(left, 0) })
    }
    val bump: @Composable () -> Unit = {
        val bit = if (left) 4 else 5
        HoldKey(bumpLabel, m, onDown = { hid.padButton(bit, true) }, onUp = { hid.padButton(bit, false) })
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (left) { trig(); bump() } else { bump(); trig() }
    }
}

private val XboxFace = listOf("Y", "X", "B", "A")
private val PsFace = listOf("△", "□", "○", "✕")

// ------------------------------------------------ Gamepad (portrait)
@Composable
fun Pad(hid: HidController, onLandscape: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.End) {
            IrisChip("Landscape ⤢", selected = false, onClick = onLandscape)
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
        // left: shoulders, d-pad up, stick down (PS5 asymmetry)
        Column(Modifier.fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
            Shoulders(hid, true, "L2", "L1", 72.dp, 38.dp)
            DPad(hid, 42.dp)
            Stick(104.dp) { x, y -> hid.padStick(true, x, y) }
        }
        // center: Create / status / Options, touchpad (moves the mouse), exit
        Column(
            Modifier.fillMaxHeight().weight(1f).padding(horizontal = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                HoldKey("Create", Modifier.size(width = 64.dp, height = 34.dp), onDown = { hid.padButton(6, true) }, onUp = { hid.padButton(6, false) })
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(if (hid.connected) Gold else Color(0xFF7A1F2B)))
                    Spacer(Modifier.width(6.dp))
                    IrisText(hid.status, style = IrisTheme.typography.body.copy(fontSize = 11.sp), color = IrisTheme.colors.contentSecondary, maxLines = 1)
                }
                HoldKey("Options", Modifier.size(width = 64.dp, height = 34.dp), onDown = { hid.padButton(7, true) }, onUp = { hid.padButton(7, false) })
            }
            TouchSurface(hid, Modifier.fillMaxWidth().weight(1f).padding(vertical = 10.dp), "touchpad")
            HoldKey("Exit landscape", Modifier.size(width = 130.dp, height = 34.dp), onDown = onExit, onUp = {})
        }
        // right: shoulders, face buttons up, stick down
        Column(Modifier.fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
            Shoulders(hid, false, "R2", "R1", 72.dp, 38.dp)
            FaceButtons(hid, 42.dp, PsFace)
            Stick(104.dp) { x, y -> hid.padStick(false, x, y) }
        }
    }
}
