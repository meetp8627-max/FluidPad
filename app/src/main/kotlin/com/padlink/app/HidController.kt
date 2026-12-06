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
 * Continuous input (mouse movement, scroll, sticks) is coalesced and sent on an adaptive tick:
 * if the phone's Bluetooth stack is slow, the tick stretches so reports never queue up and the
 * cursor stays live instead of lagging behind.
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
    /** Average time one Bluetooth report takes to hand off, in ms (shown in the header). */
    var sendMs by mutableIntStateOf(0)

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
        // Ask the stack for low-latency outgoing traffic (~11 ms) instead of its sleepy default.
        val lowLatency = BluetoothHidDeviceAppQosSettings(
            BluetoothHidDeviceAppQosSettings.SERVICE_BEST_EFFORT, 800, 9, 0, 11250,
            BluetoothHidDeviceAppQosSettings.MAX
        )
        hid?.registerApp(sdp, null, lowLatency, ctx.mainExecutor, object : BluetoothHidDevice.Callback() {
            override fun onAppStatusChanged(pluggedDevice: BluetoothDevice?, registered: Boolean) {
                status = if (registered) "Ready — pair from laptop" else "Not registered"
            }
            override fun onConnectionStateChanged(device: BluetoothDevice, state: Int) {
                when (state) {
                    BluetoothProfile.STATE_CONNECTED -> { host = device; hostAddress = device.address; hostName = nameOf(device); connected = true; status = "Connected · ${nameOf(device)}" }
                    BluetoothProfile.STATE_DISCONNECTED -> { if (host == device) { host = null; hostAddress = null; hostName = null; connected = false; sendMs = 0 }; status = "Disconnected" }
                }
            }
        })
    }

    fun nameOf(d: BluetoothDevice): String = try { d.name ?: d.address } catch (e: SecurityException) { "Device" }
    fun refreshBonded() { bonded = try { adapter?.bondedDevices?.toList() ?: emptyList() } catch (e: SecurityException) { emptyList() } }
    fun connect(d: BluetoothDevice) { hid?.connect(d) }
    fun stop() {
        io.removeCallbacksAndMessages(null)
        try { hid?.unregisterApp() } catch (_: Exception) {}
        adapter?.closeProfileProxy(BluetoothProfile.HID_DEVICE, hid)
        thread.quitSafely()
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
    private fun kb(m: Int, key: Int) { io.post { send(1, byteArrayOf(m.toByte(), 0, key.toByte(), 0, 0, 0, 0, 0)) } }
    fun toggleMod(bit: Int) { mods = mods xor bit; kb(mods, 0) }
    fun keyDown(usage: Int) { kb(mods, usage) }
    fun combo(m: Int, usage: Int) { kb(m, usage); kb(0, 0) }
    fun keyUp() { val m = mods; kb(m, 0); if (m != 0) { mods = 0; kb(0, 0) } }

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
    private var pScheduled = false

    private fun padNow() {
        val hat = when (dpad) { 1 -> 0; 3 -> 1; 2 -> 2; 6 -> 3; 4 -> 4; 12 -> 5; 8 -> 6; 9 -> 7; else -> 15 }
        send(3, byteArrayOf((pBtn and 0xFF).toByte(), ((pBtn shr 8) and 0xFF).toByte(), hat.toByte(),
            axes[0], axes[1], axes[2], axes[3], trig[0], trig[1]))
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
}
