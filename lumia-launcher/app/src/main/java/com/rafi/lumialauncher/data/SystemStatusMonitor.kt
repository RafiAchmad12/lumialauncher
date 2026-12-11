package com.rafi.lumialauncher.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.BatteryManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalTime
import java.time.format.DateTimeFormatter

data class SystemStatus(
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false,
    val networkLabel: String = "4G",
    val isWifi: Boolean = false,
    val timeText: String = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")),
)

/**
 * Event-driven system status monitor (battery, network, clock).
 * Uses OS broadcasts and NetworkCallback with zero background polling.
 */
class SystemStatusMonitor(private val context: Context) {

    private val _status = MutableStateFlow(SystemStatus())
    val status: StateFlow<SystemStatus> = _status.asStateFlow()

    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private val batteryAndTimeReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_BATTERY_CHANGED -> updateBattery(intent)
                Intent.ACTION_TIME_TICK, Intent.ACTION_TIME_CHANGED -> updateTime()
            }
        }
    }

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) = refreshNetwork()
        override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) = refreshNetwork()
        override fun onLost(network: Network) = refreshNetwork()
    }

    fun start() {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
        }
        val sticky = context.registerReceiver(batteryAndTimeReceiver, filter)
        if (sticky != null) updateBattery(sticky)
        updateTime()
        refreshNetwork()
        runCatching { connectivityManager.registerDefaultNetworkCallback(networkCallback) }
    }

    fun stop() {
        runCatching { context.unregisterReceiver(batteryAndTimeReceiver) }
        runCatching { connectivityManager.unregisterNetworkCallback(networkCallback) }
    }

    private fun updateBattery(intent: Intent) {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val pct = if (level >= 0) (level * 100) / scale else _status.value.batteryPercent
        _status.value = _status.value.copy(batteryPercent = pct, isCharging = charging)
    }

    private fun updateTime() {
        val now = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
        _status.value = _status.value.copy(timeText = now)
    }

    private fun refreshNetwork() {
        val active = connectivityManager.activeNetwork
        val caps = connectivityManager.getNetworkCapabilities(active)
        val isWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val isCell = caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
        val label = when {
            isWifi -> "Wi-Fi"
            isCell -> "4G"
            else -> "No Sim"
        }
        _status.value = _status.value.copy(networkLabel = label, isWifi = isWifi)
    }
}
