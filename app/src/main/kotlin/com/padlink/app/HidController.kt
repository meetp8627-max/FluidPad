package com.padlink.app

import android.annotation.SuppressLint
import android.bluetooth.*
import android.content.Context
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import androidx.compose.runtime.*
import kotlin.math.roundToInt

/**
 * All Bluetooth sending happens on one background thread ("hid-io"), never on the UI thread.
 * Continuous input (mouse movement, scroll, sticks) is coalesced and sent on an adaptive tick so a
 * slow Bluetooth stack can't queue reports up and make the cursor lag.
 */
@SuppressLint("MissingPermission")
class HidController(private val ctx: Context) {
    private val adapter: BluetoothAdapter? =
        (ctx.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter
    private var hid: BluetoothHidDevice? = null
    @Volatile private var host: BluetoothDevice? = null
    private var started = false

    private val thread = HandlerThread("hid-io").apply { start() }
    private val io = Handler(thread.looper)
    private val main = Handler(Looper.getMainLooper())

    // adaptive pacing (io thread only)
    private var tick = 14L
    private var emaMs = 0f
    private var lastUiPost = 0L

    var status by mutableStateOf("Starting…")
    var connected by mutableStateOf(false)
    var hostAddress by mutableStateOf<String?>(null)
    var hostName by mutableStateOf<String?>(null)
    var bonded by mutableStateOf(listOf<BluetoothDevice>())
    var mods by mutableIntStateOf(0)
    var sendMs by mutableIntStateOf(0)

    /** Called (on the main thread) whenever the ready / connected state changes. */
    var listener: (() -> Unit)? = null

    fun start() {
        if (started) return
        started = true
        if (adapter == null || !adapter.isEnabled) { status = "Turn Bluetooth on"; started = false; return }
        adapter.getProfileProxy(ctx, object : BluetoothProfile.ServiceListener {
            override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
                hid = proxy as BluetoothHidDevice
                register()
            }
            override fun onServiceDisconnected(profile: Int) { hid = null; status = "HID service lost" }
        }, BluetoothProfile.HID_DEVICE)
        refreshBonded()
    }

    private fun register() {
        val sdp = BluetoothHidDeviceAppSdpSettings(
            "PadLink", "Trackpad, keyboard & gamepad", "PadLink",
            BluetoothHidDevice.SUBCLASS1_COMBO, HidDescriptor.BYTES
        )
        val lowLatency = BluetoothHidDeviceAppQosSettings(
            BluetoothHidDeviceAppQosSettings.SERVICE_BEST_EFFORT, 800, 9, 0, 11250,
            BluetoothHidDeviceAppQosSettings.MAX
        )
        hid?.registerApp(sdp, null, lowLatency, ctx.mainExecutor, object : BluetoothHidDevice.Callback() {
            override fun onAppStatusChanged(pluggedDevice: BluetoothDevice?, registered: Boolean) {
                status = if (registered) "Ready — pair from laptop" else "Not registered"
                if (registered && Prefs.autoReconnect && Prefs.lastHost.isNotEmpty() && !connected) {
                    refreshBonded()
                    bonded.firstOrNull { it.address == Prefs.lastHost }?.let { hid?.connect(it) }
                }
                listener?.invoke()
            }
            override fun onConnectionStateChanged(device: BluetoothDevice, state: Int) {
                when (state) {
                    BluetoothProfile.STATE_CONNECTED -> {
                        host = device; hostAddress = device.address; hostName = nameOf(device); connected = true
                        status = "Connected · ${nameOf(device)}"
                        Prefs.currentHost = device.address
                        Prefs.hostOs = Prefs.osFor(device.address) ?: Prefs.guessOs(nameOf(device)) ?: Prefs.hostOs
                        Prefs.lastHost = device.address; Prefs.save()
                    }
                    BluetoothProfile.STATE_DISCONNECTED -> {
                        if (host == device) { host = null; hostAddress = null; hostName = null; connected = false; sendMs = 0 }
                        status = "Disconnected"
                    }
                }
                listener?.invoke()
            }
        })
    }

    fun nameOf(d: BluetoothDevice): String = try { d.name ?: d.address } catch (e: SecurityException) { "Device" }
    fun refreshBonded() { bonded = try { adapter?.bondedDevices?.toList() ?: emptyList() } catch (e: SecurityException) { emptyList() } }
    fun connect(d: BluetoothDevice) { hid?.connect(d) }

    fun stop() {
        io.removeCallbacksAndMessages(null)
        try { hid?.unregisterApp() } catch (_: Exception) {}
        try { adapter?.closeProfileProxy(BluetoothProfile.HID_DEVICE, hid) } catch (_: Exception) {}
        hid = null; host = null; hostAddress = null; hostName = null; connected = false; started = false
        status = "Stopped — open PadLink to start again"
    }

    private fun send(id: Int, data: ByteArray) {
        val h = host ?: return
        val t0 = System.nanoTime()
        hid?.sendReport(h, id, data)
        val ms = (System.nanoTime() - t0) / 1_000_000f
        emaMs = emaMs * 0.8f + ms * 0.2f
        tick = (emaMs * 1.5f).toLong().coerceIn(12L, 45L)
        val now = System.currentTimeMillis()
        if (now - lastUiPost > 700) { lastUiPost = now; val v = emaMs.roundToInt(); main.post { sendMs = v } }
    }

    // ---------- Keyboard ----------
    private fun kbBytes(m: Int, key: Int) = byteArrayOf(m.toByte(), 0, key.toByte(), 0, 0, 0, 0, 0)
    private fun kb(m: Int, key: Int) { io.post { send(1, kbBytes(m, key)) } }
    fun toggleMod(bit: Int) { mods = mods xor bit; kb(mods, 0) }
    fun keyDown(usage: Int) { kb(mods, usage) }
    fun keyDownWith(extra: Int, usage: Int) { kb(mods or extra, usage) }
    fun combo(m: Int, usage: Int) { kb(m, usage); kb(0, 0) }
    fun holdCtrl(on: Boolean) { kb(if (on) 0x01 else 0, 0) }
    fun holdMod(mask: Int, on: Boolean) { kb(if (on) mask else 0, 0) }
    fun keyUp() { val m = mods; kb(m, 0); if (m != 0) { mods = 0; kb(0, 0) } }

    // ---------- Media keys (report ID 4) ----------
    fun mediaDown(bit: Int) { io.post { send(4, byteArrayOf((1 shl bit).toByte())) } }
    fun mediaUp() { io.post { send(4, byteArrayOf(0)) } }

    // ---------- Type text (US layout) ----------
    private val plainSyms = "-=[]\\;'`,./"
    private val shiftSyms = "_+{}|:\"~<>?"
    private val symUsage = intArrayOf(0x2D, 0x2E, 0x2F, 0x30, 0x31, 0x33, 0x34, 0x35, 0x36, 0x37, 0x38)
    private val shiftDigits = "!@#\$%^&*()"

    private fun charKey(c: Char): Int {
        val shift = 0x02 shl 8
        if (c in 'a'..'z') return 0x04 + (c - 'a')
        if (c in 'A'..'Z') return shift or (0x04 + (c - 'A'))
        if (c in '1'..'9') return 0x1E + (c - '1')
        if (c == '0') return 0x27
        if (c == ' ') return 0x2C
        if (c == '\n') return 0x28
        if (c == '\t') return 0x2B
        val sd = shiftDigits.indexOf(c)
        if (sd >= 0) return shift or (0x1E + sd)
        val p = plainSyms.indexOf(c)
        if (p >= 0) return symUsage[p]
        val q = shiftSyms.indexOf(c)
        if (q >= 0) return shift or symUsage[q]
        return -1
    }

    fun canType(c: Char): Boolean = charKey(c) >= 0

    fun typeText(text: String) {
        val keys = ArrayList<Int>()
        for (ch in text.take(800)) { val k = charKey(ch); if (k >= 0) keys.add(k) }
        var i = 0
        var down = true
        val step = object : Runnable {
            override fun run() {
                if (i >= keys.size) return
                val k = keys[i]
                if (down) { send(1, kbBytes(k shr 8, k and 0xFF)); down = false }
                else { send(1, kbBytes(0, 0)); down = true; i++ }
                io.postDelayed(this, if (down) 10L else 8L)
            }
        }
        io.post(step)
    }

    // ---------- Mouse (state lives on the io thread) ----------
    private var mBtn = 0
    private var pdx = 0; private var pdy = 0; private var pw = 0
    private var mScheduled = false

    fun mouseMove(dx: Int, dy: Int, wheel: Int = 0) {
        io.post { pdx += dx; pdy += dy; pw += wheel; scheduleMouse() }
    }
    private fun scheduleMouse() {
        if (mScheduled) return
        mScheduled = true
        io.postDelayed({ mScheduled = false; flushMouse() }, tick)
    }
    private fun flushMouse() {
        if (pdx == 0 && pdy == 0 && pw == 0) return
        val x = pdx.coerceIn(-127, 127); val y = pdy.coerceIn(-127, 127); val w = pw.coerceIn(-127, 127)
        pdx -= x; pdy -= y; pw -= w
        send(2, byteArrayOf(mBtn.toByte(), x.toByte(), y.toByte(), w.toByte()))
        if (pdx != 0 || pdy != 0 || pw != 0) scheduleMouse()
    }
    fun mouseButton(bit: Int, down: Boolean) {
        io.post {
            flushMouse()
            mBtn = if (down) mBtn or bit else mBtn and bit.inv()
            send(2, byteArrayOf(mBtn.toByte(), 0, 0, 0))
        }
    }
    fun click(bit: Int) { mouseButton(bit, true); mouseButton(bit, false) }

    // ---------- Gamepad ----------
    private var pBtn = 0; private var dpad = 0
    private val axes = ByteArray(4); private val trig = ByteArray(2)
    private var steer = 0; private var gx = 0; private var gy = 0
    private var pScheduled = false

    private fun axis(base: Byte, add: Int): Byte = (base + add).coerceIn(-127, 127).toByte()

    private fun padNow() {
        val hat = when (dpad) { 1 -> 0; 3 -> 1; 2 -> 2; 6 -> 3; 4 -> 4; 12 -> 5; 8 -> 6; 9 -> 7; else -> 15 }
        send(3, byteArrayOf((pBtn and 0xFF).toByte(), ((pBtn shr 8) and 0xFF).toByte(), hat.toByte(),
            axis(axes[0], steer), axes[1], axis(axes[2], gx), axis(axes[3], gy), trig[0], trig[1]))
    }
    private fun schedulePad() {
        if (pScheduled) return
        pScheduled = true
        io.postDelayed({ pScheduled = false; padNow() }, tick)
    }
    fun padButton(bit: Int, down: Boolean) { io.post { pBtn = if (down) pBtn or (1 shl bit) else pBtn and (1 shl bit).inv(); padNow() } }
    fun padDpad(bit: Int, down: Boolean) { io.post { dpad = if (down) dpad or bit else dpad and bit.inv(); padNow() } }
    fun padStick(left: Boolean, x: Int, y: Int) {
        io.post {
            val i = if (left) 0 else 2
            axes[i] = x.coerceIn(-127, 127).toByte(); axes[i + 1] = y.coerceIn(-127, 127).toByte()
            schedulePad()
        }
    }
    fun padTrigger(left: Boolean, v: Int) { io.post { trig[if (left) 0 else 1] = v.toByte(); padNow() } }
    /** Tilt steering: added to the left stick's X axis. */
    fun padSteer(x: Int) { io.post { steer = x; schedulePad() } }
    /** Gyro aiming: added to the right stick. */
    fun padGyro(x: Int, y: Int) { io.post { gx = x; gy = y; schedulePad() } }
}
