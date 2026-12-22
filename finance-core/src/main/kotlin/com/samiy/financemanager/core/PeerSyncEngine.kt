package com.samiy.financemanager.core

import kotlinx.serialization.Serializable
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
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
import java.net.SocketTimeoutException
import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import java.util.Base64
import java.util.concurrent.atomic.AtomicBoolean

@Serializable
data class PeerSyncBundle(
    val deviceId: SafeString = "",
    val deviceName: SafeString = "",
    val googleAccountEmail: SafeString = "",
    val pinCredential: PinCredential? = null,
    val lastSheetSyncAtMs: SafeLong = 0L,
    val dbRevision: SafeString = "",
    val workspaceResetAtMs: SafeLong = 0L,
    val lastCompactedAtMs: SafeLong = 0L,
    val flushedSyncIds: List<SafeString> = emptyList(),
    val pendingState: PendingSyncState = PendingSyncState(),
    val databaseJson: SafeString = ""
)

@Serializable
data class PeerDiscoveryInfo(
    val deviceId: SafeString = "",
    val deviceName: SafeString = "",
    val hostIp: SafeString = "",
    val port: SafeInt = PeerSyncProtocol.DEFAULT_TCP_PORT,
    val hasPin: SafeBool = false
)

data class PeerSyncMergeResult(
    val mergedPendingState: PendingSyncState,
    val incomingNewPendingState: PendingSyncState,
    val localOnlyPendingState: PendingSyncState,
    val resolvedPin: PinCredential?,
    val mergedFlushedIds: List<String>,
    val shouldAdoptPeerBaseDb: Boolean,
    val resolvedLastSheetSyncAtMs: Long,
    val resolvedDbRevision: String,
    val resolvedWorkspaceResetAtMs: Long = 0L,
    val resolvedLastCompactedAtMs: Long = 0L
)

/**
 * Pure-JVM encrypted LAN Peer-to-Peer sync protocol & discovery engine shared
 * across Windows and Android so both platforms sync queued changes, local snapshots,
 * and the shared PIN without updating Google Sheets.
 */
object PeerSyncProtocol {
    const val DEFAULT_TCP_PORT = 45890
    const val DEFAULT_UDP_PORT = 45891
    const val DISCOVER_QUERY = "FINMNGR_DISCOVER_V1"
    private const val MAGIC = "FMP2P1"
    private const val MAX_FRAME_BYTES = 16 * 1024 * 1024
    private val rng = SecureRandom()

    @Serializable
    private data class WireHandshakeReq(
        val mode: SafeString = "PAIR", // "PAIR" or "KEY"
        val senderDeviceId: SafeString = "",
        val saltBase64: SafeString = "",
        val encryptedBundleBase64: SafeString = "",
        val offeredSharedKeyBase64: SafeString = ""
    )

    @Serializable
    private data class WireHandshakeResp(
        val status: SafeString = "ok",
        val message: SafeString = "",
        val encryptedBundleBase64: SafeString = "",
        val assignedSharedKeyBase64: SafeString = ""
    )

    fun mergeBundles(
        local: PeerSyncBundle,
        remote: PeerSyncBundle
    ): PeerSyncMergeResult {
        if (remote.workspaceResetAtMs > local.workspaceResetAtMs) {
            val emptyFlushed = remote.flushedSyncIds.distinct().takeLast(250)
            return PeerSyncMergeResult(
                mergedPendingState = remote.pendingState,
                incomingNewPendingState = remote.pendingState,
                localOnlyPendingState = PendingSyncState(),
                resolvedPin = AppPinSecurity.resolveNewer(local.pinCredential, remote.pinCredential),
                mergedFlushedIds = emptyFlushed,
                shouldAdoptPeerBaseDb = true,
                resolvedLastSheetSyncAtMs = remote.lastSheetSyncAtMs,
                resolvedDbRevision = remote.dbRevision,
                resolvedWorkspaceResetAtMs = remote.workspaceResetAtMs,
                resolvedLastCompactedAtMs = remote.lastCompactedAtMs
            )
        }
        if (local.workspaceResetAtMs > remote.workspaceResetAtMs) {
            return PeerSyncMergeResult(
                mergedPendingState = local.pendingState,
                incomingNewPendingState = PendingSyncState(),
                localOnlyPendingState = local.pendingState,
                resolvedPin = AppPinSecurity.resolveNewer(local.pinCredential, remote.pinCredential),
                mergedFlushedIds = local.flushedSyncIds.distinct().takeLast(250),
                shouldAdoptPeerBaseDb = false,
                resolvedLastSheetSyncAtMs = local.lastSheetSyncAtMs,
                resolvedDbRevision = local.dbRevision,
                resolvedWorkspaceResetAtMs = local.workspaceResetAtMs,
                resolvedLastCompactedAtMs = local.lastCompactedAtMs
            )
        }

        val combinedFlushed = LinkedHashSet<String>(local.flushedSyncIds.size + remote.flushedSyncIds.size).apply {
            addAll(local.flushedSyncIds)
            addAll(remote.flushedSyncIds)
        }

        val localTxIds = local.pendingState.dirtyTransactions.map { SyncProtocol.transactionItemId(it) }.toHashSet()
        val localTombIds = local.pendingState.tombstones.map { SyncProtocol.tombstoneItemId(it) }.toHashSet()
        val localActIds = local.pendingState.rawActions.map { SyncProtocol.rawActionItemId(it) }.toHashSet()

        // Merge tombstones first (deduped and excluding anything whose flush token was already flushed to Sheet)
        val tombMap = LinkedHashMap<String, SyncTombstone>()
        for (t in local.pendingState.tombstones) {
            val tid = SyncProtocol.tombstoneItemId(t)
            val token = SyncProtocol.tombstoneFlushToken(t)
            if (!combinedFlushed.contains(token)) tombMap[tid] = t
        }
        val incomingTombs = mutableListOf<SyncTombstone>()
        for (t in remote.pendingState.tombstones) {
            val tid = SyncProtocol.tombstoneItemId(t)
            val token = SyncProtocol.tombstoneFlushToken(t)
            if (!combinedFlushed.contains(token)) {
                val existed = tombMap.containsKey(tid)
                tombMap[tid] = t
                if (!existed && !localTombIds.contains(tid)) {
                    incomingTombs.add(t)
                }
            }
        }
        val tombTxSyncIds = tombMap.values
            .filter { !it.entityType.equals("goal", true) && SyncProtocol.isValidSyncId(it.syncId) }
            .map { it.syncId.trim() }
            .toHashSet()

        // Merge dirtyTransactions keyed by transactionItemId, keeping newer syncUpdatedAt
        val txMap = LinkedHashMap<String, Pair<String, String>>() // id -> (rawJson, syncUpdatedAt)
        fun acceptTx(raw: String, isRemote: Boolean) {
            val id = SyncProtocol.transactionItemId(raw)
            val token = SyncProtocol.txFlushToken(raw)
            if (combinedFlushed.contains(token)) return
            val obj = FinanceCoreJson.parseObjectOrNull(raw)
            val syncId = FinanceCoreJson.str(obj, "syncId").trim()
            if (syncId.isNotEmpty() && tombTxSyncIds.contains(syncId)) return
            val updatedAt = FinanceCoreJson.str(obj, "syncUpdatedAt")
            val existing = txMap[id]
            if (existing == null || updatedAt > existing.second) {
                txMap[id] = raw to updatedAt
            } else if (isRemote && !localTxIds.contains(id)) {
                txMap[id] = raw to updatedAt
            }
        }
        local.pendingState.dirtyTransactions.forEach { acceptTx(it, isRemote = false) }
        val incomingTxs = mutableListOf<String>()
        remote.pendingState.dirtyTransactions.forEach { raw ->
            val id = SyncProtocol.transactionItemId(raw)
            val token = SyncProtocol.txFlushToken(raw)
            val prev = txMap[id]
            acceptTx(raw, isRemote = true)
            val after = txMap[id]
            if (!combinedFlushed.contains(token) && after != null && !localTxIds.contains(id) && prev?.first != after.first) {
                incomingTxs.add(raw)
            } else if (!combinedFlushed.contains(token) && after != null && prev != null && prev.first != after.first && after.first == raw) {
                incomingTxs.add(raw)
            }
        }

        // Merge rawActions
        val actMap = LinkedHashMap<String, String>()
        local.pendingState.rawActions.forEach { raw ->
            val aid = SyncProtocol.rawActionItemId(raw)
            val token = SyncProtocol.rawActionFlushToken(raw)
            if (!combinedFlushed.contains(token)) actMap[aid] = raw
        }
        val incomingActs = mutableListOf<String>()
        remote.pendingState.rawActions.forEach { raw ->
            val aid = SyncProtocol.rawActionItemId(raw)
            val token = SyncProtocol.rawActionFlushToken(raw)
            if (!combinedFlushed.contains(token) && !actMap.containsKey(aid)) {
                actMap[aid] = raw
                if (!localActIds.contains(aid)) incomingActs.add(raw)
            }
        }

        val remoteTxIds = remote.pendingState.dirtyTransactions.map { SyncProtocol.transactionItemId(it) }.toHashSet()
        val remoteTombIds = remote.pendingState.tombstones.map { SyncProtocol.tombstoneItemId(it) }.toHashSet()
        val remoteActIds = remote.pendingState.rawActions.map { SyncProtocol.rawActionItemId(it) }.toHashSet()

        val mergedPending = PendingSyncState(
            dirtyTransactions = txMap.values.map { it.first }.toMutableList(),
            tombstones = tombMap.values.toMutableList(),
            rawActions = actMap.values.toMutableList()
        )
        val incomingNew = PendingSyncState(
            dirtyTransactions = incomingTxs,
            tombstones = incomingTombs,
            rawActions = incomingActs
        )
        val localOnly = PendingSyncState(
            dirtyTransactions = mergedPending.dirtyTransactions.filter { !remoteTxIds.contains(SyncProtocol.transactionItemId(it)) }.toMutableList(),
            tombstones = mergedPending.tombstones.filter { !remoteTombIds.contains(SyncProtocol.tombstoneItemId(it)) }.toMutableList(),
            rawActions = mergedPending.rawActions.filter { !remoteActIds.contains(SyncProtocol.rawActionItemId(it)) }.toMutableList()
        )

        val adoptRemoteBase = remote.databaseJson.isNotBlank() &&
            (remote.lastSheetSyncAtMs > local.lastSheetSyncAtMs ||
                remote.lastCompactedAtMs > local.lastCompactedAtMs)

        val resolvedSheetSyncMs = maxOf(local.lastSheetSyncAtMs, remote.lastSheetSyncAtMs)
        val resolvedCompactedMs = maxOf(local.lastCompactedAtMs, remote.lastCompactedAtMs)
        val resolvedRev = if (adoptRemoteBase && remote.dbRevision.isNotBlank()) {
            remote.dbRevision
        } else {
            local.dbRevision.ifBlank { remote.dbRevision }
        }

        return PeerSyncMergeResult(
            mergedPendingState = mergedPending,
            incomingNewPendingState = incomingNew,
            localOnlyPendingState = localOnly,
            resolvedPin = AppPinSecurity.resolveNewer(local.pinCredential, remote.pinCredential),
            mergedFlushedIds = combinedFlushed.toList().takeLast(250),
            shouldAdoptPeerBaseDb = adoptRemoteBase,
            resolvedLastSheetSyncAtMs = resolvedSheetSyncMs,
            resolvedDbRevision = resolvedRev,
            resolvedWorkspaceResetAtMs = maxOf(local.workspaceResetAtMs, remote.workspaceResetAtMs),
            resolvedLastCompactedAtMs = resolvedCompactedMs
        )
    }

    fun getLocalLanAddresses(): List<String> {
        val out = mutableListOf<String>()
        try {
            val ifaces = NetworkInterface.getNetworkInterfaces()
            if (ifaces != null) {
                while (ifaces.hasMoreElements()) {
                    val iface = ifaces.nextElement()
                    if (!iface.isUp || iface.isLoopback || iface.isVirtual) continue
                    val addrs = iface.inetAddresses
                    while (addrs.hasMoreElements()) {
                        val addr = addrs.nextElement()
                        if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                            addr.hostAddress?.let { out.add(it) }
                        }
                    }
                }
            }
        } catch (_: Exception) {}
        return out.distinct()
    }

    fun discoverPeers(timeoutMs: Int = 1100, udpPort: Int = DEFAULT_UDP_PORT): List<PeerDiscoveryInfo> {
        val found = LinkedHashMap<String, PeerDiscoveryInfo>()
        try {
            DatagramSocket().use { sock ->
                sock.broadcast = true
                sock.soTimeout = 350
                val payload = DISCOVER_QUERY.toByteArray(StandardCharsets.UTF_8)
                val targets = linkedSetOf("255.255.255.255")
                getLocalLanAddresses().forEach { ip ->
                    val parts = ip.split('.')
                    if (parts.size == 4) targets.add("${parts[0]}.${parts[1]}.${parts[2]}.255")
                }
                targets.forEach { target ->
                    try {
                        val pkt = DatagramPacket(payload, payload.size, InetAddress.getByName(target), udpPort)
                        sock.send(pkt)
                    } catch (_: Exception) {}
                }
                val deadline = System.currentTimeMillis() + timeoutMs
                val buf = ByteArray(4096)
                while (System.currentTimeMillis() < deadline) {
                    val resp = DatagramPacket(buf, buf.size)
                    try {
                        sock.receive(resp)
                        val text = String(resp.data, 0, resp.length, StandardCharsets.UTF_8)
                        val info = FinanceCoreJson.decodeOrNull<PeerDiscoveryInfo>(text)
                        if (info != null && info.deviceId.isNotBlank()) {
                            val resolvedIp = info.hostIp.ifBlank { resp.address.hostAddress.orEmpty() }
                            found[info.deviceId] = info.copy(hostIp = resolvedIp)
                        }
                    } catch (_: SocketTimeoutException) {
                        break
                    }
                }
            }
        } catch (_: Exception) {}
        return found.values.toList()
    }

    data class ClientSyncOutcome(
        val remoteBundle: PeerSyncBundle,
        val assignedSharedKeyBase64: String?
    )

    fun syncWithPeer(
        hostIp: String,
        port: Int,
        localBundle: PeerSyncBundle,
        pairingCode: String?,
        storedSharedKeyBase64: String?,
        timeoutMs: Int = 15_000
    ): ClientSyncOutcome {
        val useStoredKey = !storedSharedKeyBase64.isNullOrBlank() && pairingCode.isNullOrBlank()
        val salt = ByteArray(16).also { rng.nextBytes(it) }
        val keyBytes: ByteArray = if (useStoredKey) {
            Base64.getDecoder().decode(storedSharedKeyBase64.trim())
        } else {
            val code = pairingCode?.trim().orEmpty()
            require(code.isNotEmpty()) { "Enter the pairing code shown on the peer device" }
            AppPinSecurity.derivePairingKey(code, salt)
        }
        val plainBytes = FinanceCoreJson.encode(localBundle).toByteArray(StandardCharsets.UTF_8)
        val encrypted = AppPinSecurity.encryptAesGcm(keyBytes, plainBytes)

        val req = WireHandshakeReq(
            mode = if (useStoredKey) "KEY" else "PAIR",
            senderDeviceId = localBundle.deviceId,
            saltBase64 = Base64.getEncoder().encodeToString(salt),
            encryptedBundleBase64 = Base64.getEncoder().encodeToString(encrypted)
        )

        Socket().use { sock ->
            sock.connect(InetSocketAddress(hostIp.trim(), port), timeoutMs)
            sock.soTimeout = timeoutMs
            val out = DataOutputStream(BufferedOutputStream(sock.getOutputStream()))
            val inp = DataInputStream(BufferedInputStream(sock.getInputStream()))
            writeFrame(out, FinanceCoreJson.encode(req).toByteArray(StandardCharsets.UTF_8))
            val respBytes = readFrame(inp)
            val resp = FinanceCoreJson.decodeOrNull<WireHandshakeResp>(
                String(respBytes, StandardCharsets.UTF_8)
            ) ?: throw IllegalStateException("Invalid peer response")
            if (!resp.status.equals("ok", true)) {
                throw IllegalStateException(resp.message.ifBlank { "Peer rejected sync" })
            }
            val respCipher = Base64.getDecoder().decode(resp.encryptedBundleBase64)
            val respPlain = AppPinSecurity.decryptAesGcm(keyBytes, respCipher)
                ?: throw IllegalStateException("Failed to decrypt peer response (check pairing code)")
            val remoteBundle = FinanceCoreJson.decodeOrNull<PeerSyncBundle>(
                String(respPlain, StandardCharsets.UTF_8)
            ) ?: throw IllegalStateException("Corrupt peer bundle")
            val newKey = resp.assignedSharedKeyBase64.takeIf { it.isNotBlank() }
            return ClientSyncOutcome(remoteBundle, newKey)
        }
    }

    internal fun writeFrame(out: DataOutputStream, payload: ByteArray) {
        val header = MAGIC.toByteArray(StandardCharsets.US_ASCII)
        out.write(header)
        out.writeInt(payload.size)
        out.write(payload)
        out.flush()
    }

    internal fun readFrame(inp: DataInputStream): ByteArray {
        val hdr = ByteArray(MAGIC.length)
        inp.readFully(hdr)
        if (String(hdr, StandardCharsets.US_ASCII) != MAGIC) {
            throw IllegalStateException("Invalid peer protocol header")
        }
        val len = inp.readInt()
        if (len <= 0 || len > MAX_FRAME_BYTES) {
            throw IllegalStateException("Invalid frame size: $len")
        }
        val buf = ByteArray(len)
        inp.readFully(buf)
        return buf
    }

    /**
     * Background TCP + UDP peer server runnable on both Windows and Android.
     */
    class HostServer(
        private val preferredPort: Int = DEFAULT_TCP_PORT,
        private val udpPort: Int = DEFAULT_UDP_PORT,
        private val pairingCodeProvider: () -> String,
        private val lookupPeerKey: (deviceId: String) -> String?,
        private val savePeerKey: (deviceId: String, keyBase64: String) -> Unit,
        private val onBundleExchange: (remote: PeerSyncBundle) -> PeerSyncBundle
    ) {
        private val running = AtomicBoolean(false)
        private var serverSocket: ServerSocket? = null
        private var udpSocket: DatagramSocket? = null
        var boundPort: Int = preferredPort
            private set

        fun start() {
            if (!running.compareAndSet(false, true)) return
            val tcp = runCatching { ServerSocket(preferredPort) }.getOrElse { ServerSocket(0) }
            serverSocket = tcp
            boundPort = tcp.localPort

            Thread({
                while (running.get()) {
                    try {
                        val client = tcp.accept()
                        Thread({ handleClient(client) }, "FinMngr-PeerConn").apply { isDaemon = true }.start()
                    } catch (_: Exception) {
                        if (!running.get()) break
                    }
                }
            }, "FinMngr-PeerTcp").apply { isDaemon = true }.start()

            try {
                val udp = DatagramSocket(udpPort)
                udp.broadcast = true
                udpSocket = udp
                Thread({
                    val buf = ByteArray(1024)
                    while (running.get()) {
                        try {
                            val pkt = DatagramPacket(buf, buf.size)
                            udp.receive(pkt)
                            val msg = String(pkt.data, 0, pkt.length, StandardCharsets.UTF_8).trim()
                            if (msg == DISCOVER_QUERY) {
                                val localSnapshot = onBundleExchangePreview()
                                val info = PeerDiscoveryInfo(
                                    deviceId = localSnapshot.deviceId,
                                    deviceName = localSnapshot.deviceName,
                                    hostIp = getLocalLanAddresses().firstOrNull().orEmpty(),
                                    port = boundPort,
                                    hasPin = localSnapshot.pinCredential?.isConfigured == true
                                )
                                val reply = FinanceCoreJson.encode(info).toByteArray(StandardCharsets.UTF_8)
                                udp.send(DatagramPacket(reply, reply.size, pkt.address, pkt.port))
                            }
                        } catch (_: Exception) {
                            if (!running.get()) break
                        }
                    }
                }, "FinMngr-PeerUdp").apply { isDaemon = true }.start()
            } catch (_: Exception) {}
        }

        private var previewProvider: (() -> PeerSyncBundle)? = null

        fun setPreviewProvider(provider: () -> PeerSyncBundle) {
            previewProvider = provider
        }

        private fun onBundleExchangePreview(): PeerSyncBundle =
            previewProvider?.invoke() ?: PeerSyncBundle()

        private fun handleClient(client: Socket) {
            val ignored = client.use { sock ->
                sock.soTimeout = 15_000
                val inp = DataInputStream(BufferedInputStream(sock.getInputStream()))
                val out = DataOutputStream(BufferedOutputStream(sock.getOutputStream()))
                try {
                    val reqBytes = readFrame(inp)
                    val req = FinanceCoreJson.decodeOrNull<WireHandshakeReq>(String(reqBytes, StandardCharsets.UTF_8))
                        ?: throw IllegalStateException("Malformed request")
                    val dec = Base64.getDecoder()
                    val cipherBytes = dec.decode(req.encryptedBundleBase64)

                    val keyBytes: ByteArray
                    var assignedKey: String? = null
                    if (req.mode.equals("KEY", true)) {
                        val storedB64 = lookupPeerKey(req.senderDeviceId)
                            ?: throw IllegalStateException("Device not paired yet; use Pairing Code")
                        keyBytes = dec.decode(storedB64)
                    } else {
                        val salt = dec.decode(req.saltBase64)
                        keyBytes = AppPinSecurity.derivePairingKey(pairingCodeProvider(), salt)
                    }

                    val plain = AppPinSecurity.decryptAesGcm(keyBytes, cipherBytes)
                        ?: throw IllegalStateException("Invalid pairing code or encryption key")
                    val remoteBundle = FinanceCoreJson.decodeOrNull<PeerSyncBundle>(String(plain, StandardCharsets.UTF_8))
                        ?: throw IllegalStateException("Invalid peer payload")

                    if (!req.mode.equals("KEY", true) && remoteBundle.deviceId.isNotBlank()) {
                        val newKeyB64 = AppPinSecurity.generateSharedKeyBase64()
                        savePeerKey(remoteBundle.deviceId, newKeyB64)
                        assignedKey = newKeyB64
                    }

                    val replyBundle = onBundleExchange(remoteBundle)
                    val replyCipher = AppPinSecurity.encryptAesGcm(
                        keyBytes,
                        FinanceCoreJson.encode(replyBundle).toByteArray(StandardCharsets.UTF_8)
                    )
                    val resp = WireHandshakeResp(
                        status = "ok",
                        encryptedBundleBase64 = Base64.getEncoder().encodeToString(replyCipher),
                        assignedSharedKeyBase64 = assignedKey.orEmpty()
                    )
                    writeFrame(out, FinanceCoreJson.encode(resp).toByteArray(StandardCharsets.UTF_8))
                } catch (e: Exception) {
                    runCatching {
                        val err = WireHandshakeResp(status = "error", message = e.message ?: "Peer sync failed")
                        writeFrame(out, FinanceCoreJson.encode(err).toByteArray(StandardCharsets.UTF_8))
                    }
                }
            }
        }

        fun stop() {
            running.set(false)
            try { serverSocket?.close() } catch (_: Exception) {}
            try { udpSocket?.close() } catch (_: Exception) {}
            serverSocket = null
            udpSocket = null
        }
    }
}
