package com.fluidstuffs.padhid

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
import dev.irisui.core.IrisIcons
import dev.irisui.core.IrisText
import dev.irisui.core.IrisTheme
import dev.irisui.core.irisDarkColors
import dev.irisui.effects.TouchDragAxes
import dev.irisui.effects.touchMotion
import dev.irisui.navigation.IrisBottomNavPill
import dev.irisui.navigation.IrisChip
import dev.irisui.navigation.IrisScaffold
import dev.irisui.navigation.NavItem
import dev.irisui.ui.IrisApp
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

val Gold = Color(0xFFE6B94D)
private val OnGold = Color(0xFF1A1405)

@Composable
fun FluidPadApp(hid: HidController, onDiscoverable: () -> Unit) {
    IrisApp(darkTheme = true, colors = irisDarkColors().copy(accent = Gold, onAccent = OnGold)) {
        var tab by remember { mutableIntStateOf(0) }
        val items = remember {
            listOf(
                NavItem("Touchpad", IrisIcons.Tune),
                NavItem("Keys", IrisIcons.Grid, IrisIcons.GridFilled),
                NavItem("Gamepad", IrisIcons.Star, IrisIcons.StarFilled),
            )
        }
        IrisScaffold(bottomBar = { IrisBottomNavPill(items, tab, { tab = it }) }) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                Header(hid, onDiscoverable)
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    when (tab) { 0 -> Touchpad(hid); 1 -> Keys(hid); else -> Pad(hid) }
                }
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
fun Touchpad(hid: HidController) {
    val sens = 1.7f
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            Modifier.weight(1f).fillMaxWidth()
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
                "tap to click · two fingers to scroll",
                style = IrisTheme.typography.body.copy(fontSize = 11.sp, letterSpacing = 1.sp),
                color = IrisTheme.colors.contentTertiary,
                modifier = Modifier.padding(16.dp),
            )
        }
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

// ------------------------------------------------ Gamepad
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
fun Pad(hid: HidController) {
    val round: Shape = CircleShape
    val b = Modifier.size(50.dp)
    val small = Modifier.size(width = 64.dp, height = 44.dp)
    val mid = Modifier.size(width = 56.dp, height = 36.dp)
    Row(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceEvenly) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HoldKey("LT", small, onDown = { hid.padTrigger(true, 255) }, onUp = { hid.padTrigger(true, 0) })
                HoldKey("LB", small, onDown = { hid.padButton(4, true) }, onUp = { hid.padButton(4, false) })
            }
            Stick(128.dp) { x, y -> hid.padStick(true, x, y) }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                HoldKey("▲", b, onDown = { hid.padDpad(1, true) }, onUp = { hid.padDpad(1, false) })
                Row(horizontalArrangement = Arrangement.spacedBy(44.dp)) {
                    HoldKey("◀", b, onDown = { hid.padDpad(8, true) }, onUp = { hid.padDpad(8, false) })
                    HoldKey("▶", b, onDown = { hid.padDpad(2, true) }, onUp = { hid.padDpad(2, false) })
                }
                HoldKey("▼", b, onDown = { hid.padDpad(4, true) }, onUp = { hid.padDpad(4, false) })
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            HoldKey("Back", mid, onDown = { hid.padButton(6, true) }, onUp = { hid.padButton(6, false) })
            Spacer(Modifier.height(10.dp))
            HoldKey("Start", mid, onDown = { hid.padButton(7, true) }, onUp = { hid.padButton(7, false) })
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceEvenly) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HoldKey("RB", small, onDown = { hid.padButton(5, true) }, onUp = { hid.padButton(5, false) })
                HoldKey("RT", small, onDown = { hid.padTrigger(false, 255) }, onUp = { hid.padTrigger(false, 0) })
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                HoldKey("Y", b, round, onDown = { hid.padButton(3, true) }, onUp = { hid.padButton(3, false) })
                Row(horizontalArrangement = Arrangement.spacedBy(44.dp)) {
                    HoldKey("X", b, round, onDown = { hid.padButton(2, true) }, onUp = { hid.padButton(2, false) })
                    HoldKey("B", b, round, onDown = { hid.padButton(1, true) }, onUp = { hid.padButton(1, false) })
                }
                HoldKey("A", b, round, onDown = { hid.padButton(0, true) }, onUp = { hid.padButton(0, false) })
            }
            Stick(128.dp) { x, y -> hid.padStick(false, x, y) }
        }
    }
}
