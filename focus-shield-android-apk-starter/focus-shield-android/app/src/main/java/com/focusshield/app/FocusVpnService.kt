package com.focusshield.app

import android.content.Intent
import android.net.VpnService
import android.os.ParcelFileDescriptor
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Local DNS-intercepting VpnService starter.
 * Routes only DNS traffic (port 53) through the tunnel to drop blocked domains
 * system-wide across Chrome, Brave, Samsung Internet, and incognito tabs.
 */
class FocusVpnService : VpnService() {

    private var vpnInterface: ParcelFileDescriptor? = null
    private val running = AtomicBoolean(false)
    private var workerThread: Thread? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopVpn()
            stopSelf()
            return START_NOT_STICKY
        }
        startVpn()
        return START_STICKY
    }

    private fun startVpn() {
        if (running.get()) return
        val builder = Builder()
            .setSession("Focus Shield")
            .addAddress("10.0.0.2", 32)
            .addDnsServer("1.1.1.1")
            .addRoute("1.1.1.1", 32)

        vpnInterface = builder.establish() ?: return
        running.set(true)
        ShieldPrefs.setActive(this, true)

        workerThread = Thread {
            val fd = vpnInterface ?: return@Thread
            val input = FileInputStream(fd.fileDescriptor)
            val output = FileOutputStream(fd.fileDescriptor)
            val buffer = ByteBuffer.allocate(32767)

            while (running.get()) {
                try {
                    val length = input.read(buffer.array())
                    if (length > 0) {
                        buffer.limit(length)
                        val packet = buffer.array().copyOf(length)
                        val domain = extractDnsDomain(packet)
                        if (domain != null && isDomainBlocked(domain)) {
                            // Drop DNS request for blocked domain (no response sent)
                        } else {
                            // Starter skeleton: forward/handle allowed DNS packet here
                            // For production, use a lightweight UDP forwarder with protect(socket)
                            output.write(packet)
                        }
                        buffer.clear()
                    }
                } catch (_: Exception) {
                    break
                }
            }
        }.apply { start() }
    }

    private fun isDomainBlocked(queryDomain: String): Boolean {
        val clean = queryDomain.lowercase().trimEnd('.')
        val list = ShieldPrefs.getBlockedDomains(this)
        return list.any { blocked ->
            clean == blocked || clean.endsWith(".$blocked")
        }
    }

    private fun extractDnsDomain(packet: ByteArray): String? {
        // Minimal IPv4 + UDP header check (20 + 8 = 28 bytes)
        if (packet.size < 40) return null
        val version = (packet[0].toInt() shr 4) and 0x0F
        if (version != 4) return null
        val ipHeaderLen = (packet[0].toInt() and 0x0F) * 4
        val protocol = packet[9].toInt() and 0xFF
        if (protocol != 17) return null // UDP only
        val dstPort = ((packet[ipHeaderLen + 2].toInt() and 0xFF) shl 8) or
            (packet[ipHeaderLen + 3].toInt() and 0xFF)
        if (dstPort != 53) return null

        var idx = ipHeaderLen + 8 + 12 // UDP header + DNS header
        val labels = mutableListOf<String>()
        while (idx < packet.size) {
            val len = packet[idx].toInt() and 0xFF
            if (len == 0) break
            if (idx + 1 + len > packet.size) return null
            labels.add(String(packet, idx + 1, len))
            idx += 1 + len
        }
        return if (labels.isEmpty()) null else labels.joinToString(".")
    }

    private fun stopVpn() {
        running.set(false)
        ShieldPrefs.setActive(this, false)
        workerThread?.interrupt()
        try {
            vpnInterface?.close()
        } catch (_: Exception) {
        }
        vpnInterface = null
    }

    override fun onDestroy() {
        stopVpn()
        super.onDestroy()
    }

    companion object {
        const val ACTION_STOP = "com.focusshield.app.STOP_VPN"
    }
}
