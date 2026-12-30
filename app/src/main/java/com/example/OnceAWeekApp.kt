package com.example

import android.app.Application
import com.example.data.OnceAWeekRepository
import com.example.data.local.OnceAWeekDatabase
import com.example.data.media.MediaStorageManager
import com.example.network.BackgroundSyncWorker
import com.example.network.LocalPeerDiscoveryManager
import com.example.network.LocalPeerHttpServer
import com.example.network.LocalPeerSyncClient
import com.example.network.PeerServerService
import com.example.network.SyncSlotScheduler
import com.example.notifications.ReminderNotifier
import com.example.notifications.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class OnceAWeekApp : Application() {
    lateinit var database: OnceAWeekDatabase
        private set
    lateinit var repository: OnceAWeekRepository
        private set
    lateinit var notifier: ReminderNotifier
        private set
    lateinit var reminderScheduler: ReminderScheduler
        private set
    lateinit var peerServer: LocalPeerHttpServer
        private set
    lateinit var syncClient: LocalPeerSyncClient
        private set
    lateinit var discoveryManager: LocalPeerDiscoveryManager
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        database = OnceAWeekDatabase.getInstance(this)
        val mediaStorage = MediaStorageManager(this)
        repository = OnceAWeekRepository(database.dao(), mediaStorage)
        notifier = ReminderNotifier(this).also { it.createChannels() }
        reminderScheduler = ReminderScheduler(this)
        peerServer = LocalPeerHttpServer(repository, notifier)
        syncClient = LocalPeerSyncClient(repository, notifier)
        discoveryManager = LocalPeerDiscoveryManager(this)

        // Ensure no lingering visible foreground-service notification stays active
        runCatching { PeerServerService.stop(this) }

        appScope.launch {
            val profile = repository.getProfileOnce()
            if (profile != null) {
                if (!profile.syncServerEnabled) {
                    repository.updateServerSettings(true, profile.serverPort)
                }
                peerServer.start(profile.serverPort)
                discoveryManager.start(profile.displayName, profile.serverPort)
                SyncSlotScheduler.scheduleNextSlot(this@OnceAWeekApp)
                BackgroundSyncWorker.schedule(this@OnceAWeekApp)
            }
            repository.getGroupsOnce().forEach { reminderScheduler.scheduleForGroup(it) }
        }
    }

    fun startLocalServer(port: Int, displayName: String? = null) {
        peerServer.start(port)
        val name = displayName ?: "Peer"
        discoveryManager.start(name, port)
    }

    fun stopLocalServer() {
        discoveryManager.stop()
        peerServer.stop()
    }
}
