package com.padlink.app

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.core.view.WindowCompat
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
fun PadLinkApp(hid: HidController, landscape: Boolean, onLandscape: (Boolean) -> Unit, onDiscoverable: () -> Unit) {
    val sysDark = isSystemInDarkTheme()
    SideEffect { Prefs.systemDark = sysDark }
    val dark = Ios.isDark
    val keepAwake = Prefs.keepAwake
    val view = LocalView.current
    SideEffect {
        val w = (view.context as? Activity)?.window
        if (w != null) {
            val c = WindowCompat.getInsetsController(w, view)
            c.isAppearanceLightStatusBars = !dark
            c.isAppearanceLightNavigationBars = !dark
        }
        view.keepScreenOn = keepAwake
    }
    var tab by remember { mutableIntStateOf(0) }
    var sheet by remember { mutableStateOf(false) }
    BackHandler(enabled = landscape || sheet) { if (sheet) { sheet = false } else { onLandscape(false) } }
    LaunchedEffect(sheet) { if (sheet) hid.refreshBonded() }
    Box(Modifier.fillMaxSize().background(Ios.bg)) {
        if (landscape) {
            LandscapePad(hid) { onLandscape(false) }
        } else {
            Column(Modifier.fillMaxSize().statusBarsPadding().imePadding()) {
                ConnectionBar(hid) { sheet = true }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    when (tab) {
                        0 -> Trackpad(hid)
                        1 -> KeyboardPage(hid)
                        2 -> GamepadPage(hid) { onLandscape(true) }
                        3 -> RemotePage(hid)
                        4 -> DeckPage(hid)
                        else -> SettingsPage(hid)
                    }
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
        Box(Modifier.size(40.dp).background(if (hid.connected) Ios.blue else Color(0xFF8E8E93), CircleShape), contentAlignment = Alignment.Center) {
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
    val names = listOf("Trackpad", "Keyboard", "Gamepad", "Remote", "Deck", "Settings")
    val kinds = listOf(GlyphKind.Trackpad, GlyphKind.Keyboard, GlyphKind.Gamepad, GlyphKind.Remote, GlyphKind.Deck, GlyphKind.Settings)
    val pill = RoundedCornerShape(50)
    Row(
        Modifier.navigationBarsPadding().padding(horizontal = 14.dp, vertical = 8.dp)
            .fillMaxWidth().height(62.dp)
            .background(Ios.grouped, pill).border(0.6.dp, Ios.glassEdge, pill)
            .padding(4.dp)
    ) {
        names.forEachIndexed { i, n ->
            val sel = tab == i
            val c = if (sel) Ios.blue else Ios.gray
            Column(
                Modifier.weight(1f).fillMaxHeight()
                    .background(if (sel) Ios.tabSelected else Color.Transparent, pill)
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
                .background(Ios.sheet, RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp))
                .pointerInput(Unit) { detectTapGestures { } }
                .navigationBarsPadding().padding(16.dp)
        ) {
            Box(Modifier.align(Alignment.CenterHorizontally).size(width = 36.dp, height = 5.dp).background(Ios.gray.copy(alpha = 0.6f), RoundedCornerShape(50)))
            Spacer(Modifier.height(14.dp))
            Label("Devices", size = 30.sp, weight = FontWeight.Bold, spacing = 0.3.sp, family = SfDisplay)
            Spacer(Modifier.height(16.dp))
            Column(Modifier.fillMaxWidth().background(Ios.row, Continuous(18.dp))) {
                ListRow("Make Discoverable", titleColor = Ios.blue, separator = false) { onDiscoverable() }
            }
            Spacer(Modifier.height(22.dp))
            Label("PAIRED DEVICES", Modifier.padding(start = 16.dp), size = 13.sp, color = Ios.secondary, spacing = 0.2.sp)
            Spacer(Modifier.height(8.dp))
            Column(Modifier.fillMaxWidth().background(Ios.row, Continuous(18.dp))) {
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
