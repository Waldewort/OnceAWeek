package com.example.network

import java.net.Inet4Address
import java.net.NetworkInterface

object LocalNetworkUtils {
    fun getLocalIpv4Addresses(): List<Pair<String, String>> {
        val result = mutableListOf<Pair<String, String>>()
        runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return@runCatching
            while (interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (!iface.isUp || iface.isLoopback) continue
                val addrs = iface.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val ip = addr.hostAddress ?: continue
                        val label = when {
                            iface.name.startsWith("wlan") -> "WLAN"
                            iface.name.startsWith("ap") || iface.name.startsWith("softap") -> "Hotspot"
                            iface.name.startsWith("tun") || iface.name.startsWith("wg") -> "VPN"
                            else -> iface.name
                        }
                        result.add(label to ip)
                    }
                }
            }
        }
        return result.distinctBy { it.second }
    }

    fun getPrimaryLocalIp(): String? {
        val all = getLocalIpv4Addresses()
        return all.firstOrNull { it.first == "WLAN" }?.second
            ?: all.firstOrNull { it.first == "Hotspot" }?.second
            ?: all.firstOrNull { it.first == "VPN" }?.second
            ?: all.firstOrNull()?.second
    }
}
