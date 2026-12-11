package com.rafi.lumialauncher.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.BatteryManager
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

@Immutable
data class SystemStatus(
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false,
    val networkLabel: String = "4G",
    val isWifi: Boolean = false,
    val timeText: String = LocalTime.now().format(TIME_FORMATTER),
    val today: LocalDate = LocalDate.now(),
)

/**
 * Event-driven system status monitor (battery, network, clock, date).
 * Thread-safe via atomic StateFlow.update and guarded against double registration.
 */
class SystemStatusMonitor(private val context: Context) {

    private val _status = MutableStateFlow(SystemStatus())
    val status: StateFlow<SystemStatus> = _status.asStateFlow()

    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private var isStarted = false

    private val batteryAndTimeReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_BATTERY_CHANGED -> updateBattery(intent)
                Intent.ACTION_TIME_TICK,
                Intent.ACTION_TIME_CHANGED,
                Intent.ACTION_DATE_CHANGED,
                Intent.ACTION_TIMEZONE_CHANGED,
                -> updateClockAndDate()
            }
        }
    }

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) = refreshNetwork()
        override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) = refreshNetwork()
        override fun onLost(network: Network) = refreshNetwork()
    }

    fun start() {
        if (isStarted) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        val sticky = context.registerReceiver(batteryAndTimeReceiver, filter)
        if (sticky != null) updateBattery(sticky)
        updateClockAndDate()
        refreshNetwork()
        runCatching { connectivityManager.registerDefaultNetworkCallback(networkCallback) }
        isStarted = true
    }

    fun stop() {
        if (!isStarted) return
        runCatching { context.unregisterReceiver(batteryAndTimeReceiver) }
        runCatching { connectivityManager.unregisterNetworkCallback(networkCallback) }
        isStarted = false
    }

    private fun updateBattery(intent: Intent) {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        _status.update { current ->
            val pct = if (level >= 0) (level * 100) / scale else current.batteryPercent
            if (current.batteryPercent == pct && current.isCharging == charging) {
                current
            } else {
                current.copy(batteryPercent = pct, isCharging = charging)
            }
        }
    }

    private fun updateClockAndDate() {
        val nowTime = LocalTime.now().format(TIME_FORMATTER)
        val nowDate = LocalDate.now()
        _status.update { current ->
            if (current.timeText == nowTime && current.today == nowDate) {
                current
            } else {
                current.copy(timeText = nowTime, today = nowDate)
            }
        }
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
        _status.update { current ->
            if (current.networkLabel == label && current.isWifi == isWifi) {
                current
            } else {
                current.copy(networkLabel = label, isWifi = isWifi)
            }
        }
    }
}
