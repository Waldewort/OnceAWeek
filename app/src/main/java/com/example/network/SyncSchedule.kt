package com.example.network

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.OnceAWeekApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Shared synchronized clock schedule for ALL OnceAWeek devices (Android & iOS).
 * Every device wakes & exchanges snapshots together at the start (:00 sec) of every minute.
 * A 25-second active window absorbs minor OS scheduling jitter so peers meet reliably.
 */
object SyncSchedule {
    const val PROTOCOL_VERSION = 3
    const val INTERVAL_MINUTES = 1
    const val INTERVAL_MS = INTERVAL_MINUTES * 60_000L
    const val ACTIVE_WINDOW_MS = 25_000L
    val SLOTS_SECONDS = listOf(0)
    val SLOTS_MINUTES = listOf(0, 10, 20, 30, 40, 50) // Legacy advertisement compatibility

    fun nextSlotEpochMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        val remainder = nowMillis % INTERVAL_MS
        val next = nowMillis - remainder + INTERVAL_MS
        // Guard against firing immediately if we are within 1.5 seconds of the boundary
        return if (next - nowMillis < 1_500L) next + INTERVAL_MS else next
    }

    fun currentOrNextSlotStartMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        val remainder = nowMillis % INTERVAL_MS
        return nowMillis - remainder
    }

    fun isInsideActiveWindow(nowMillis: Long = System.currentTimeMillis()): Boolean {
        val remainder = nowMillis % INTERVAL_MS
        return remainder in 0L..ACTIVE_WINDOW_MS
    }

    fun secondsRemainingInMinute(nowMillis: Long = System.currentTimeMillis()): Long {
        val diff = nextSlotEpochMillis(nowMillis) - nowMillis
        return (diff / 1000L).coerceIn(0L, 60L)
    }

    fun minuteProgressFraction(nowMillis: Long = System.currentTimeMillis()): Float {
        return ((nowMillis % INTERVAL_MS).toFloat() / INTERVAL_MS.toFloat()).coerceIn(0f, 1f)
    }

    fun formatSlotClockTime(epochMillis: Long): String {
        val fmt = SimpleDateFormat("HH:mm:ss", Locale.GERMANY)
        return fmt.format(Date(epochMillis))
    }

    fun formatCountdown(nowMillis: Long = System.currentTimeMillis()): String {
        if (isInsideActiveWindow(nowMillis)) return "Gerade aktiv"
        val secs = secondsRemainingInMinute(nowMillis)
        return "in ${secs} Sek."
    }

    fun formatRelativeAge(epochMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        if (epochMillis <= 0L) return "Noch nie"
        val diffSec = ((nowMillis - epochMillis) / 1000L).coerceAtLeast(0L)
        return when {
            diffSec < 10L -> "gerade eben"
            diffSec < 60L -> "vor ${diffSec} Sek."
            diffSec < 3600L -> "vor ${diffSec / 60L} Min."
            diffSec < 86_400L -> "vor ${diffSec / 3600L} Std."
            else -> "vor ${diffSec / 86_400L} Tg."
        }
    }

    fun slotsJsonArray(): JSONArray = JSONArray().apply {
        SLOTS_SECONDS.forEach { put(it) }
    }
}

object SyncSlotScheduler {
    private const val REQUEST_CODE = 10_010

    fun scheduleNextSlot(context: Context, nowMillis: Long = System.currentTimeMillis()) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAt = SyncSchedule.nextSlotEpochMillis(nowMillis)
        val intent = Intent(context, SyncSlotReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        runCatching {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
    }
}

/**
 * Silent broadcast receiver triggered at every synchronized minute boundary (:00 sec).
 * Note: Android Doze may defer idle wakeups in deep sleep; when active, the ViewModel ticker
 * fires on the exact :00 second of every minute.
 */
class SyncSlotReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val app = context.applicationContext as? OnceAWeekApp
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                if (app != null) {
                    val profile = app.repository.getProfileOnce()
                    if (profile != null) {
                        app.startLocalServer(profile.serverPort)
                        val discoveredHosts = app.discoveryManager.discoveredPeers.value.map { it.hostPort }
                        app.repository.getGroupsOnce()
                            .filter { !it.isArchived }
                            .forEach { group ->
                                val hasEndpoints = app.repository.getEndpointsOnce(group.id).isNotEmpty()
                                if (hasEndpoints || discoveredHosts.isNotEmpty()) {
                                    app.syncClient.syncGroup(group.id, discoveredHosts)
                                }
                            }
                    }
                }
            }
            SyncSlotScheduler.scheduleNextSlot(context)
            pendingResult.finish()
        }
    }
}
