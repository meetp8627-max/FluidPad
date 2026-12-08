package com.padlink.app

import android.view.HapticFeedbackConstants
import android.view.SoundEffectConstants
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import kotlin.math.min

// ============================================================ design tokens (iOS dark + light)
object Ios {
    private val dk: Boolean get() = Prefs.isDark
    val isDark: Boolean get() = dk
    val bg: Color get() = if (dk) Color.Black else Color(0xFFF2F2F7)
    val grouped: Color get() = if (dk) Color(0xFF1C1C1E) else Color.White
    val sheet: Color get() = if (dk) Color(0xFF1C1C1E) else Color(0xFFF2F2F7)
    val row: Color get() = if (dk) Color(0xFF2C2C2E) else Color.White
    val separator: Color get() = if (dk) Color(0xFF38383A) else Color(0xFFC6C6C8)
    val label: Color get() = if (dk) Color.White else Color.Black
    val onLabel: Color get() = if (dk) Color.Black else Color.White
    val secondary: Color get() = if (dk) Color(0x99EBEBF5) else Color(0x993C3C43)
    val tertiary: Color get() = if (dk) Color(0x4DEBEBF5) else Color(0x4D3C3C43)
    val gray: Color get() = Color(0xFF8E8E93)
    val blue: Color get() = if (dk) Color(0xFF0A84FF) else Color(0xFF007AFF)
    val green: Color get() = if (dk) Color(0xFF30D158) else Color(0xFF34C759)
    val keyLetter: Color get() = if (dk) Color(0xFF5F5F63) else Color.White
    val keyFn: Color get() = if (dk) Color(0xFF3E3E42) else Color(0xFFAEB3BE)
    val keyDown: Color get() = if (dk) Color(0xFF8B8B90) else Color(0xFFCED0D6)
    val kbBg: Color get() = if (dk) Color(0xFF1B1B1D) else Color(0xFFD1D3D9)
    val fill: Color get() = if (dk) Color(0x1FFFFFFF) else Color(0x14000000)
    val segSel: Color get() = if (dk) Color(0xFF636366) else Color.White
    val switchOff: Color get() = if (dk) Color(0xFF39393D) else Color(0xFFE9E9EA)
    val cardPressed: Color get() = if (dk) Color(0xFF2C2C2E) else Color(0xFFE5E5EA)
    val sheen: Color get() = if (dk) Color(0x0FFFFFFF) else Color(0x08000000)
    val ring: Color get() = if (dk) Color(0x1AFFFFFF) else Color(0x14000000)
    val knobTop: Color get() = if (dk) Color(0xF2FFFFFF) else Color.White
    val knobBottom: Color get() = if (dk) Color(0xFFC7C7CC) else Color(0xFFE5E5EA)
    val tabSelected: Color get() = if (dk) Color(0x1FFFFFFF) else Color(0x12000000)
    fun glass(pressed: Boolean): Color =
        if (dk) Color.White.copy(alpha = if (pressed) 0.30f else 0.13f) else Color.Black.copy(alpha = if (pressed) 0.16f else 0.07f)
    val glassEdge: Brush
        get() = if (dk) Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.38f), Color.White.copy(alpha = 0.06f)))
        else Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.14f), Color.Black.copy(alpha = 0.04f)))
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
enum class GlyphKind { Trackpad, Keyboard, Gamepad, Remote, Deck, Settings, Bluetooth, Check }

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
            GlyphKind.Remote -> {
                drawRoundRect(color = color, topLeft = Offset(7.5f * u, 2.5f * u), size = Size(9f * u, 19f * u), cornerRadius = CornerRadius(3f * u), style = sw)
                drawCircle(color, 1.3f * u, Offset(12f * u, 7.5f * u))
                drawCircle(color, 0.9f * u, Offset(10f * u, 13f * u))
                drawCircle(color, 0.9f * u, Offset(14f * u, 13f * u))
                drawCircle(color, 0.9f * u, Offset(12f * u, 16.5f * u))
            }
            GlyphKind.Deck -> {
                for (r in 0..1) for (c in 0..1) {
                    drawRoundRect(color = color, topLeft = Offset((3.5f + c * 9.5f) * u, (3.5f + r * 9.5f) * u), size = Size(8f * u, 8f * u), cornerRadius = CornerRadius(2.2f * u), style = sw)
                }
            }
            GlyphKind.Settings -> {
                drawLine(color, Offset(4f * u, 7f * u), Offset(20f * u, 7f * u), strokeWidth = 1.8f * u, cap = StrokeCap.Round)
                drawLine(color, Offset(4f * u, 12f * u), Offset(20f * u, 12f * u), strokeWidth = 1.8f * u, cap = StrokeCap.Round)
                drawLine(color, Offset(4f * u, 17f * u), Offset(20f * u, 17f * u), strokeWidth = 1.8f * u, cap = StrokeCap.Round)
                drawCircle(color, 2.3f * u, Offset(9f * u, 7f * u))
                drawCircle(color, 2.3f * u, Offset(15f * u, 12f * u))
                drawCircle(color, 2.3f * u, Offset(8f * u, 17f * u))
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
enum class KeyStyle { Letter, Function, Glass, Card, Primary }

@Composable
fun Key(
    label: String,
    modifier: Modifier = Modifier,
    style: KeyStyle = KeyStyle.Letter,
    shape: Shape = Continuous(9.dp),
    fontSize: TextUnit = 20.sp,
    weight: FontWeight = FontWeight.Normal,
    active: Boolean = false,
    sub: String? = null,
    onDown: () -> Unit,
    onUp: () -> Unit = {},
) {
    var pressed by remember { mutableStateOf(false) }
    val view = LocalView.current
    val down by rememberUpdatedState(onDown)
    val up by rememberUpdatedState(onUp)
    val fill = when (style) {
        KeyStyle.Letter -> if (active) Ios.label else if (pressed) Ios.keyDown else Ios.keyLetter
        KeyStyle.Function -> if (active) Ios.label else if (pressed) Ios.keyLetter else Ios.keyFn
        KeyStyle.Glass -> if (active) Ios.blue.copy(alpha = 0.55f) else Ios.glass(pressed)
        KeyStyle.Card -> if (pressed || active) Ios.cardPressed else Ios.grouped
        KeyStyle.Primary -> if (pressed) Ios.blue.copy(alpha = 0.7f) else Ios.blue
    }
    val ink = if (style == KeyStyle.Primary) Color.White else if (active && (style == KeyStyle.Letter || style == KeyStyle.Function)) Ios.onLabel else Ios.label
    val raised = style == KeyStyle.Letter || style == KeyStyle.Function
    Box(
        modifier
            .then(
                if (raised) Modifier.drawBehind {
                    val o = shape.createOutline(this.size, layoutDirection, this)
                    if (o is Outline.Generic) {
                        translate(top = 1.dp.toPx()) { drawPath(o.path, Color.Black.copy(alpha = 0.45f)) }
                    }
                } else Modifier
            )
            .background(fill, shape)
            .then(if (style == KeyStyle.Glass) Modifier.border(0.6.dp, Ios.glassEdge, shape) else Modifier)
            .pointerInput(Unit) {
                detectTapGestures(onPress = {
                    pressed = true
                    if (Prefs.haptics) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    if (Prefs.clickSound && (style == KeyStyle.Letter || style == KeyStyle.Function)) view.playSoundEffect(SoundEffectConstants.CLICK)
                    down()
                    tryAwaitRelease()
                    pressed = false
                    up()
                })
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Label(label, size = fontSize, weight = weight, color = ink, spacing = 0.sp, align = TextAlign.Center)
            if (sub != null) Label(sub, size = 11.sp, color = if (style == KeyStyle.Primary) Color(0xCCFFFFFF) else Ios.secondary, spacing = 0.sp, align = TextAlign.Center)
        }
    }
}

@Composable
fun TintedButton(text: String, onClick: () -> Unit, color: Color = Ios.blue) {
    val click by rememberUpdatedState(onClick)
    Box(
        Modifier.background(color.copy(alpha = 0.18f), RoundedCornerShape(50))
            .pointerInput(Unit) { detectTapGestures { click() } }
            .padding(horizontal = 14.dp, vertical = 7.dp)
    ) { Label(text, size = 15.sp, weight = FontWeight.SemiBold, color = color, spacing = 0.sp) }
}

@Composable
fun Chip(text: String, selected: Boolean, modifier: Modifier = Modifier, compact: Boolean = false, onClick: () -> Unit) {
    val click by rememberUpdatedState(onClick)
    Box(
        modifier
            .background(if (selected) Ios.blue else Ios.fill, RoundedCornerShape(50))
            .pointerInput(Unit) { detectTapGestures { click() } }
            .padding(horizontal = if (compact) 6.dp else 14.dp, vertical = if (compact) 8.dp else 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Label(text, size = if (compact) 13.sp else 14.sp, weight = FontWeight.Medium, color = if (selected) Color.White else Ios.label, spacing = 0.sp, align = TextAlign.Center)
    }
}

@Composable
fun IosTextField(value: String, onChange: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier, singleLine: Boolean = true) {
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = singleLine,
        textStyle = TextStyle(color = Ios.label, fontSize = 17.sp, fontFamily = Sf),
        cursorBrush = SolidColor(Ios.blue),
        modifier = modifier,
        decorationBox = { inner ->
            Box {
                if (value.isEmpty()) Label(placeholder, color = Ios.tertiary, maxLines = 2)
                inner()
            }
        },
    )
}

// ============================================================ iOS controls
@Composable
fun IosSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    val x by animateDpAsState(if (checked) 20.dp else 0.dp, label = "switch")
    Box(
        Modifier.size(width = 51.dp, height = 31.dp)
            .background(if (checked) Ios.green else Ios.switchOff, RoundedCornerShape(50))
            .pointerInput(checked) { detectTapGestures { onChange(!checked) } }
            .padding(2.dp)
    ) { Box(Modifier.offset(x = x).size(27.dp).background(Color.White, CircleShape)) }
}

@Composable
fun IosSlider(value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit, onDone: () -> Unit) {
    val span = range.endInclusive - range.start
    val frac = ((value - range.start) / span).coerceIn(0f, 1f)
    val change by rememberUpdatedState(onChange)
    val done by rememberUpdatedState(onDone)
    val thumb = 28.dp
    BoxWithConstraints(
        Modifier.fillMaxWidth().height(32.dp).pointerInput(Unit) {
            val th = thumb.toPx()
            fun at(x: Float) {
                val f = ((x - th / 2f) / (size.width - th)).coerceIn(0f, 1f)
                change(range.start + f * span)
            }
            awaitEachGesture {
                val first = awaitFirstDown()
                at(first.position.x)
                first.consume()
                do {
                    val ev = awaitPointerEvent()
                    ev.changes.firstOrNull()?.let { at(it.position.x); it.consume() }
                } while (ev.changes.any { it.pressed })
                done()
            }
        }
    ) {
        val x = (maxWidth - thumb) * frac
        Box(Modifier.align(Alignment.CenterStart).fillMaxWidth().height(4.dp).background(Ios.fill, RoundedCornerShape(50)))
        Box(Modifier.align(Alignment.CenterStart).width(x + thumb / 2).height(4.dp).background(Ios.blue, RoundedCornerShape(50)))
        Box(
            Modifier.align(Alignment.CenterStart).offset(x = x).size(thumb)
                .background(Color.White, CircleShape).border(0.5.dp, Color(0x33000000), CircleShape)
        )
    }
}

@Composable
fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val pill = RoundedCornerShape(50)
    Row(Modifier.fillMaxWidth().height(36.dp).background(Ios.fill, pill).padding(2.dp)) {
        options.forEachIndexed { i, t ->
            val sel = i == selected
            Box(
                Modifier.weight(1f).fillMaxHeight()
                    .background(if (sel) Ios.segSel else Color.Transparent, pill)
                    .pointerInput(i) { detectTapGestures { onSelect(i) } },
                contentAlignment = Alignment.Center,
            ) { Label(t, size = 13.sp, weight = if (sel) FontWeight.SemiBold else FontWeight.Medium, spacing = 0.sp) }
        }
    }
}

@Composable
fun SettingGroup(title: String? = null, footer: String? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        if (title != null) Label(title.uppercase(), Modifier.padding(start = 16.dp, bottom = 6.dp), size = 13.sp, color = Ios.secondary, spacing = 0.2.sp)
        Column(Modifier.fillMaxWidth().background(Ios.grouped, Continuous(18.dp)), content = content)
        if (footer != null) Label(footer, Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp), size = 13.sp, color = Ios.secondary, spacing = 0.sp, maxLines = 4)
        Spacer(Modifier.height(22.dp))
    }
}

@Composable
fun SettingRow(title: String, subtitle: String? = null, separator: Boolean = true, trailing: @Composable () -> Unit) {
    Column {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Label(title)
                if (subtitle != null) Label(subtitle, size = 13.sp, color = Ios.secondary, spacing = 0.sp, maxLines = 2)
            }
            Spacer(Modifier.width(12.dp))
            trailing()
        }
        if (separator) Box(Modifier.padding(start = 16.dp).fillMaxWidth().height(0.5.dp).background(Ios.separator))
    }
}
