package com.fluidstuffs.padhid

import android.annotation.SuppressLint
import android.bluetooth.*
import android.content.Context
import androidx.compose.runtime.*

@SuppressLint("MissingPermission")
class HidController(private val ctx: Context) {
    private val adapter: BluetoothAdapter? =
        (ctx.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter
    private var hid: BluetoothHidDevice? = null
    private var host: BluetoothDevice? = null
    private var started = false

    var status by mutableStateOf("Starting…")
    var connected by mutableStateOf(false)
    var hostAddress by mutableStateOf<String?>(null)
    var bonded by mutableStateOf(listOf<BluetoothDevice>())
    var mods by mutableIntStateOf(0)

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
            "FluidPad", "Touchpad, keyboard & gamepad", "FluidStuffs",
            BluetoothHidDevice.SUBCLASS1_COMBO, HidDescriptor.BYTES
        )
        hid?.registerApp(sdp, null, null, ctx.mainExecutor, object : BluetoothHidDevice.Callback() {
            override fun onAppStatusChanged(pluggedDevice: BluetoothDevice?, registered: Boolean) {
                status = if (registered) "Ready — pair from laptop" else "Not registered"
            }
            override fun onConnectionStateChanged(device: BluetoothDevice, state: Int) {
                when (state) {
                    BluetoothProfile.STATE_CONNECTED -> { host = device; hostAddress = device.address; connected = true; status = "Connected · ${nameOf(device)}" }
                    BluetoothProfile.STATE_DISCONNECTED -> { if (host == device) { host = null; hostAddress = null; connected = false }; status = "Disconnected" }
                }
            }
        })
    }

    fun nameOf(d: BluetoothDevice): String = try { d.name ?: d.address } catch (e: SecurityException) { "Device" }
    fun refreshBonded() { bonded = try { adapter?.bondedDevices?.toList() ?: emptyList() } catch (e: SecurityException) { emptyList() } }
    fun connect(d: BluetoothDevice) { hid?.connect(d) }
    fun stop() { try { hid?.unregisterApp() } catch (_: Exception) {}; adapter?.closeProfileProxy(BluetoothProfile.HID_DEVICE, hid) }

    private fun send(id: Int, data: ByteArray) { host?.let { hid?.sendReport(it, id, data) } }

    // ---------- Keyboard ----------
    private fun kb(key: Int) = send(1, byteArrayOf(mods.toByte(), 0, key.toByte(), 0, 0, 0, 0, 0))
    fun toggleMod(bit: Int) { mods = mods xor bit; kb(0) }
    fun keyDown(usage: Int) = kb(usage)
    fun keyUp() { kb(0); if (mods != 0) { mods = 0; kb(0) } }

    // ---------- Mouse ----------
    private var mBtn = 0
    fun mouseMove(dx: Int, dy: Int, wheel: Int = 0) = send(2, byteArrayOf(
        mBtn.toByte(), dx.coerceIn(-127, 127).toByte(), dy.coerceIn(-127, 127).toByte(), wheel.coerceIn(-127, 127).toByte()))
    fun mouseButton(bit: Int, down: Boolean) { mBtn = if (down) mBtn or bit else mBtn and bit.inv(); mouseMove(0, 0) }
    fun click(bit: Int) { mouseButton(bit, true); mouseButton(bit, false) }

    // ---------- Gamepad ----------
    private var pBtn = 0; private var dpad = 0
    private val axes = ByteArray(4); private val trig = ByteArray(2)
    private fun pad() {
        val hat = when (dpad) { 1 -> 0; 3 -> 1; 2 -> 2; 6 -> 3; 4 -> 4; 12 -> 5; 8 -> 6; 9 -> 7; else -> 15 }
        send(3, byteArrayOf((pBtn and 0xFF).toByte(), ((pBtn shr 8) and 0xFF).toByte(), hat.toByte(),
            axes[0], axes[1], axes[2], axes[3], trig[0], trig[1]))
    }
    fun padButton(bit: Int, down: Boolean) { pBtn = if (down) pBtn or (1 shl bit) else pBtn and (1 shl bit).inv(); pad() }
    fun padDpad(bit: Int, down: Boolean) { dpad = if (down) dpad or bit else dpad and bit.inv(); pad() }
    fun padStick(left: Boolean, x: Int, y: Int) {
        val i = if (left) 0 else 2
        axes[i] = x.coerceIn(-127, 127).toByte(); axes[i + 1] = y.coerceIn(-127, 127).toByte(); pad()
    }
    fun padTrigger(left: Boolean, v: Int) { trig[if (left) 0 else 1] = v.toByte(); pad() }
}
