package com.padlink.app

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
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
fun TouchSurface(hid: HidController, modifier: Modifier, label: String) {
    val shape = remember { Continuous(34.dp) }
    Box(
        modifier
            .background(Ios.grouped, shape)
            .background(Brush.verticalGradient(listOf(Ios.sheen, Color.Transparent)), shape)
            .pointerInput(Unit) {
                var remX = 0f; var remY = 0f; var scrollAcc = 0f; var pinchAcc = 0f
                var lastTapEnd = 0L
                val swipeMin = 56.dp.toPx()
                awaitEachGesture {
                    awaitFirstDown()
                    val t0 = System.currentTimeMillis()
                    // second touch right after a tap = press-and-hold (drag) or double-click
                    val dragging = Prefs.dragHold && t0 - lastTapEnd < 260
                    if (dragging) hid.mouseButton(1, true)
                    var maxFingers = 1; var moved = 0f
                    var cx = 0f; var cy = 0f
                    var lastDist = 0f; var ctrlHeld = false
                    do {
                        val ev = awaitPointerEvent()
                        var n = 0; var sumDx = 0f; var sumDy = 0f
                        var p1: PointerInputChange? = null; var p2: PointerInputChange? = null
                        for (c in ev.changes) if (c.pressed) {
                            n++
                            val d = c.positionChange()
                            sumDx += d.x; sumDy += d.y
                            if (p1 == null) p1 = c else if (p2 == null) p2 = c
                        }
                        maxFingers = max(maxFingers, n)
                        if (n >= 3) {
                            cx += sumDx / n; cy += sumDy / n
                            moved += abs(sumDx / n) + abs(sumDy / n)
                        } else if (n == 2 && p1 != null && p2 != null) {
                            val dist = (p1.position - p2.position).getDistance()
                            val dd = if (lastDist > 0f) dist - lastDist else 0f
                            lastDist = dist
                            val avgDy = sumDy / 2f
                            moved += abs(sumDx / 2f) + abs(avgDy) + abs(dd)
                            if (abs(dd) > abs(avgDy) * 1.6f && abs(dd) > 1.2f) {
                                // pinch -> Ctrl + wheel (zoom)
                                pinchAcc += dd / 22f
                                val k = pinchAcc.toInt()
                                if (k != 0) {
                                    if (!ctrlHeld) { hid.holdCtrl(true); ctrlHeld = true }
                                    hid.mouseMove(0, 0, k); pinchAcc -= k
                                }
                            } else {
                                val dir = if (Prefs.naturalScroll) 1f else -1f
                                scrollAcc += dir * avgDy / (14f / Prefs.scrollSpeed)
                                val k = scrollAcc.toInt()
                                if (k != 0) { hid.mouseMove(0, 0, k); scrollAcc -= k }
                            }
                        } else if (n == 1 && p1 != null) {
                            val d = p1.positionChange()
                            val mag = abs(d.x) + abs(d.y)
                            moved += mag
                            val gain = Prefs.pointerSpeed * (if (Prefs.accel) 1f + min(mag / 25f, 1.2f) else 1f)
                            remX += d.x * gain; remY += d.y * gain
                            val ix = remX.toInt(); val iy = remY.toInt()
                            if (ix != 0 || iy != 0) { hid.mouseMove(ix, iy); remX -= ix; remY -= iy }
                        }
                        for (c in ev.changes) c.consume()
                    } while (ev.changes.any { it.pressed })
                    if (ctrlHeld) hid.holdCtrl(false)
                    if (dragging) {
                        hid.mouseButton(1, false)
                        lastTapEnd = 0L
                    } else {
                        val quick = System.currentTimeMillis() - t0 < 260
                        if (maxFingers >= 3) {
                            if (abs(cx) > swipeMin || abs(cy) > swipeMin) {
                                if (abs(cx) > abs(cy)) {
                                    if (cx > 0) hid.combo(0x09, 0x4F) else hid.combo(0x09, 0x50)   // Ctrl+Win+Right / Left
                                } else {
                                    if (cy < 0) hid.combo(0x08, 0x2B) else hid.combo(0x08, 0x07)   // Win+Tab / Win+D
                                }
                            } else if (moved < 24f && quick) hid.click(4)                          // middle click
                        } else if (maxFingers == 2) {
                            if (moved < 24f && quick) hid.click(2)                                 // right click
                        } else if (moved < 14f && quick && Prefs.tapToClick) {
                            hid.click(1)
                            lastTapEnd = System.currentTimeMillis()
                        }
                    }
                }
            },
        contentAlignment = Alignment.BottomCenter,
    ) {
        Label(label, Modifier.padding(16.dp), size = 13.sp, color = Ios.tertiary, spacing = 0.sp, align = TextAlign.Center, maxLines = 2)
    }
}

@Composable
fun Trackpad(hid: HidController) {
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TouchSurface(hid, Modifier.weight(1f).fillMaxWidth(), "Tap to click · Two fingers scroll or pinch · Three fingers swipe")
        Row(Modifier.fillMaxWidth().height(58.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Key("Left Click", Modifier.weight(1f).fillMaxHeight(), KeyStyle.Card, Continuous(20.dp), 17.sp, FontWeight.Medium,
                onDown = { hid.mouseButton(1, true) }, onUp = { hid.mouseButton(1, false) })
            Key("Right Click", Modifier.weight(1f).fillMaxHeight(), KeyStyle.Card, Continuous(20.dp), 17.sp, FontWeight.Medium,
                onDown = { hid.mouseButton(2, true) }, onUp = { hid.mouseButton(2, false) })
        }
    }
}
