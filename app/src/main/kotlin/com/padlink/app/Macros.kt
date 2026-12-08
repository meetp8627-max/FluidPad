package com.padlink.app

val OS_NAMES = listOf("Windows", "macOS", "Linux", "Android")

fun modName(bit: Int, os: Int): String = when (bit) {
    1 -> "Ctrl"
    2 -> "Shift"
    4 -> if (os == 1) "Opt" else "Alt"
    else -> when (os) { 1 -> "Cmd"; 2 -> "Super"; 3 -> "Meta"; else -> "Win" }
}

fun modLabel(bit: Int, os: Int): String = modName(bit, os).lowercase()

/** Modifier used for Copy / Paste / Undo / Select All. */
fun cmdMod(os: Int): Int = if (os == 1) 0x08 else 0x01

/** Modifier held while pinching (Ctrl + scroll zooms; Cmd on macOS). */
fun zoomMod(os: Int): Int = if (os == 1) 0x08 else 0x01

/** Three-finger swipe actions per host OS. dir: 0 left, 1 right, 2 up, 3 down. Returns [modifiers, usage]. */
fun swipeAction(os: Int, dir: Int): IntArray = when (os) {
    1 -> when (dir) {   // macOS: Spaces and Mission Control
        0 -> intArrayOf(0x01, 0x50); 1 -> intArrayOf(0x01, 0x4F); 2 -> intArrayOf(0x01, 0x52); else -> intArrayOf(0x01, 0x51)
    }
    2 -> when (dir) {   // GNOME: workspaces, overview, show desktop
        0 -> intArrayOf(0x05, 0x50); 1 -> intArrayOf(0x05, 0x4F); 2 -> intArrayOf(0x08, 0); else -> intArrayOf(0x08, 0x07)
    }
    3 -> when (dir) {   // Android: app switch, home, back
        0 -> intArrayOf(0x06, 0x2B); 1 -> intArrayOf(0x04, 0x2B); 2 -> intArrayOf(0x08, 0x28); else -> intArrayOf(0, 0x29)
    }
    else -> when (dir) { // Windows: virtual desktops, Task View, Show Desktop
        0 -> intArrayOf(0x09, 0x50); 1 -> intArrayOf(0x09, 0x4F); 2 -> intArrayOf(0x08, 0x2B); else -> intArrayOf(0x08, 0x07)
    }
}

val KEY_TABLE: List<Pair<String, Int>> = buildList {
    for (c in 'A'..'Z') add(c.toString() to 0x04 + (c - 'A'))
    for (d in 1..9) add("$d" to 0x1D + d)
    add("0" to 0x27)
    for (f in 1..12) add("F$f" to 0x39 + f)
    addAll(
        listOf(
            "Esc" to 0x29, "Tab" to 0x2B, "Enter" to 0x28, "Space" to 0x2C, "⌫" to 0x2A, "Del" to 0x4C,
            "←" to 0x50, "→" to 0x4F, "↑" to 0x52, "↓" to 0x51,
            "Home" to 0x4A, "End" to 0x4D, "PgUp" to 0x4B, "PgDn" to 0x4E, "PrtSc" to 0x46, "Ins" to 0x49,
            "-" to 0x2D, "=" to 0x2E, "[" to 0x2F, "]" to 0x30, ";" to 0x33, "'" to 0x34, "," to 0x36, "." to 0x37, "/" to 0x38,
        )
    )
}

fun comboText(mods: Int, key: Int, os: Int): String {
    val parts = ArrayList<String>()
    for (b in intArrayOf(1, 2, 4, 8)) if ((mods and b) != 0) parts.add(modName(b, os))
    val k = KEY_TABLE.firstOrNull { it.second == key }?.first
    if (k != null) parts.add(k)
    return parts.joinToString(" + ")
}

class Preset(val name: String, val mods: Int, val key: Int)

fun presetsFor(os: Int): List<Preset> = when (os) {
    1 -> listOf(
        Preset("Spotlight", 0x08, 0x2C), Preset("Screenshot", 0x0A, 0x21), Preset("Screenshot tool", 0x0A, 0x22),
        Preset("Lock screen", 0x09, 0x14), Preset("Mission Control", 0x01, 0x52), Preset("Force quit", 0x0C, 0x29),
        Preset("Close window", 0x08, 0x1A), Preset("Switch app", 0x08, 0x2B), Preset("Emoji", 0x09, 0x2C), Preset("Quit app", 0x08, 0x14),
    )
    2 -> listOf(
        Preset("Overview", 0x08, 0), Preset("Lock screen", 0x08, 0x0F), Preset("Terminal", 0x05, 0x17),
        Preset("Screenshot", 0, 0x46), Preset("Close window", 0x04, 0x3D), Preset("Switch window", 0x04, 0x2B),
        Preset("Show desktop", 0x08, 0x07), Preset("Next workspace", 0x05, 0x4F),
    )
    3 -> listOf(
        Preset("Home", 0x08, 0x28), Preset("Back", 0, 0x29), Preset("Recents", 0x04, 0x2B),
        Preset("Notifications", 0x08, 0x11), Preset("Settings", 0x08, 0x0C), Preset("Search", 0x08, 0), Preset("Lock", 0x08, 0x0F),
    )
    else -> listOf(
        Preset("Task Manager", 0x03, 0x29), Preset("Lock PC", 0x08, 0x0F), Preset("Screenshot", 0x0A, 0x16),
        Preset("Show desktop", 0x08, 0x07), Preset("Task View", 0x08, 0x2B), Preset("Close window", 0x04, 0x3D),
        Preset("Run", 0x08, 0x15), Preset("Emoji", 0x08, 0x37), Preset("Settings", 0x08, 0x0C),
        Preset("Clipboard", 0x08, 0x19), Preset("Snap left", 0x08, 0x50), Preset("Snap right", 0x08, 0x4F),
    )
}

fun runMacro(hid: HidController, m: Macro) {
    if (m.kind == 1) hid.typeText(m.text) else hid.combo(m.mods, m.key)
}
