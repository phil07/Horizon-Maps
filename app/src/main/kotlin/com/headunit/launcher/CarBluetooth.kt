package com.headunit.launcher

import android.Manifest
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import java.util.Locale

/**
 * Sees the phone connect to a car's Bluetooth and leave it, also without Android Auto: the car's settings are put in place
 * ([VehicleProfiles]), and where you parked is remembered. A car is known by its Bluetooth class, by being put to a car in Settings,
 * or by having connected just before Android Auto started.
 */
object CarBluetooth {
    /** Android 12 and newer ask for this one. */
    val PERMISSION: String? = if (android.os.Build.VERSION.SDK_INT >= 31) Manifest.permission.BLUETOOTH_CONNECT else null
    fun allowed(ctx: Context) = PERMISSION == null || ctx.checkSelfPermission(PERMISSION) == PackageManager.PERMISSION_GRANTED

    private class At(val pos: LL, val speed: Float, val time: Long)
    /** The phone's last position from the app's own GPS (only in memory: a fresh one is needed). */
    @Volatile private var last: At? = null
    fun noteFix(p: LL, speed: Float) { last = At(p, speed, System.currentTimeMillis()) }

    private fun learned(p: Prefs) = p.s(PreferenceKeys.CAR_BT_DEVICES, "").split(',').filter { it.isNotBlank() }

    /** Android Auto just started: a device that connected in the last 3 minutes is the car. */
    fun carStarted(p: Prefs) {
        val (addr, at) = p.s(PreferenceKeys.CAR_BT_LAST, "").split('|').takeIf { it.size == 2 } ?: return
        if (System.currentTimeMillis() - (at.toLongOrNull() ?: 0L) !in 0..180_000L) return
        learned(p).let { if (addr !in it) p.put(PreferenceKeys.CAR_BT_DEVICES, (listOf(addr) + it).take(8).joinToString(",")) }
    }

    internal fun isCarClass(major: Int, device: Int): Boolean = major == BluetoothClass.Device.Major.AUDIO_VIDEO &&
        (device == BluetoothClass.Device.AUDIO_VIDEO_CAR_AUDIO || device == BluetoothClass.Device.AUDIO_VIDEO_HANDSFREE)

    /** Whether a position from [atMs], moving at [speed] m/s, is good for the parked spot at [nowMs]. */
    internal fun usable(speed: Float, atMs: Long, nowMs: Long): Boolean = speed < 2.5f && nowMs - atMs in 0..300_000L

    @Suppress("MissingPermission", "DEPRECATION")
    fun onBluetooth(ctx: Context, intent: Intent) {
        val p = Prefs(ctx.applicationContext)
        if (!p.b(PreferenceKeys.PARK_BLUETOOTH, true) || !allowed(ctx)) return
        val dev = intent.getParcelableExtra<BluetoothDevice>(BluetoothDevice.EXTRA_DEVICE) ?: return
        val addr = dev.address ?: return
        val carClass = dev.bluetoothClass?.let { isCarClass(it.majorDeviceClass, it.deviceClass) } == true
        val now = System.currentTimeMillis()
        when (intent.action) {
            BluetoothDevice.ACTION_ACL_CONNECTED -> {
                p.put(PreferenceKeys.CAR_BT_LAST, "$addr|$now")
                VehicleProfiles.onConnected(p, addr, dev.name ?: "Bluetooth", carClass)
                // back in the car: the parked spot isn't needed any more
                if (addr in learned(p) || VehicleProfiles.knows(p, addr)) p.put(PreferenceKeys.PARKED_SPOT, "")
            }
            BluetoothDevice.ACTION_ACL_DISCONNECTED -> if (carClass || addr in learned(p) || VehicleProfiles.knows(p, addr)) {
                val at = last?.takeIf { usable(it.speed, it.time, now) }?.pos ?: lastKnown(ctx, now) ?: return
                p.put(PreferenceKeys.PARKED_SPOT, String.format(Locale.US, "%.6f,%.6f,%d", at.lat, at.lon, now))
            }
        }
    }

    /** The system's last position, when the app's own one isn't there: only a fresh and exact one. */
    @Suppress("MissingPermission")
    private fun lastKnown(ctx: Context, now: Long): LL? {
        val lm = ctx.getSystemService(android.location.LocationManager::class.java)
        return listOf(android.location.LocationManager.GPS_PROVIDER, android.location.LocationManager.NETWORK_PROVIDER)
            .mapNotNull { try { lm.getLastKnownLocation(it) } catch (e: Exception) { null } }
            .filter { usable(if (it.hasSpeed()) it.speed else 0f, it.time, now) && (!it.hasAccuracy() || it.accuracy < 80f) }
            .maxByOrNull { it.time }?.let { LL(it.latitude, it.longitude) }
    }
}

class CarBluetoothReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        try { CarBluetooth.onBluetooth(context, intent) } catch (e: Exception) { softFail(e) }
    }
}
