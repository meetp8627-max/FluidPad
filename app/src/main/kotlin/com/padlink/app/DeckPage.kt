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
private fun Caps(text: String) {
    Label(text.uppercase(), Modifier.padding(start = 4.dp, bottom = 8.dp), size = 13.sp, color = Ios.secondary, spacing = 0.2.sp)
}

@Composable
fun DeckPage(hid: HidController) {
    var edit by remember { mutableStateOf(false) }
    var open by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf(Macro(0L, "", 0, 0, 0, "")) }
    val os = Prefs.hostOs
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Row(Modifier.fillMaxWidth().padding(start = 4.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Label("Deck", Modifier.weight(1f), size = 34.sp, weight = FontWeight.Bold, spacing = 0.4.sp, family = SfDisplay)
                TintedButton(if (edit) "Done" else "Edit", { edit = !edit })
            }
            val items: List<Macro> = Prefs.macros.toList()
            val tiles: List<Macro?> = items + (if (edit) listOf<Macro?>(null) else emptyList<Macro?>())
            tiles.chunked(3).forEach { rowItems ->
                Row(Modifier.fillMaxWidth().height(92.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    rowItems.forEach { m ->
                        val mod = Modifier.weight(1f).fillMaxHeight()
                        if (m == null) {
                            Key("+ New", mod, KeyStyle.Glass, Continuous(22.dp), 17.sp, FontWeight.Medium,
                                onDown = { draft = Macro(Prefs.nextId(), "", 0, 0, 0, ""); open = true })
                        } else {
                            Key(m.name, mod, KeyStyle.Card, Continuous(22.dp), 16.sp, FontWeight.SemiBold,
                                sub = if (edit) "Tap to edit" else if (m.kind == 1) "Types text" else comboText(m.mods, m.key, os),
                                onDown = { if (edit) { draft = m; open = true } else runMacro(hid, m) })
                        }
                    }
                    repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                }
                Spacer(Modifier.height(12.dp))
            }
            Spacer(Modifier.height(4.dp))
            Label(
                if (items.isEmpty()) "No buttons yet. Tap Edit, then + New."
                else "Tap a button to run it on your ${OS_NAMES[os]} device. Edit to add, change or reorder buttons.",
                Modifier.padding(horizontal = 4.dp), size = 13.sp, color = Ios.secondary, spacing = 0.sp, maxLines = 3,
            )
            Spacer(Modifier.height(24.dp))
        }
        IosSheet(open, { open = false }) {
            MacroEditor(draft, Prefs.macros.any { it.id == draft.id }, os) { open = false }
        }
    }
}

@Composable
private fun MacroEditor(draft: Macro, existing: Boolean, os: Int, close: () -> Unit) {
    var name by remember(draft) { mutableStateOf(draft.name) }
    var kind by remember(draft) { mutableIntStateOf(draft.kind) }
    var mods by remember(draft) { mutableIntStateOf(draft.mods) }
    var key by remember(draft) { mutableIntStateOf(draft.key) }
    var text by remember(draft) { mutableStateOf(draft.text) }
    Column(Modifier.heightIn(max = 560.dp).verticalScroll(rememberScrollState())) {
        Label(if (existing) "Edit button" else "New button", size = 28.sp, weight = FontWeight.Bold, spacing = 0.3.sp, family = SfDisplay)
        Spacer(Modifier.height(14.dp))
        Box(Modifier.fillMaxWidth().background(Ios.row, Continuous(14.dp)).padding(horizontal = 14.dp, vertical = 14.dp)) {
            IosTextField(name, { name = it }, "Button name")
        }
        Spacer(Modifier.height(12.dp))
        Segmented(listOf("Shortcut", "Text"), kind) { kind = it }
        Spacer(Modifier.height(16.dp))
        if (kind == 0) {
            Caps("Modifiers")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (bit in intArrayOf(1, 2, 4, 8)) {
                    Chip(modName(bit, os), (mods and bit) != 0, Modifier.weight(1f)) { mods = mods xor bit }
                }
            }
            Spacer(Modifier.height(14.dp))
            Caps("Key")
            KEY_TABLE.chunked(6).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { (n, u) -> Chip(n, key == u, Modifier.weight(1f), true) { key = if (key == u) 0 else u } }
                    repeat(6 - row.size) { Spacer(Modifier.weight(1f)) }
                }
                Spacer(Modifier.height(6.dp))
            }
            Spacer(Modifier.height(10.dp))
            Caps("Quick fill for ${OS_NAMES[os]}")
            presetsFor(os).chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { p ->
                        Chip(p.name, false, Modifier.weight(1f)) { name = p.name; kind = 0; mods = p.mods; key = p.key }
                    }
                    repeat(2 - row.size) { Spacer(Modifier.weight(1f)) }
                }
                Spacer(Modifier.height(8.dp))
            }
        } else {
            Caps("Text to type")
            Box(Modifier.fillMaxWidth().heightIn(min = 120.dp).background(Ios.row, Continuous(14.dp)).padding(14.dp)) {
                IosTextField(text, { text = it }, "Text typed on your computer when you tap the button", Modifier.fillMaxWidth(), singleLine = false)
            }
        }
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Key("Save", Modifier.weight(1f).height(50.dp), KeyStyle.Primary, Continuous(16.dp), 17.sp, FontWeight.SemiBold, onDown = {
                Prefs.saveMacro(Macro(draft.id, name.trim().ifEmpty { "Button" }, kind, mods, key, text))
                close()
            })
            if (existing) {
                Key("Delete", Modifier.weight(1f).height(50.dp), KeyStyle.Card, Continuous(16.dp), 17.sp, FontWeight.Medium, onDown = {
                    Prefs.deleteMacro(draft.id)
                    close()
                })
            }
        }
        if (existing) {
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Key("◀ Move earlier", Modifier.weight(1f).height(44.dp), KeyStyle.Card, Continuous(14.dp), 14.sp, FontWeight.Medium, onDown = { Prefs.moveMacro(draft.id, -1) })
                Key("Move later ▶", Modifier.weight(1f).height(44.dp), KeyStyle.Card, Continuous(14.dp), 14.sp, FontWeight.Medium, onDown = { Prefs.moveMacro(draft.id, 1) })
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}
