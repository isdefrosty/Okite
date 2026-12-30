package com.okite.wake.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.okite.wake.data.WolDevice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface

object WolSender {

    private val MAC_CLEAN_REGEX = Regex("[:\\-.\\s]")
    private val HEX_12_REGEX = Regex("^[0-9A-Fa-f]{12}$")
    private val IPV4_REGEX = Regex(
        "^((25[0-5]|2[0-4]\\d|1\\d{2}|[1-9]?\\d)\\.){3}(25[0-5]|2[0-4]\\d|1\\d{2}|[1-9]?\\d)$"
    )
    private val HOSTNAME_REGEX = Regex("^[a-zA-Z0-9][a-zA-Z0-9.\\-]{0,252}$")

    private const val BURST_COUNT = 3
    private const val BURST_DELAY_MS = 50L
    private const val GLOBAL_BROADCAST = "255.255.255.255"

    fun isValidMac(mac: String): Boolean {
        val cleaned = mac.replace(MAC_CLEAN_REGEX, "")
        return HEX_12_REGEX.matches(cleaned)
    }

    fun normalizeMac(mac: String): String {
        val cleaned = mac.replace(MAC_CLEAN_REGEX, "").uppercase()
        if (cleaned.length != 12) return mac.trim().uppercase()
        return cleaned.chunked(2).joinToString(":")
    }

    fun isValidIpOrHost(value: String): Boolean {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) return false
        return IPV4_REGEX.matches(trimmed) || HOSTNAME_REGEX.matches(trimmed)
    }

    suspend fun sendMagicPacket(
        context: Context,
        device: WolDevice
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val macBytes = try {
            parseMacBytes(device.macAddress)
        } catch (e: Exception) {
            return@withContext Result.failure(e)
        }

        val magicPacket = ByteArray(6 + 16 * macBytes.size)
        for (i in 0 until 6) {
            magicPacket[i] = 0xFF.toByte()
        }
        for (i in 6 until magicPacket.size step macBytes.size) {
            System.arraycopy(macBytes, 0, magicPacket, i, macBytes.size)
        }

        val targets = buildTargetAddresses(device.ipAddress)
        val port = device.port.coerceIn(1, 65535)
        val wifiNetwork = findWifiNetwork(context)

        var anySuccess = false
        var lastError: Exception? = null
        var lastTarget = ""

        try {
            DatagramSocket().use { socket ->
                socket.broadcast = true
                wifiNetwork?.let { network ->
                    runCatching { network.bindSocket(socket) }
                }

                repeat(BURST_COUNT) { attempt ->
                    for (host in targets) {
                        try {
                            lastTarget = host
                            val address = InetAddress.getByName(host)
                            val packet = DatagramPacket(magicPacket, magicPacket.size, address, port)
                            socket.send(packet)
                            anySuccess = true
                        } catch (e: Exception) {
                            lastError = e
                        }
                    }
                    if (attempt < BURST_COUNT - 1) {
                        delay(BURST_DELAY_MS)
                    }
                }
            }
        } catch (e: Exception) {
            lastError = e
        }

        if (anySuccess) {
            Result.success(Unit)
        } else {
            val detail = lastError?.localizedMessage ?: "Failed to send magic packet"
            Result.failure(IllegalStateException("[$lastTarget] $detail", lastError))
        }
    }

    @Suppress("DEPRECATION")
    private fun findWifiNetwork(context: Context): Network? {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return null

        val active = cm.activeNetwork
        if (active != null &&
            cm.getNetworkCapabilities(active)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        ) {
            return active
        }

        return cm.allNetworks.firstOrNull { network ->
            cm.getNetworkCapabilities(network)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        }
    }

    private fun buildTargetAddresses(rawIp: String): List<String> {
        val trimmed = rawIp.trim()
        val targets = linkedSetOf<String>()

        if (trimmed.isNotEmpty()) {
            targets.add(trimmed)
        }

        // Если введён обычный IPv4 (например 192.168.3.2), добавляем broadcast /24 подсети
        if (IPV4_REGEX.matches(trimmed)) {
            val parts = trimmed.split(".")
            if (parts.size == 4 && parts[3] != "255") {
                targets.add("${parts[0]}.${parts[1]}.${parts[2]}.255")
            }
        }

        // Добавляем реальный broadcast из активных Wi-Fi / LAN интерфейсов телефона
        targets.addAll(getLocalBroadcastAddresses())

        // Дублируем на общий broadcast
        targets.add(GLOBAL_BROADCAST)
        return targets.toList()
    }

    private fun getLocalBroadcastAddresses(): List<String> = runCatching {
        buildList {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return@buildList
            for (iface in interfaces) {
                if (!iface.isUp || iface.isLoopback) continue
                for (addr in iface.interfaceAddresses) {
                    val broadcast = addr.broadcast ?: continue
                    if (addr.address is Inet4Address) {
                        broadcast.hostAddress?.let { add(it) }
                    }
                }
            }
        }
    }.getOrDefault(emptyList())

    private fun parseMacBytes(mac: String): ByteArray {
        val cleaned = mac.replace(MAC_CLEAN_REGEX, "")
        require(HEX_12_REGEX.matches(cleaned)) { "Invalid MAC address: $mac" }
        return ByteArray(6) { index ->
            cleaned.substring(index * 2, index * 2 + 2).toInt(16).toByte()
        }
    }
}