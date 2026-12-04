package com.example.data

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import com.example.model.DiscoveredSyncPeer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.ConcurrentHashMap

/**
 * Serverless Local Wi-Fi / Hotspot Peer-to-Peer (P2P) Discovery & Bi-Directional Sync Engine.
 *
 * - Zero-PIN automatic local network discovery via UDP subnet broadcast beacons + Android NsdManager (mDNS).
 * - Direct 1-RTT Bi-Directional TCP Socket sync: Peer A sends its vault JSON -> Peer B performs
 *   Smart Timestamp Merge and updates its local database -> Peer B responds with the unified merged vault JSON
 *   so both devices immediately converge to the exact same state without any external server.
 */
class LocalLanP2pSyncNode(
    private val provideLocalSnapshot: () -> LocalVaultNodeSnapshot,
    private val onMergeIncomingPeerVault: (peerDisplayName: String, peerVaultJson: String) -> MergeHandshakeOutcome,
    private val onPeersChanged: (List<DiscoveredSyncPeer>) -> Unit,
    private val onServerStateChanged: (isRunning: Boolean, localIp: String, tcpPort: Int) -> Unit,
    private val onAutoSyncCandidateFound: (DiscoveredSyncPeer) -> Unit
) {
    data class LocalVaultNodeSnapshot(
        val deviceId: String,
        val deviceName: String,
        val recordsCount: Int,
        val drugsCount: Int,
        val symptomsDxCount: Int,
        val vaultRevisionEpochMs: Long,
        val fullVaultJson: String
    )

    data class MergeHandshakeOutcome(
        val unifiedVaultJson: String,
        val summaryText: String
    )

    companion object {
        const val DEFAULT_TCP_PORT = 43821
        const val UDP_DISCOVERY_PORT = 43822
        private const val BEACON_MAGIC = "MEDGLASS_RX_P2P_V1"
        private const val NSD_SERVICE_TYPE = "_medglassrx._tcp."
        private const val MAX_PAYLOAD_BYTES = 18 * 1024 * 1024 // 18 MB max safety cap

        fun detectLocalIpv4Address(): String {
            runCatching {
                val interfaces = NetworkInterface.getNetworkInterfaces() ?: return "127.0.0.1"
                val candidates = mutableListOf<Pair<Int, String>>()
                while (interfaces.hasMoreElements()) {
                    val nif = interfaces.nextElement()
                    if (!nif.isUp || nif.isLoopback) continue
                    val name = nif.name.lowercase()
                    val priority = when {
                        name.startsWith("wlan") || name.startsWith("ap") || name.startsWith("swlan") -> 1
                        name.startsWith("eth") || name.startsWith("rndis") -> 2
                        else -> 3
                    }
                    val addrs = nif.inetAddresses
                    while (addrs.hasMoreElements()) {
                        val addr = addrs.nextElement()
                        if (addr is Inet4Address && !addr.isLoopbackAddress) {
                            val ip = addr.hostAddress ?: continue
                            if (!ip.startsWith("169.254.")) {
                                candidates.add(priority to ip)
                            }
                        }
                    }
                }
                candidates.minByOrNull { it.first }?.second?.let { return it }
            }
            return "127.0.0.1"
        }

        fun detectBroadcastAddresses(): List<InetAddress> {
            val result = mutableListOf<InetAddress>()
            runCatching {
                val interfaces = NetworkInterface.getNetworkInterfaces()
                if (interfaces != null) {
                    while (interfaces.hasMoreElements()) {
                        val nif = interfaces.nextElement()
                        if (!nif.isUp || nif.isLoopback) continue
                        for (ia in nif.interfaceAddresses) {
                            val bcast = ia.broadcast
                            if (bcast != null) {
                                result.add(bcast)
                            }
                        }
                    }
                }
                result.add(InetAddress.getByName("255.255.255.255"))
            }
            return result.distinct()
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val discoveredPeersMap = ConcurrentHashMap<String, DiscoveredSyncPeer>()

    @Volatile
    private var isRunning = false

    @Volatile
    private var activeTcpPort = DEFAULT_TCP_PORT

    private var tcpServerSocket: ServerSocket? = null
    private var udpSocket: DatagramSocket? = null
    private var tcpServerJob: Job? = null
    private var udpListenerJob: Job? = null
    private var udpBeaconJob: Job? = null

    private var nsdManager: NsdManager? = null
    private var nsdRegistrationListener: NsdManager.RegistrationListener? = null
    private var nsdDiscoveryListener: NsdManager.DiscoveryListener? = null

    fun start(context: Context?) {
        if (isRunning) {
            broadcastImmediatePresenceBeacon()
            return
        }
        isRunning = true

        // 1. Start TCP Bi-Directional Sync ServerSocket
        tcpServerJob = scope.launch {
            val server = openAvailableServerSocket()
            tcpServerSocket = server
            activeTcpPort = server?.localPort ?: DEFAULT_TCP_PORT
            val ip = detectLocalIpv4Address()
            onServerStateChanged(server != null, ip, activeTcpPort)

            if (server == null) {
                isRunning = false
                return@launch
            }

            while (isActive && isRunning && !server.isClosed) {
                val client = runCatching { server.accept() }.getOrNull() ?: continue
                launch {
                    handleIncomingPeerSocket(client)
                }
            }
        }

        // 2. Start UDP Discovery Listener
        udpListenerJob = scope.launch {
            val sock = runCatching {
                DatagramSocket(null).apply {
                    reuseAddress = true
                    broadcast = true
                    bind(InetSocketAddress(UDP_DISCOVERY_PORT))
                }
            }.getOrNull()
            udpSocket = sock
            if (sock == null) return@launch

            val buffer = ByteArray(4096)
            while (isActive && isRunning && !sock.isClosed) {
                val packet = DatagramPacket(buffer, buffer.size)
                val ok = runCatching { sock.receive(packet) }.isSuccess
                if (!ok) continue
                val senderIp = packet.address?.hostAddress ?: continue
                val payloadStr = String(packet.data, 0, packet.length, Charsets.UTF_8)
                handleIncomingBeaconJson(senderIp, payloadStr)
            }
        }

        // 3. Start Periodic UDP Broadcast Presence Beacon
        udpBeaconJob = scope.launch {
            delay(350)
            while (isActive && isRunning) {
                sendUdpPresenceBroadcast()
                pruneStalePeers()
                val ip = detectLocalIpv4Address()
                onServerStateChanged(true, ip, activeTcpPort)
                delay(3800)
            }
        }

        // 4. Register & Discover via Android NsdManager (mDNS fallback for APs filtering UDP broadcast)
        if (context != null) {
            startNsdServiceAndDiscovery(context)
        }
    }

    fun stop() {
        isRunning = false
        stopNsd()
        runCatching { tcpServerSocket?.close() }
        runCatching { udpSocket?.close() }
        tcpServerJob?.cancel()
        udpListenerJob?.cancel()
        udpBeaconJob?.cancel()
        tcpServerSocket = null
        udpSocket = null
        onServerStateChanged(false, detectLocalIpv4Address(), activeTcpPort)
    }

    fun broadcastImmediatePresenceBeacon() {
        scope.launch {
            sendUdpPresenceBroadcast()
        }
    }

    /**
     * Connects to a peer at [peerIp]:[peerPort] and performs a 1-RTT Bi-Directional Smart Timestamp Merge:
     * 1. Sends our local vault JSON + device metadata to the peer.
     * 2. Peer merges our vault into its local vault and returns the unified merged vault JSON.
     * 3. We merge the returned unified vault JSON into our local vault so both devices are 100% identical.
     */
    suspend fun syncWithPeerAddress(
        peerIp: String,
        peerPort: Int = DEFAULT_TCP_PORT,
        peerDisplayName: String = peerIp
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanIp = peerIp.trim()
            require(cleanIp.isNotEmpty()) { "Peer IP address is empty" }

            val snapshot = provideLocalSnapshot()
            Socket().use { socket ->
                socket.connect(InetSocketAddress(cleanIp, peerPort), 4500)
                socket.soTimeout = 10000

                val out = DataOutputStream(socket.getOutputStream())
                val input = DataInputStream(socket.getInputStream())

                val requestObj = JSONObject().apply {
                    put("protocol", BEACON_MAGIC)
                    put("deviceId", snapshot.deviceId)
                    put("deviceName", snapshot.deviceName)
                    put("tcpPort", activeTcpPort)
                    put("vaultJson", snapshot.fullVaultJson)
                }
                val requestBytes = requestObj.toString().toByteArray(Charsets.UTF_8)
                out.writeInt(requestBytes.size)
                out.write(requestBytes)
                out.flush()

                val responseLength = input.readInt()
                require(responseLength in 2..MAX_PAYLOAD_BYTES) {
                    "Invalid response size from peer ($responseLength bytes)"
                }
                val responseBytes = ByteArray(responseLength)
                input.readFully(responseBytes)

                val responseObj = JSONObject(String(responseBytes, Charsets.UTF_8))
                val remoteDeviceName = responseObj.optString("deviceName", peerDisplayName).ifBlank { peerDisplayName }
                val unifiedVaultJson = responseObj.optString("unifiedVaultJson")
                require(unifiedVaultJson.isNotBlank()) { "Peer returned an empty vault payload" }

                val localOutcome = onMergeIncomingPeerVault(remoteDeviceName, unifiedVaultJson)
                "Synced with $remoteDeviceName ($cleanIp): ${localOutcome.summaryText}"
            }
        }
    }

    private fun handleIncomingPeerSocket(socket: Socket) {
        runCatching {
            socket.use { client ->
                client.soTimeout = 10000
                val remoteIp = client.inetAddress?.hostAddress ?: "Peer"
                val input = DataInputStream(client.getInputStream())
                val out = DataOutputStream(client.getOutputStream())

                val incomingLength = input.readInt()
                if (incomingLength !in 2..MAX_PAYLOAD_BYTES) return

                val incomingBytes = ByteArray(incomingLength)
                input.readFully(incomingBytes)
                val reqObj = JSONObject(String(incomingBytes, Charsets.UTF_8))

                val peerId = reqObj.optString("deviceId", remoteIp)
                val peerName = reqObj.optString("deviceName", "Peer-$remoteIp")
                val peerPort = reqObj.optInt("tcpPort", DEFAULT_TCP_PORT)
                val peerVaultJson = reqObj.optString("vaultJson")

                if (peerVaultJson.isNotBlank()) {
                    val outcome = onMergeIncomingPeerVault(peerName, peerVaultJson)
                    val localSnap = provideLocalSnapshot()

                    // Update discovered peer record
                    val peerEntry = DiscoveredSyncPeer(
                        deviceId = peerId,
                        deviceName = peerName,
                        ipAddress = remoteIp,
                        tcpPort = peerPort,
                        recordsCount = localSnap.recordsCount,
                        drugsCount = localSnap.drugsCount,
                        symptomsDxCount = localSnap.symptomsDxCount,
                        vaultRevisionEpochMs = localSnap.vaultRevisionEpochMs,
                        lastSeenEpochMs = System.currentTimeMillis()
                    )
                    discoveredPeersMap[peerId] = peerEntry
                    publishDiscoveredPeers()

                    val respObj = JSONObject().apply {
                        put("protocol", BEACON_MAGIC)
                        put("deviceId", localSnap.deviceId)
                        put("deviceName", localSnap.deviceName)
                        put("unifiedVaultJson", outcome.unifiedVaultJson)
                        put("mergeSummary", outcome.summaryText)
                    }
                    val respBytes = respObj.toString().toByteArray(Charsets.UTF_8)
                    out.writeInt(respBytes.size)
                    out.write(respBytes)
                    out.flush()
                }
            }
        }
    }

    private fun sendUdpPresenceBroadcast() {
        runCatching {
            val snap = provideLocalSnapshot()
            val beaconJson = JSONObject().apply {
                put("magic", BEACON_MAGIC)
                put("deviceId", snap.deviceId)
                put("deviceName", snap.deviceName)
                put("tcpPort", activeTcpPort)
                put("recordsCount", snap.recordsCount)
                put("drugsCount", snap.drugsCount)
                put("symptomsDxCount", snap.symptomsDxCount)
                put("vaultRevisionEpochMs", snap.vaultRevisionEpochMs)
            }.toString()

            val data = beaconJson.toByteArray(Charsets.UTF_8)
            val targets = detectBroadcastAddresses()
            DatagramSocket().use { sender ->
                sender.broadcast = true
                for (target in targets) {
                    runCatching {
                        val packet = DatagramPacket(data, data.size, target, UDP_DISCOVERY_PORT)
                        sender.send(packet)
                    }
                }
            }
        }
    }

    private fun handleIncomingBeaconJson(senderIp: String, rawJson: String) {
        runCatching {
            if (!rawJson.trim().startsWith("{")) return
            val obj = JSONObject(rawJson)
            if (obj.optString("magic") != BEACON_MAGIC) return

            val localSnap = provideLocalSnapshot()
            val peerId = obj.optString("deviceId")
            if (peerId.isBlank() || peerId == localSnap.deviceId) return

            val peerName = obj.optString("deviceName", "MedGlass-$senderIp")
            val peerPort = obj.optInt("tcpPort", DEFAULT_TCP_PORT)
            val recordsCount = obj.optInt("recordsCount", 0)
            val drugsCount = obj.optInt("drugsCount", 0)
            val symptomsDxCount = obj.optInt("symptomsDxCount", 0)
            val revisionEpoch = obj.optLong("vaultRevisionEpochMs", 0L)

            val previous = discoveredPeersMap[peerId]
            val peer = DiscoveredSyncPeer(
                deviceId = peerId,
                deviceName = peerName,
                ipAddress = senderIp,
                tcpPort = peerPort,
                recordsCount = recordsCount,
                drugsCount = drugsCount,
                symptomsDxCount = symptomsDxCount,
                vaultRevisionEpochMs = revisionEpoch,
                lastSeenEpochMs = System.currentTimeMillis()
            )
            discoveredPeersMap[peerId] = peer
            publishDiscoveredPeers()

            // If this is a newly seen peer or its revision epoch changed, notify auto-sync listener
            if (previous == null || previous.vaultRevisionEpochMs != revisionEpoch) {
                onAutoSyncCandidateFound(peer)
            }
        }
    }

    private fun pruneStalePeers() {
        val cutoff = System.currentTimeMillis() - 25_000L
        val removed = discoveredPeersMap.entries.removeIf { it.value.lastSeenEpochMs < cutoff }
        if (removed) {
            publishDiscoveredPeers()
        }
    }

    private fun publishDiscoveredPeers() {
        val sorted = discoveredPeersMap.values.sortedByDescending { it.lastSeenEpochMs }
        onPeersChanged(sorted)
    }

    private fun openAvailableServerSocket(): ServerSocket? {
        val candidatePorts = listOf(DEFAULT_TCP_PORT, 43823, 43825, 0)
        for (port in candidatePorts) {
            val socket = runCatching {
                ServerSocket().apply {
                    reuseAddress = true
                    bind(InetSocketAddress(port))
                }
            }.getOrNull()
            if (socket != null) return socket
        }
        return null
    }

    private fun startNsdServiceAndDiscovery(context: Context) {
        runCatching {
            val manager = context.getSystemService(Context.NSD_SERVICE) as? NsdManager ?: return
            nsdManager = manager
            val snap = provideLocalSnapshot()

            val serviceInfo = NsdServiceInfo().apply {
                serviceName = "MedGlassRx_${snap.deviceId.takeLast(4)}"
                serviceType = NSD_SERVICE_TYPE
                port = activeTcpPort
            }

            val regListener = object : NsdManager.RegistrationListener {
                override fun onServiceRegistered(info: NsdServiceInfo?) {}
                override fun onRegistrationFailed(info: NsdServiceInfo?, errorCode: Int) {}
                override fun onServiceUnregistered(info: NsdServiceInfo?) {}
                override fun onUnregistrationFailed(info: NsdServiceInfo?, errorCode: Int) {}
            }
            nsdRegistrationListener = regListener
            runCatching {
                manager.registerService(serviceInfo, NsdManager.PROTOCOL_DNS_SD, regListener)
            }

            val discListener = object : NsdManager.DiscoveryListener {
                override fun onDiscoveryStarted(regType: String?) {}
                override fun onServiceFound(service: NsdServiceInfo?) {
                    val s = service ?: return
                    if (!s.serviceName.startsWith("MedGlassRx_")) return
                    if (s.serviceName.endsWith(snap.deviceId.takeLast(4))) return
                    @Suppress("DEPRECATION")
                    runCatching {
                        manager.resolveService(s, object : NsdManager.ResolveListener {
                            override fun onResolveFailed(serviceInfo: NsdServiceInfo?, errorCode: Int) {}
                            override fun onServiceResolved(resolvedInfo: NsdServiceInfo?) {
                                val r = resolvedInfo ?: return
                                val hostIp = r.host?.hostAddress ?: return
                                if (hostIp == "127.0.0.1" || hostIp == detectLocalIpv4Address()) return
                                val peerId = r.serviceName
                                val existing = discoveredPeersMap[peerId]
                                val peer = DiscoveredSyncPeer(
                                    deviceId = peerId,
                                    deviceName = r.serviceName.replace("_", "-"),
                                    ipAddress = hostIp,
                                    tcpPort = r.port.takeIf { it > 0 } ?: DEFAULT_TCP_PORT,
                                    recordsCount = existing?.recordsCount ?: 0,
                                    drugsCount = existing?.drugsCount ?: 0,
                                    symptomsDxCount = existing?.symptomsDxCount ?: 0,
                                    vaultRevisionEpochMs = existing?.vaultRevisionEpochMs ?: System.currentTimeMillis(),
                                    lastSeenEpochMs = System.currentTimeMillis()
                                )
                                discoveredPeersMap[peerId] = peer
                                publishDiscoveredPeers()
                                if (existing == null) {
                                    onAutoSyncCandidateFound(peer)
                                }
                            }
                        })
                    }
                }
                override fun onServiceLost(service: NsdServiceInfo?) {}
                override fun onDiscoveryStopped(serviceType: String?) {}
                override fun onStartDiscoveryFailed(serviceType: String?, errorCode: Int) {}
                override fun onStopDiscoveryFailed(serviceType: String?, errorCode: Int) {}
            }
            nsdDiscoveryListener = discListener
            runCatching {
                manager.discoverServices(NSD_SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, discListener)
            }
        }
    }

    private fun stopNsd() {
        val manager = nsdManager ?: return
        nsdRegistrationListener?.let { runCatching { manager.unregisterService(it) } }
        nsdDiscoveryListener?.let { runCatching { manager.stopServiceDiscovery(it) } }
        nsdRegistrationListener = null
        nsdDiscoveryListener = null
    }
}
