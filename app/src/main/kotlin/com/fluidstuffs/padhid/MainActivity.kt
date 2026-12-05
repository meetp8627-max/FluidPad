package com.fluidstuffs.padhid

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts

class MainActivity : ComponentActivity() {
    private lateinit var hid: HidController
    private val perms = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { hid.start() }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        hid = HidController(applicationContext)
        if (Build.VERSION.SDK_INT >= 31) {
            val need = arrayOf(Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_ADVERTISE)
            if (need.all { checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }) hid.start() else perms.launch(need)
        } else hid.start()
        setContent {
            FluidPadApp(hid) {
                startActivity(
                    Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE)
                        .putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 300)
                )
            }
        }
    }

    override fun onDestroy() { hid.stop(); super.onDestroy() }
}
