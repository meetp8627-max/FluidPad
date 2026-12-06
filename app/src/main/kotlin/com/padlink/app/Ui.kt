package com.padlink.app

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// ============================================================ design tokens (iOS dark)
object Ios {
    val bg = Color.Black
    val grouped = Color(0xFF1C1C1E)
    val elevated = Color(0xFF2C2C2E)
    val separator = Color(0xFF38383A)
    val label = Color.White
    val secondary = Color(0x99EBEBF5)
    val tertiary = Color(0x4DEBEBF5)
    val gray = Color(0xFF8E8E93)
    val blue = Color(0xFF0A84FF)
    val green = Color(0xFF30D158)
    val keyLetter = Color(0xFF5F5F63)
    val keyFn = Color(0xFF3E3E42)
    val keyDown = Color(0xFF8B8B90)
    val kbBg = Color(0xFF1B1B1D)
    val glassEdge = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.38f), Color.White.copy(alpha = 0.06f)))
}

val Sf = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)
val SfDisplay = FontFamily(Font(R.font.inter_display_bold, FontWeight.Bold))

@Composable
fun Label(
    text: String,
    modifier: Modifier = Modifier,
    size: TextUnit = 17.sp,
    weight: FontWeight = FontWeight.Normal,
    color: Color = Ios.label,
    align: TextAlign = TextAlign.Unspecified,
    spacing: TextUnit = (-0.3).sp,
    family: FontFamily = Sf,
    maxLines: Int = 1,
) {
    BasicText(
        text, modifier,
        TextStyle(color = color, fontSize = size, fontWeight = weight, fontFamily = family, letterSpacing = spacing, textAlign = align),
        overflow = TextOverflow.Ellipsis, maxLines = maxLines,
    )
}

// ============================================================ continuous (Apple-style) corners
class Continuous(private val radius: Dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val r = min(with(density) { radius.toPx() }, min(size.width, size.height) / 2f / 1.528665f)
        return Outline.Generic(continuousPath(size.width, size.height, r))
    }
    override fun equals(other: Any?) = other is Continuous && other.radius == radius
    override fun hashCode() = radius.hashCode()
}

private fun continuousPath(w: Float, h: Float, r: Float): Path {
    val p = Path()
    // corner = (cx, cy, ux, uy, vx, vy): u points back along the incoming edge, v along the outgoing one
    val corners = arrayOf(
        floatArrayOf(w, 0f, -1f, 0f, 0f, 1f),
        floatArrayOf(w, h, 0f, -1f, -1f, 0f),
        floatArrayOf(0f, h, 1f, 0f, 0f, -1f),
        floatArrayOf(0f, 0f, 0f, 1f, 1f, 0f),
    )
    p.moveTo(1.528665f * r, 0f)
    for (c in corners) {
        val cx = c[0]; val cy = c[1]; val ux = c[2]; val uy = c[3]; val vx = c[4]; val vy = c[5]
        fun x(a: Float, b: Float) = cx + r * (a * ux + b * vx)
        fun y(a: Float, b: Float) = cy + r * (a * uy + b * vy)
        p.lineTo(x(1.528665f, 0f), y(1.528665f, 0f))
        p.cubicTo(x(1.08849296f, 0f), y(1.08849296f, 0f), x(0.86840694f, 0f), y(0.86840694f, 0f), x(0.63149379f, 0.07491139f), y(0.63149379f, 0.07491139f))
        p.cubicTo(x(0.37282392f, 0.16906013f), y(0.37282392f, 0.16906013f), x(0.16906013f, 0.37282392f), y(0.16906013f, 0.37282392f), x(0.07491139f, 0.63149379f), y(0.07491139f, 0.63149379f))
        p.cubicTo(x(0f, 0.86840694f), y(0f, 0.86840694f), x(0f, 1.08849296f), y(0f, 1.08849296f), x(0f, 1.528665f), y(0f, 1.528665f))
    }
    p.close()
    return p
}

// ============================================================ glyphs (SF-Symbols-style, drawn in code)
enum class GlyphKind { Trackpad, Keyboard, Gamepad, Bluetooth, Check }

@Composable
fun Glyph(kind: GlyphKind, color: Color, box: Dp) {
    Canvas(Modifier.size(box)) {
        val u = this.size.minDimension / 24f
        val sw = Stroke(width = 1.8f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (kind) {
            GlyphKind.Trackpad -> {
                drawRoundRect(color = color, topLeft = Offset(3f * u, 5f * u), size = Size(18f * u, 14f * u), cornerRadius = CornerRadius(3.5f * u), style = sw)
                drawLine(color, Offset(3f * u, 14.5f * u), Offset(21f * u, 14.5f * u), strokeWidth = 1.8f * u, cap = StrokeCap.Round)
                drawLine(color, Offset(12f * u, 14.5f * u), Offset(12f * u, 19f * u), strokeWidth = 1.8f * u, cap = StrokeCap.Round)
            }
            GlyphKind.Keyboard -> {
                drawRoundRect(color = color, topLeft = Offset(2f * u, 6f * u), size = Size(20f * u, 12f * u), cornerRadius = CornerRadius(3f * u), style = sw)
                for (row in 0..1) for (col in 0..4) drawCircle(color, 0.8f * u, Offset((6f + col * 3f) * u, (9.4f + row * 2.8f) * u))
                drawLine(color, Offset(8f * u, 15.3f * u), Offset(16f * u, 15.3f * u), strokeWidth = 1.6f * u, cap = StrokeCap.Round)
            }
            GlyphKind.Gamepad -> {
                drawRoundRect(color = color, topLeft = Offset(2f * u, 7.5f * u), size = Size(20f * u, 10f * u), cornerRadius = CornerRadius(5f * u), style = sw)
                drawLine(color, Offset(6f * u, 12.5f * u), Offset(10f * u, 12.5f * u), strokeWidth = 1.6f * u, cap = StrokeCap.Round)
                drawLine(color, Offset(8f * u, 10.5f * u), Offset(8f * u, 14.5f * u), strokeWidth = 1.6f * u, cap = StrokeCap.Round)
                drawCircle(color, 1f * u, Offset(15.5f * u, 11.6f * u))
                drawCircle(color, 1f * u, Offset(18f * u, 13.8f * u))
            }
            GlyphKind.Bluetooth -> {
                val path = Path().apply {
                    moveTo(7f * u, 7.5f * u); lineTo(17f * u, 16.5f * u); lineTo(12f * u, 21f * u)
                    lineTo(12f * u, 3f * u); lineTo(17f * u, 7.5f * u); lineTo(7f * u, 16.5f * u)
                }
                drawPath(path, color, style = sw)
            }
            GlyphKind.Check -> {
                val path = Path().apply { moveTo(5f * u, 12.5f * u); lineTo(10f * u, 17.5f * u); lineTo(19f * u, 7f * u) }
                drawPath(path, color, style = Stroke(width = 2.4f * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}

// ============================================================ keys / buttons
enum class KeyStyle { Letter, Function, Glass, Card }

@Composable
fun Key(
    label: String,
    modifier: Modifier = Modifier,
    style: KeyStyle = KeyStyle.Letter,
    shape: Shape = Continuous(9.dp),
    fontSize: TextUnit = 20.sp,
    weight: FontWeight = FontWeight.Normal,
    active: Boolean = false,
    onDown: () -> Unit,
    onUp: () -> Unit = {},
) {
    var pressed by remember { mutableStateOf(false) }
    val view = LocalView.current
    val fill = when (style) {
        KeyStyle.Letter -> if (active) Color.White else if (pressed) Ios.keyDown else Ios.keyLetter
        KeyStyle.Function -> if (active) Color.White else if (pressed) Ios.keyLetter else Ios.keyFn
        KeyStyle.Glass -> Color.White.copy(alpha = if (pressed || active) 0.30f else 0.13f)
        KeyStyle.Card -> if (pressed || active) Ios.elevated else Ios.grouped
    }
    val ink = if (active && (style == KeyStyle.Letter || style == KeyStyle.Function)) Color.Black else Ios.label
    val raised = style == KeyStyle.Letter || style == KeyStyle.Function
    Box(
        modifier
            .then(
                if (raised) Modifier.drawBehind {
                    val o = shape.createOutline(this.size, layoutDirection, this)
                    if (o is Outline.Generic) {
                        translate(top = 1.dp.toPx()) { drawPath(o.path, Color.Black.copy(alpha = 0.5f)) }
                    }
                } else Modifier
            )
            .background(fill, shape)
            .then(if (style == KeyStyle.Glass) Modifier.border(0.6.dp, Ios.glassEdge, shape) else Modifier)
            .pointerInput(Unit) {
                detectTapGestures(onPress = {
                    pressed = true
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    onDown()
                    tryAwaitRelease()
                    pressed = false
                    onUp()
                })
            },
        contentAlignment = Alignment.Center,
    ) { Label(label, size = fontSize, weight = weight, color = ink, spacing = 0.sp) }
}

@Composable
fun TintedButton(text: String, onClick: () -> Unit) {
    Box(
        Modifier.background(Ios.blue.copy(alpha = 0.18f), RoundedCornerShape(50))
            .pointerInput(Unit) { detectTapGestures { onClick() } }
            .padding(horizontal = 14.dp, vertical = 7.dp)
    ) { Label(text, size = 15.sp, weight = FontWeight.SemiBold, color = Ios.blue, spacing = 0.sp) }
}

// ============================================================ root
@Composable
fun PadLinkApp(hid: HidController, landscape: Boolean, onLandscape: (Boolean) -> Unit, onDiscoverable: () -> Unit) {
    var tab by remember { mutableIntStateOf(0) }
    var sheet by remember { mutableStateOf(false) }
    BackHandler(enabled = landscape || sheet) { if (sheet) { sheet = false } else { onLandscape(false) } }
    LaunchedEffect(sheet) { if (sheet) hid.refreshBonded() }
    Box(Modifier.fillMaxSize().background(Ios.bg)) {
        if (landscape) {
            LandscapePad(hid) { onLandscape(false) }
        } else {
            Column(Modifier.fillMaxSize().statusBarsPadding()) {
                ConnectionBar(hid) { sheet = true }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    when (tab) { 0 -> Trackpad(hid); 1 -> KeyboardPage(hid); else -> GamepadPage(hid) { onLandscape(true) } }
                }
                TabBar(tab) { tab = it }
            }
        }
        DeviceSheet(sheet && !landscape, hid, onDiscoverable) { sheet = false }
    }
}

@Composable
fun ConnectionBar(hid: HidController, onClick: () -> Unit) {
    val sub = if (hid.connected) (if (hid.sendMs > 0) "Bluetooth · ${hid.sendMs} ms" else "Bluetooth") else hid.status
    Row(
        Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth()
            .background(Ios.grouped, Continuous(22.dp))
            .pointerInput(Unit) { detectTapGestures { onClick() } }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp).background(if (hid.connected) Ios.blue else Color(0xFF3A3A3C), CircleShape), contentAlignment = Alignment.Center) {
            Glyph(GlyphKind.Bluetooth, Color.White, 22.dp)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Label(if (hid.connected) (hid.hostName ?: "Connected") else "Not Connected", weight = FontWeight.SemiBold)
            Label(sub, size = 13.sp, color = Ios.secondary, spacing = 0.sp)
        }
        Label(if (hid.connected) "Change" else "Connect", color = Ios.blue)
    }
}

@Composable
fun TabBar(tab: Int, onTab: (Int) -> Unit) {
    val names = listOf("Trackpad", "Keyboard", "Gamepad")
    val kinds = listOf(GlyphKind.Trackpad, GlyphKind.Keyboard, GlyphKind.Gamepad)
    val pill = RoundedCornerShape(50)
    Row(
        Modifier.navigationBarsPadding().padding(horizontal = 20.dp, vertical = 8.dp)
            .fillMaxWidth().height(62.dp)
            .background(Ios.grouped, pill).border(0.6.dp, Ios.glassEdge, pill)
            .padding(4.dp)
    ) {
        names.forEachIndexed { i, n ->
            val sel = tab == i
            val c = if (sel) Ios.blue else Ios.gray
            Column(
                Modifier.weight(1f).fillMaxHeight()
                    .background(if (sel) Color.White.copy(alpha = 0.12f) else Color.Transparent, pill)
                    .pointerInput(Unit) { detectTapGestures { onTab(i) } },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Glyph(kinds[i], c, 24.dp)
                Spacer(Modifier.height(2.dp))
                Label(n, size = 10.sp, weight = FontWeight.Medium, color = c, spacing = 0.sp)
            }
        }
    }
}

// ============================================================ device sheet
@Composable
fun ListRow(title: String, detail: String = "", titleColor: Color = Ios.label, checked: Boolean = false, separator: Boolean = true, onClick: () -> Unit) {
    Column {
        Row(
            Modifier.fillMaxWidth().height(52.dp)
                .pointerInput(Unit) { detectTapGestures { onClick() } }
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Label(title, Modifier.weight(1f), color = titleColor)
            if (detail.isNotEmpty()) Label(detail, color = Ios.secondary)
            if (checked) { Spacer(Modifier.width(10.dp)); Glyph(GlyphKind.Check, Ios.blue, 20.dp) }
        }
        if (separator) Box(Modifier.padding(start = 16.dp).fillMaxWidth().height(0.5.dp).background(Ios.separator))
    }
}

@Composable
fun BoxScope.DeviceSheet(visible: Boolean, hid: HidController, onDiscoverable: () -> Unit, onDismiss: () -> Unit) {
    AnimatedVisibility(visible, enter = fadeIn(tween(180)), exit = fadeOut(tween(160))) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.5f)).pointerInput(Unit) { detectTapGestures { onDismiss() } })
    }
    AnimatedVisibility(
        visible,
        modifier = Modifier.align(Alignment.BottomCenter),
        enter = slideInVertically(tween(260)) { it },
        exit = slideOutVertically(tween(220)) { it },
    ) {
        Column(
            Modifier.fillMaxWidth()
                .background(Ios.grouped, RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp))
                .pointerInput(Unit) { detectTapGestures { } }
                .navigationBarsPadding().padding(16.dp)
        ) {
            Box(Modifier.align(Alignment.CenterHorizontally).size(width = 36.dp, height = 5.dp).background(Color(0xFF5A5A5E), RoundedCornerShape(50)))
            Spacer(Modifier.height(14.dp))
            Label("Devices", size = 30.sp, weight = FontWeight.Bold, spacing = 0.3.sp, family = SfDisplay)
            Spacer(Modifier.height(16.dp))
            Column(Modifier.fillMaxWidth().background(Ios.elevated, Continuous(18.dp))) {
                ListRow("Make Discoverable", titleColor = Ios.blue, separator = false) { onDiscoverable() }
            }
            Spacer(Modifier.height(22.dp))
            Label("PAIRED DEVICES", Modifier.padding(start = 16.dp), size = 13.sp, color = Ios.secondary, spacing = 0.2.sp)
            Spacer(Modifier.height(8.dp))
            Column(Modifier.fillMaxWidth().background(Ios.elevated, Continuous(18.dp))) {
                if (hid.bonded.isEmpty()) {
                    ListRow("No Paired Devices", titleColor = Ios.secondary, separator = false) {}
                } else {
                    hid.bonded.forEachIndexed { i, d ->
                        val on = hid.hostAddress == d.address
                        ListRow(hid.nameOf(d), detail = if (on) "Connected" else "", checked = on, separator = i < hid.bonded.size - 1) {
                            hid.connect(d); onDismiss()
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Label(
                "To pair, open Bluetooth settings on your computer and choose this phone. Then pick it here.",
                Modifier.padding(horizontal = 16.dp), size = 13.sp, color = Ios.secondary, spacing = 0.sp, maxLines = 3,
            )
        }
    }
}

// ============================================================ trackpad
@Composable
fun TouchSurface(hid: HidController, modifier: Modifier, label: String) {
    val sens = 1.7f
    val shape = remember { Continuous(34.dp) }
    Box(
        modifier
            .background(Ios.grouped, shape)
            .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.06f), Color.Transparent)), shape)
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
        Label(label, Modifier.padding(16.dp), size = 13.sp, color = Ios.tertiary, spacing = 0.sp, align = TextAlign.Center)
    }
}

@Composable
fun Trackpad(hid: HidController) {
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TouchSurface(hid, Modifier.weight(1f).fillMaxWidth(), "Tap to click · Two fingers to scroll")
        Row(Modifier.fillMaxWidth().height(58.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Key("Left Click", Modifier.weight(1f).fillMaxHeight(), KeyStyle.Card, Continuous(20.dp), 17.sp, FontWeight.Medium,
                onDown = { hid.mouseButton(1, true) }, onUp = { hid.mouseButton(1, false) })
            Key("Right Click", Modifier.weight(1f).fillMaxHeight(), KeyStyle.Card, Continuous(20.dp), 17.sp, FontWeight.Medium,
                onDown = { hid.mouseButton(2, true) }, onUp = { hid.mouseButton(2, false) })
        }
    }
}

// ============================================================ keyboard
private class KeyDef(val label: String, val usage: Int, val w: Float = 1f, val mod: Int = 0, val fn: Boolean = false, val letter: Boolean = false)

private fun letters(s: String) = s.map { KeyDef(it.toString(), 0x04 + (it - 'a'), letter = true) }
private val keyRows: List<List<KeyDef>> = listOf(
    listOf(KeyDef("esc", 0x29, 1.35f, fn = true)) + (1..9).map { KeyDef("$it", 0x1D + it) } + KeyDef("0", 0x27) + KeyDef("⌫", 0x2A, 1.35f, fn = true),
    listOf(KeyDef("tab", 0x2B, 1.35f, fn = true)) + letters("qwertyuiop"),
    letters("asdfghjkl") + KeyDef("return", 0x28, 1.8f, fn = true),
    listOf(KeyDef("⇧", 0, 1.6f, mod = 2, fn = true)) + letters("zxcvbnm") + KeyDef(",", 0x36) + KeyDef(".", 0x37),
    listOf(
        KeyDef("ctrl", 0, 1.3f, mod = 1, fn = true), KeyDef("win", 0, 1.3f, mod = 8, fn = true), KeyDef("alt", 0, 1.3f, mod = 4, fn = true),
        KeyDef("space", 0x2C, 3.4f), KeyDef("←", 0x50, fn = true), KeyDef("↓", 0x51, fn = true), KeyDef("↑", 0x52, fn = true), KeyDef("→", 0x4F, fn = true),
    ),
)

@Composable
fun QuickBar(hid: HidController) {
    val items = listOf("Copy" to 0x06, "Paste" to 0x19, "Undo" to 0x1D, "Select All" to 0x04)
    Row(
        Modifier.fillMaxWidth().height(46.dp).background(Ios.kbBg, RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEachIndexed { i, (t, u) ->
            if (i > 0) Box(Modifier.width(0.5.dp).height(22.dp).background(Ios.separator))
            Box(
                Modifier.weight(1f).fillMaxHeight().pointerInput(Unit) { detectTapGestures { hid.combo(0x01, u) } },
                contentAlignment = Alignment.Center,
            ) { Label(t, size = 16.sp, spacing = 0.sp) }
        }
    }
}

@Composable
fun KeyboardPage(hid: HidController) {
    val shift = (hid.mods and 2) != 0
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Glyph(GlyphKind.Keyboard, Ios.blue, 56.dp)
            Spacer(Modifier.height(14.dp))
            Label("Keyboard", size = 28.sp, weight = FontWeight.Bold, spacing = 0.3.sp, family = SfDisplay)
            Spacer(Modifier.height(4.dp))
            Label(
                if (hid.connected) "Typing on ${hid.hostName ?: "your device"}" else "Connect to a device to start typing",
                size = 15.sp, color = Ios.secondary, spacing = 0.sp,
            )
        }
        QuickBar(hid)
        Column(
            Modifier.fillMaxWidth().background(Ios.kbBg).padding(horizontal = 4.dp).padding(top = 4.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            keyRows.forEach { row ->
                Row(Modifier.fillMaxWidth().height(46.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    row.forEach { k ->
                        val text = if (k.letter && shift) k.label.uppercase() else k.label
                        val fs = if (k.fn) 15.sp else 22.sp
                        if (k.mod != 0)
                            Key(text, Modifier.weight(k.w).fillMaxHeight(), KeyStyle.Function, fontSize = 18.sp,
                                active = (hid.mods and k.mod) != 0, onDown = { hid.toggleMod(k.mod) })
                        else
                            Key(text, Modifier.weight(k.w).fillMaxHeight(), if (k.fn) KeyStyle.Function else KeyStyle.Letter, fontSize = fs,
                                onDown = { hid.keyDown(k.usage) }, onUp = { hid.keyUp() })
                    }
                }
            }
        }
    }
}

// ============================================================ gamepad pieces (Apple virtual-controller look)
@Composable
fun Stick(diameter: Dp, onMove: (Int, Int) -> Unit) {
    var off by remember { mutableStateOf(Offset.Zero) }
    val maxR = with(LocalDensity.current) { diameter.toPx() / 2f * 0.6f }
    Box(
        Modifier.size(diameter)
            .background(Color.White.copy(alpha = 0.10f), CircleShape)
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
                .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.95f), Color(0xFFC7C7CC))), CircleShape)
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

/** labels = top, left, right, bottom  (pad bits 3, 2, 1, 0) */
@Composable
fun FaceButtons(hid: HidController, k: Dp, labels: List<String>) {
    val b = Modifier.size(k)
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Key(labels[0], b, KeyStyle.Glass, CircleShape, 18.sp, FontWeight.Medium, onDown = { hid.padButton(3, true) }, onUp = { hid.padButton(3, false) })
        Row(horizontalArrangement = Arrangement.spacedBy(k + 6.dp)) {
            Key(labels[1], b, KeyStyle.Glass, CircleShape, 18.sp, FontWeight.Medium, onDown = { hid.padButton(2, true) }, onUp = { hid.padButton(2, false) })
            Key(labels[2], b, KeyStyle.Glass, CircleShape, 18.sp, FontWeight.Medium, onDown = { hid.padButton(1, true) }, onUp = { hid.padButton(1, false) })
        }
        Key(labels[3], b, KeyStyle.Glass, CircleShape, 18.sp, FontWeight.Medium, onDown = { hid.padButton(0, true) }, onUp = { hid.padButton(0, false) })
    }
}

@Composable
fun Shoulders(hid: HidController, left: Boolean, trigLabel: String, bumpLabel: String, w: Dp, h: Dp) {
    val m = Modifier.size(width = w, height = h)
    val bit = if (left) 4 else 5
    val pill = RoundedCornerShape(50)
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

private val XboxFace = listOf("Y", "X", "B", "A")
private val PsFace = listOf("△", "□", "○", "✕")

@Composable
fun GamepadPage(hid: HidController, onLandscape: () -> Unit) {
    val pill = RoundedCornerShape(50)
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.End) {
            TintedButton("Landscape", onLandscape)
        }
        Row(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceEvenly) {
                Shoulders(hid, true, "LT", "LB", 64.dp, 42.dp)
                Stick(128.dp) { x, y -> hid.padStick(true, x, y) }
                DPad(hid, 50.dp)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Key("View", Modifier.size(width = 58.dp, height = 34.dp), KeyStyle.Glass, pill, 13.sp, FontWeight.Medium, onDown = { hid.padButton(6, true) }, onUp = { hid.padButton(6, false) })
                Spacer(Modifier.height(10.dp))
                Key("Menu", Modifier.size(width = 58.dp, height = 34.dp), KeyStyle.Glass, pill, 13.sp, FontWeight.Medium, onDown = { hid.padButton(7, true) }, onUp = { hid.padButton(7, false) })
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceEvenly) {
                Shoulders(hid, false, "RT", "RB", 64.dp, 42.dp)
                FaceButtons(hid, 50.dp, XboxFace)
                Stick(128.dp) { x, y -> hid.padStick(false, x, y) }
            }
        }
    }
}

@Composable
fun LandscapePad(hid: HidController, onExit: () -> Unit) {
    val pill = RoundedCornerShape(50)
    Row(
        Modifier.fillMaxSize().background(Ios.bg).displayCutoutPadding().padding(horizontal = 20.dp, vertical = 10.dp),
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
                Key("Create", Modifier.size(width = 64.dp, height = 32.dp), KeyStyle.Glass, pill, 13.sp, FontWeight.Medium, onDown = { hid.padButton(6, true) }, onUp = { hid.padButton(6, false) })
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).background(if (hid.connected) Ios.green else Ios.gray, CircleShape))
                    Spacer(Modifier.width(6.dp))
                    Label(if (hid.connected) (hid.hostName ?: "Connected") else "Not Connected", size = 12.sp, color = Ios.secondary, spacing = 0.sp)
                }
                Key("Options", Modifier.size(width = 64.dp, height = 32.dp), KeyStyle.Glass, pill, 13.sp, FontWeight.Medium, onDown = { hid.padButton(7, true) }, onUp = { hid.padButton(7, false) })
            }
            TouchSurface(hid, Modifier.fillMaxWidth().weight(1f).padding(vertical = 10.dp), "Touchpad")
            TintedButton("Done", onExit)
        }
        Column(Modifier.fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
            Shoulders(hid, false, "R2", "R1", 72.dp, 38.dp)
            FaceButtons(hid, 42.dp, PsFace)
            Stick(104.dp) { x, y -> hid.padStick(false, x, y) }
        }
    }
}
