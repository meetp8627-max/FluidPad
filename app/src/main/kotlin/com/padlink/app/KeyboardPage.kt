package com.padlink.app

import android.content.Context
import androidx.compose.ui.graphics.SolidColor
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

// action: 0 key, 1 switch page, 2 media key (usage = bit), 3 type clipboard
private class KeyDef(
    val label: String, val usage: Int = 0, val w: Float = 1f, val mod: Int = 0,
    val fn: Boolean = false, val letter: Boolean = false, val withShift: Boolean = false, val action: Int = 0,
)

private fun letters(s: String) = s.map { KeyDef(it.toString(), 0x04 + (it - 'a'), letter = true) }
private fun page() = KeyDef("", w = 1.3f, fn = true, action = 1)
private fun numberRow() =
    listOf(KeyDef("esc", 0x29, 1.35f, fn = true)) + (1..9).map { KeyDef("$it", 0x1D + it) } + KeyDef("0", 0x27) + KeyDef("⌫", 0x2A, 1.35f, fn = true)

private fun sym(c: String, usage: Int, shift: Boolean = false) = KeyDef(c, usage, withShift = shift)

private val lettersPage: List<List<KeyDef>> = listOf(
    numberRow(),
    listOf(KeyDef("tab", 0x2B, 1.35f, fn = true)) + letters("qwertyuiop"),
    letters("asdfghjkl") + KeyDef("return", 0x28, 1.8f, fn = true),
    listOf(KeyDef("⇧", 0, 1.6f, mod = 2, fn = true)) + letters("zxcvbnm") + KeyDef(",", 0x36) + KeyDef(".", 0x37),
    listOf(
        page(), KeyDef("ctrl", 0, 1.1f, mod = 1, fn = true), KeyDef("win", 0, 1.1f, mod = 8, fn = true), KeyDef("alt", 0, 1.1f, mod = 4, fn = true),
        KeyDef("space", 0x2C, 2.6f), KeyDef("←", 0x50, fn = true), KeyDef("↓", 0x51, fn = true), KeyDef("↑", 0x52, fn = true), KeyDef("→", 0x4F, fn = true),
    ),
)

private val symbolsPage: List<List<KeyDef>> = listOf(
    numberRow(),
    listOf(
        sym("!", 0x1E, true), sym("@", 0x1F, true), sym("#", 0x20, true), sym("$", 0x21, true), sym("%", 0x22, true),
        sym("^", 0x23, true), sym("&", 0x24, true), sym("*", 0x25, true), sym("(", 0x26, true), sym(")", 0x27, true),
    ),
    listOf(
        sym("-", 0x2D), sym("_", 0x2D, true), sym("=", 0x2E), sym("+", 0x2E, true), sym("[", 0x2F),
        sym("]", 0x30), sym("{", 0x2F, true), sym("}", 0x30, true), sym("\\", 0x31), sym("|", 0x31, true),
    ),
    listOf(
        sym(";", 0x33), sym(":", 0x33, true), sym("'", 0x34), sym("\"", 0x34, true), sym(",", 0x36),
        sym(".", 0x37), sym("<", 0x36, true), sym(">", 0x37, true), sym("/", 0x38), sym("?", 0x38, true),
    ),
    listOf(
        page(), sym("`", 0x35), sym("~", 0x35, true), KeyDef("tab", 0x2B, 1.2f, fn = true),
        KeyDef("space", 0x2C, 3f), KeyDef("return", 0x28, 1.8f, fn = true), KeyDef("⌫", 0x2A, 1.2f, fn = true),
    ),
)

private val fnPage: List<List<KeyDef>> = listOf(
    (1..6).map { KeyDef("F$it", 0x39 + it, fn = true) },
    (7..12).map { KeyDef("F$it", 0x39 + it, fn = true) },
    listOf(
        KeyDef("Home", 0x4A, fn = true), KeyDef("End", 0x4D, fn = true), KeyDef("PgUp", 0x4B, fn = true),
        KeyDef("PgDn", 0x4E, fn = true), KeyDef("Del", 0x4C, fn = true), KeyDef("Ins", 0x49, fn = true),
    ),
    listOf(
        KeyDef("Prev", 5, fn = true, action = 2), KeyDef("Play", 3, fn = true, action = 2), KeyDef("Next", 4, fn = true, action = 2),
        KeyDef("Mute", 2, fn = true, action = 2), KeyDef("Vol −", 1, fn = true, action = 2), KeyDef("Vol +", 0, fn = true, action = 2),
    ),
    listOf(
        page(), KeyDef("esc", 0x29, 1.1f, fn = true), KeyDef("PrtSc", 0x46, 1.3f, fn = true),
        KeyDef("Type clipboard", 0, 3f, fn = true, action = 3), KeyDef("tab", 0x2B, 1.1f, fn = true),
    ),
)

private fun typeClipboard(ctx: Context, hid: HidController) {
    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
    val clip = cm.primaryClip
    if (clip != null && clip.itemCount > 0) {
        val t = clip.getItemAt(0).coerceToText(ctx)?.toString()
        if (!t.isNullOrEmpty()) hid.typeText(t)
    }
}

@Composable
fun QuickBar(hid: HidController) {
    val m = cmdMod(Prefs.hostOs)
    val items = listOf("Copy" to 0x06, "Paste" to 0x19, "Undo" to 0x1D, "Select All" to 0x04)
    Row(
        Modifier.fillMaxWidth().height(46.dp).background(Ios.kbBg, RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEachIndexed { i, (t, u) ->
            if (i > 0) Box(Modifier.width(0.5.dp).height(22.dp).background(Ios.separator))
            Box(
                Modifier.weight(1f).fillMaxHeight().pointerInput(m) { detectTapGestures { hid.combo(m, u) } },
                contentAlignment = Alignment.Center,
            ) { Label(t, size = 16.sp, spacing = 0.sp) }
        }
    }
}

/** Type with your phone's own keyboard (autocorrect, voice typing) and send the text in one go. */
@Composable
fun TypeBox(hid: HidController, modifier: Modifier) {
    var text by remember { mutableStateOf("") }
    val skipped = text.count { !hid.canType(it) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.weight(1f).fillMaxWidth().background(Ios.grouped, Continuous(22.dp)).padding(16.dp)) {
            IosTextField(text, { text = it }, "Tap here, then type or use the mic on your phone keyboard to dictate", Modifier.fillMaxSize(), singleLine = false)
        }
        if (skipped > 0) {
            Label("$skipped character(s) can't be typed over Bluetooth and will be skipped.", size = 12.sp, color = Ios.secondary, spacing = 0.sp, maxLines = 2)
        }
        Row(Modifier.fillMaxWidth().height(52.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Key("Clear", Modifier.weight(1f).fillMaxHeight(), KeyStyle.Card, Continuous(16.dp), 16.sp, FontWeight.Medium, onDown = { text = "" })
            Key("Send", Modifier.weight(1f).fillMaxHeight(), KeyStyle.Primary, Continuous(16.dp), 16.sp, FontWeight.SemiBold,
                onDown = { if (text.isNotEmpty()) { hid.typeText(text); text = "" } })
            Key("Send + Enter", Modifier.weight(1.3f).fillMaxHeight(), KeyStyle.Primary, Continuous(16.dp), 16.sp, FontWeight.SemiBold,
                onDown = { if (text.isNotEmpty()) { hid.typeText(text + "\n"); text = "" } })
        }
    }
}

@Composable
fun KeyboardPage(hid: HidController) {
    val ctx = LocalContext.current
    var page by remember { mutableIntStateOf(0) }
    var mode by remember { mutableIntStateOf(0) }
    val shift = (hid.mods and 2) != 0
    val os = Prefs.hostOs
    val rows = when (page) { 1 -> symbolsPage; 2 -> fnPage; else -> lettersPage }
    val nextName = when (page) { 0 -> "123"; 1 -> "fn"; else -> "abc" }
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
            Segmented(listOf("Keys", "Type box"), mode) { mode = it }
        }
        if (mode == 1) {
            TypeBox(hid, Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp))
        } else {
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
                rows.forEach { row ->
                    Row(Modifier.fillMaxWidth().height(46.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        row.forEach { k ->
                            val m = Modifier.weight(k.w).fillMaxHeight()
                            val text = when {
                                k.mod == 2 -> "⇧"
                                k.mod != 0 -> modLabel(k.mod, os)
                                k.letter && shift -> k.label.uppercase()
                                else -> k.label
                            }
                            val style = if (k.fn) KeyStyle.Function else KeyStyle.Letter
                            val fs = if (k.fn) 15.sp else 22.sp
                            when {
                                k.action == 1 -> Key(nextName, m, KeyStyle.Function, fontSize = 15.sp, onDown = { page = (page + 1) % 3 })
                                k.action == 2 -> Key(text, m, KeyStyle.Function, fontSize = 14.sp, onDown = { hid.mediaDown(k.usage) }, onUp = { hid.mediaUp() })
                                k.action == 3 -> Key(text, m, KeyStyle.Function, fontSize = 15.sp, onDown = { typeClipboard(ctx, hid) })
                                k.mod != 0 -> Key(text, m, KeyStyle.Function, fontSize = if (k.mod == 2) 18.sp else 15.sp, active = (hid.mods and k.mod) != 0, onDown = { hid.toggleMod(k.mod) })
                                k.withShift -> Key(text, m, style, fontSize = 22.sp, onDown = { hid.keyDownWith(0x02, k.usage) }, onUp = { hid.keyUp() })
                                else -> Key(text, m, style, fontSize = fs, onDown = { hid.keyDown(k.usage) }, onUp = { hid.keyUp() })
                            }
                        }
                    }
                }
            }
        }
    }
}
