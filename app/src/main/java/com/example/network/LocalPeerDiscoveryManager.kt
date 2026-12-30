package com.example.network

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.net.Inet4Address
import java.util.concurrent.ConcurrentHashMap

data class DiscoveredPeer(
    val serviceName: String,
    val displayName: String,
    val hostPort: String,
    val lastSeenAt: Long = System.currentTimeMillis()
)

/**
 * Automatic zero-typing LAN / Hotspot / VPN peer discovery using Android NsdManager (mDNS).
 * Uses service type `_onceaweek._tcp.` matching iOS `Info.plist` (`NSBonjourServices`).
 */
class LocalPeerDiscoveryManager(context: Context) {
    private val nsdManager = context.getSystemService(Context.NSD_SERVICE) as? NsdManager
    private val _discoveredPeers = MutableStateFlow<List<DiscoveredPeer>>(emptyList())
    val discoveredPeers: StateFlow<List<DiscoveredPeer>> = _discoveredPeers.asStateFlow()

    private val peersMap = ConcurrentHashMap<String, DiscoveredPeer>()
    private var registrationListener: NsdManager.RegistrationListener? = null
    private var discoveryListener: NsdManager.DiscoveryListener? = null
    private var ownServiceName: String? = null
    private var isStarted = false

    companion object {
        const val SERVICE_TYPE = "_onceaweek._tcp."
    }

    @Synchronized
    fun start(displayName: String, port: Int) {
        val manager = nsdManager ?: return
        if (isStarted) return
        isStarted = true

        val cleanName = displayName
            .replace(Regex("[^A-Za-z0-9ÄÖÜäöüß _-]"), "")
            .trim()
            .take(24)
            .ifBlank { "Peer" }
        val serviceName = "OAW-$cleanName-${port}"
        ownServiceName = serviceName

        // Register our device
        val info = NsdServiceInfo().apply {
            this.serviceName = serviceName
            this.serviceType = SERVICE_TYPE
            this.port = port
        }
        val regListener = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(serviceInfo: NsdServiceInfo) {
                ownServiceName = serviceInfo.serviceName
            }
            override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit
            override fun onServiceUnregistered(serviceInfo: NsdServiceInfo) = Unit
            override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit
        }
        registrationListener = regListener
        runCatching { manager.registerService(info, NsdManager.PROTOCOL_DNS_SD, regListener) }

        // Discover nearby peers
        val discListener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String) = Unit
            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                runCatching { manager.stopServiceDiscovery(this) }
            }
            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {
                runCatching { manager.stopServiceDiscovery(this) }
            }
            override fun onDiscoveryStopped(serviceType: String) = Unit

            override fun onServiceFound(service: NsdServiceInfo) {
                if (service.serviceType != SERVICE_TYPE && !service.serviceType.startsWith("_onceaweek._tcp")) return
                if (service.serviceName == ownServiceName) return
                resolvePeer(manager, service)
            }

            override fun onServiceLost(service: NsdServiceInfo) {
                peersMap.remove(service.serviceName)
                publishPeers()
            }
        }
        discoveryListener = discListener
        runCatching { manager.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, discListener) }
    }

    @Synchronized
    fun restart(displayName: String, port: Int) {
        stop()
        start(displayName, port)
    }

    @Synchronized
    fun stop() {
        val manager = nsdManager ?: return
        registrationListener?.let { listener ->
            runCatching { manager.unregisterService(listener) }
        }
        discoveryListener?.let { listener ->
            runCatching { manager.stopServiceDiscovery(listener) }
        }
        registrationListener = null
        discoveryListener = null
        isStarted = false
    }

    @Suppress("DEPRECATION")
    private fun resolvePeer(manager: NsdManager, service: NsdServiceInfo) {
        runCatching {
            manager.resolveService(service, object : NsdManager.ResolveListener {
                override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit

                override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                    if (serviceInfo.serviceName == ownServiceName) return
                    val hostAddr = serviceInfo.host
                    val ip = (hostAddr as? Inet4Address)?.hostAddress
                        ?: hostAddr?.hostAddress
                        ?: return
                    val myIps = LocalNetworkUtils.getLocalIpv4Addresses().map { it.second }.toSet()
                    if (ip in myIps) return

                    val port = serviceInfo.port
                    if (port <= 0) return
                    val friendly = serviceInfo.serviceName
                        .removePrefix("OAW-")
                        .substringBeforeLast("-")
                        .ifBlank { serviceInfo.serviceName }
                    peersMap[serviceInfo.serviceName] = DiscoveredPeer(
                        serviceName = serviceInfo.serviceName,
                        displayName = friendly,
                        hostPort = "$ip:$port",
                        lastSeenAt = System.currentTimeMillis()
                    )
                    publishPeers()
                }
            })
        }
    }

    private fun publishPeers() {
        _discoveredPeers.value = peersMap.values
            .distinctBy { it.hostPort }
            .sortedByDescending { it.lastSeenAt }
    }
}
