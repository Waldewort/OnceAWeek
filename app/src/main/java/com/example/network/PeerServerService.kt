package com.example.network

import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.OnceAWeekApp
import com.example.R
import com.example.notifications.ReminderNotifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class PeerServerService : Service() {
    companion object {
        const val ACTION_START = "com.example.action.START_PEER_SERVER"
        const val ACTION_STOP = "com.example.action.STOP_PEER_SERVER"
        const val EXTRA_PORT = "extra_port"
        private const val NOTIF_ID = 4201
        private const val BACKGROUND_POLL_INTERVAL_MS = 60_000L

        fun start(context: Context, port: Int) {
            val intent = Intent(context, PeerServerService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_PORT, port)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, PeerServerService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.startService(intent) }
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var pollJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val app = application as OnceAWeekApp
        if (intent?.action == ACTION_STOP) {
            pollJob?.cancel()
            app.stopLocalServer()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val port = intent?.getIntExtra(EXTRA_PORT, 8421) ?: 8421
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(NOTIF_ID, notification)
        }
        app.startLocalServer(port)
        startBackgroundSyncLoop(app)
        return START_STICKY
    }

    private fun startBackgroundSyncLoop(app: OnceAWeekApp) {
        if (pollJob?.isActive == true) return
        pollJob = serviceScope.launch {
            while (isActive) {
                delay(BACKGROUND_POLL_INTERVAL_MS)
                runCatching {
                    val profile = app.repository.getProfileOnce() ?: return@runCatching
                    val groups = app.repository.getGroupsOnce()
                    groups.filter { !it.isArchived }.forEach { group ->
                        val hasEndpoints = app.repository.getEndpointsOnce(group.id).isNotEmpty()
                        if (hasEndpoints) {
                            app.syncClient.syncGroup(group.id)
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        pollJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun buildNotification() = run {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, PeerServerService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        NotificationCompat.Builder(this, ReminderNotifier.CHANNEL_SYNC)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("OnceAWeek · Hintergrundempfang")
            .setContentText("Empfängt neue Bilder & Videos deiner Gruppen")
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(openIntent)
            .addAction(0, "Stoppen", stopIntent)
            .build()
    }
}
