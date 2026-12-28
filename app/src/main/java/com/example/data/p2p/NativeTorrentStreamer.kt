package com.example.data.p2p

import android.content.Context
import android.util.Log
import com.example.data.model.P2pBufferState
import com.example.data.model.P2pPhase
import com.example.data.model.ResolvedStream
import com.frostwire.jlibtorrent.AlertListener
import com.frostwire.jlibtorrent.Priority
import com.frostwire.jlibtorrent.SessionHandle
import com.frostwire.jlibtorrent.SessionManager
import com.frostwire.jlibtorrent.SessionParams
import com.frostwire.jlibtorrent.SettingsPack
import com.frostwire.jlibtorrent.TorrentFlags
import com.frostwire.jlibtorrent.TorrentHandle
import com.frostwire.jlibtorrent.TorrentInfo
import com.frostwire.jlibtorrent.alerts.AddTorrentAlert
import com.frostwire.jlibtorrent.alerts.Alert
import com.frostwire.jlibtorrent.alerts.AlertType
import com.frostwire.jlibtorrent.alerts.MetadataFailedAlert
import com.frostwire.jlibtorrent.alerts.MetadataReceivedAlert
import com.frostwire.jlibtorrent.alerts.TorrentErrorAlert
import fi.iki.elonen.NanoHTTPD
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.RandomAccessFile
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

/**
 * Self-contained native P2P sequential streamer powered by jlibtorrent + NanoHTTPD.
 * Serves the active torrent video file at http://127.0.0.1:8899/video with full
 * HTTP Range (206 Partial Content) support for ExoPlayer seeking.
 */
class NativeTorrentStreamer(context: Context) {

    private val appContext = context.applicationContext
    val cacheRoot = File(appContext.cacheDir, TORRENT_CACHE_DIR_NAME)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = MutableStateFlow(P2pBufferState())
    val state: StateFlow<P2pBufferState> = _state.asStateFlow()

    private val sessionLock = Any()
    private val stateLock = Any()

    @Volatile
    private var persistentSession: SessionManager? = null

    @Volatile
    private var activeHandle: TorrentHandle? = null

    @Volatile
    private var activeTorrentInfo: TorrentInfo? = null

    @Volatile
    private var activeSessionDir: File? = null

    @Volatile
    private var selectedFileIndex: Int = -1

    @Volatile
    private var selectedFile: File? = null

    @Volatile
    private var selectedFileSize: Long = 0L

    @Volatile
    private var selectedFileOffsetInTorrent: Long = 0L

    @Volatile
    private var pieceLength: Long = 0L

    @Volatile
    private var firstPieceIndex: Int = 0

    @Volatile
    private var lastPieceIndex: Int = 0

    @Volatile
    private var totalPiecesCount: Int = 0

    @Volatile
    private var httpServer: LocalVideoServer? = null

    @Volatile
    private var pendingFileIdx: Int? = null

    private var monitorJob: Job? = null
    private val generation = AtomicLong(0L)
    private val isRunning = AtomicBoolean(false)

    private val alertListener = object : AlertListener {
        override fun types(): IntArray = intArrayOf(
            AlertType.ADD_TORRENT.swig(),
            AlertType.METADATA_RECEIVED.swig(),
            AlertType.METADATA_FAILED.swig(),
            AlertType.TORRENT_ERROR.swig(),
        )

        override fun alert(alert: Alert<*>) {
            val alertGen = generation.get()
            if (!isRunning.get()) return
            try {
                when (alert.type()) {
                    AlertType.ADD_TORRENT -> {
                        val addAlert = alert as? AddTorrentAlert ?: return
                        if (addAlert.error().isError) {
                            reportFatalError(
                                expectedGen = alertGen,
                                msg = "Falha ao adicionar torrent: ${addAlert.error().message()}",
                            )
                            return
                        }
                        val handle = addAlert.handle()
                        if (!handle.isValid) return
                        synchronized(stateLock) {
                            if (!isRunning.get() || generation.get() != alertGen) return
                            activeHandle = handle
                        }
                        runCatching { handle.setFlags(TorrentFlags.SEQUENTIAL_DOWNLOAD) }
                        val hasMeta = runCatching { handle.status().hasMetadata() }.getOrDefault(false)
                        if (hasMeta) {
                            runCatching { handle.torrentFile() }.getOrNull()?.let { info ->
                                configureSelectedFile(handle, info, pendingFileIdx, alertGen)
                            }
                        } else if (isRunning.get() && generation.get() == alertGen) {
                            _state.value = _state.value.copy(
                                phase = P2pPhase.FETCHING_METADATA,
                            )
                        }
                        runCatching { handle.resume() }
                    }
                    AlertType.METADATA_RECEIVED -> {
                        val metaAlert = alert as? MetadataReceivedAlert ?: return
                        val handle = metaAlert.handle()
                        if (!handle.isValid) return
                        synchronized(stateLock) {
                            if (!isRunning.get() || generation.get() != alertGen) return
                            activeHandle = handle
                        }
                        runCatching { handle.torrentFile() }.getOrNull()?.let { info ->
                            configureSelectedFile(handle, info, pendingFileIdx, alertGen)
                        }
                    }
                    AlertType.METADATA_FAILED -> {
                        val failedAlert = alert as? MetadataFailedAlert ?: return
                        val msg = runCatching { failedAlert.error?.message() }.getOrNull().orEmpty()
                        Log.w(TAG, "Metadata failed alert: $msg")
                    }
                    AlertType.TORRENT_ERROR -> {
                        val errAlert = alert as? TorrentErrorAlert ?: return
                        val errMsg = runCatching { errAlert.error()?.message() }.getOrNull().orEmpty()
                        if (errMsg.isNotBlank()) {
                            Log.w(TAG, "Torrent error alert: $errMsg (${runCatching { errAlert.filename() }.getOrNull()})")
                            reportFatalError(
                                expectedGen = alertGen,
                                msg = "Erro no stream P2P: $errMsg",
                            )
                        }
                    }
                    else -> Unit
                }
            } catch (t: Throwable) {
                Log.w(TAG, "Error handling torrent alert", t)
            }
        }
    }

    private fun reportFatalError(expectedGen: Long, msg: String) {
        if (!isRunning.get() || generation.get() != expectedGen) return
        isRunning.set(false)
        monitorJob?.cancel()
        monitorJob = null
        _state.value = P2pBufferState(
            phase = P2pPhase.ERROR,
            errorMessage = msg,
        )
    }

    private fun ensureSessionStarted(): SessionManager {
        synchronized(sessionLock) {
            persistentSession?.let { existing ->
                if (runCatching { existing.isRunning }.getOrDefault(false)) {
                    return existing
                }
            }
            val pack = SettingsPack().apply {
                setEnableDht(true)
                setEnableLsd(true)
                connectionsLimit(90)
                activeDownloads(4)
                activeLimit(8)
                maxQueuedDiskBytes(4 * 1024 * 1024)
                alertQueueSize(2000)
            }
            val sessionParams = SessionParams(pack).apply {
                // POSIX Disk I/O prevents mmap SIGBUS & 32-bit/low-RAM OOM crashes on Android/TV Box
                setPosixDiskIO()
            }
            val session = SessionManager(false)
            session.addListener(alertListener)
            session.start(sessionParams)
            persistentSession = session
            return session
        }
    }

    private fun removeAllExistingTorrents(session: SessionManager) {
        runCatching {
            val handles = session.torrentHandles
            if (handles != null) {
                for (h in handles) {
                    runCatching {
                        if (h != null && h.isValid) {
                            session.remove(h, SessionHandle.DELETE_FILES)
                        }
                    }
                }
            }
        }
    }

    fun startStream(stream: ResolvedStream, mediaTitle: String) {
        stopAndClear()

        val magnet = stream.buildMagnetUri(
            mediaTitle = mediaTitle,
            extraTrackers = DEFAULT_PUBLIC_TRACKERS,
        )
        if (magnet.isNullOrBlank()) {
            _state.value = P2pBufferState(
                phase = P2pPhase.ERROR,
                errorMessage = "Link Magnet / infoHash inválido.",
            )
            return
        }

        val myGen = generation.incrementAndGet()
        val sessionDir = File(cacheRoot, "s_$myGen")
        synchronized(stateLock) {
            pendingFileIdx = stream.fileIdx
            activeSessionDir = sessionDir
        }
        isRunning.set(true)
        _state.value = P2pBufferState(
            phase = P2pPhase.CONNECTING,
            progressPercent = 0,
        )

        monitorJob = scope.launch {
            try {
                if (!isActive || !isRunning.get() || generation.get() != myGen) return@launch

                runCatching {
                    if (!cacheRoot.exists()) cacheRoot.mkdirs()
                    // Clean up stale directories from older generations
                    cacheRoot.listFiles()?.forEach { child ->
                        if (child.name != sessionDir.name) {
                            if (child.isDirectory) child.deleteRecursively() else child.delete()
                        }
                    }
                    if (!sessionDir.exists()) sessionDir.mkdirs()
                }

                val session = ensureSessionStarted()
                if (!isActive || !isRunning.get() || generation.get() != myGen) return@launch

                synchronized(sessionLock) {
                    removeAllExistingTorrents(session)
                }

                val server = startLocalServer()
                synchronized(stateLock) {
                    if (!isRunning.get() || generation.get() != myGen) {
                        runCatching { server.stop() }
                        return@launch
                    }
                    httpServer = server
                }

                synchronized(sessionLock) {
                    if (!isRunning.get() || generation.get() != myGen) return@launch
                    // SessionManager.download validates magnet, populates fallback name, and applies sequential flag safely
                    session.download(magnet, sessionDir, TorrentFlags.SEQUENTIAL_DOWNLOAD)
                }

                var streamReadyUrl: String? = null
                val startTimeMs = System.currentTimeMillis()
                while (isActive && isRunning.get() && generation.get() == myGen) {
                    val handle = activeHandle ?: findFallbackHandle(session)
                    if (handle == null || !handle.isValid) {
                        if (System.currentTimeMillis() - startTimeMs > MAGNET_ADD_TIMEOUT_MS) {
                            reportFatalError(
                                expectedGen = myGen,
                                msg = "Não foi possível iniciar o link Magnet / Torrent.",
                            )
                            return@launch
                        }
                        delay(350L)
                        continue
                    }

                    val status = runCatching { handle.status() }.getOrNull()
                    if (status == null) {
                        delay(350L)
                        continue
                    }

                    val downloadRate = runCatching { status.downloadPayloadRate().toLong().coerceAtLeast(0L) }.getOrDefault(0L)
                    val peers = runCatching { status.numPeers().coerceAtLeast(0) }.getOrDefault(0)
                    val seeds = runCatching { status.numSeeds().coerceAtLeast(0) }.getOrDefault(0)
                    val hasMeta = runCatching { status.hasMetadata() }.getOrDefault(false)

                    if (!hasMeta) {
                        _state.value = _state.value.copy(
                            phase = P2pPhase.FETCHING_METADATA,
                            downloadRateBytesPerSec = downloadRate,
                            connectedPeers = peers,
                            totalSeeds = seeds,
                        )
                        delay(400L)
                        continue
                    }

                    val info = activeTorrentInfo ?: runCatching { handle.torrentFile() }.getOrNull()?.also { ti ->
                        configureSelectedFile(handle, ti, pendingFileIdx, myGen)
                    }
                    if (info == null || selectedFileIndex < 0 || selectedFileSize <= 0L) {
                        delay(350L)
                        continue
                    }

                    val targetBytes = computeInitialBufferTargetBytes(selectedFileSize)
                    val contiguousStartBytes = computeContiguousStartBytes(handle)
                    val downloadedBytes = computeFileDownloadedBytes(handle)
                    val pct = if (targetBytes > 0L) {
                        ((contiguousStartBytes.toDouble() / targetBytes.toDouble()) * 100.0)
                            .roundToIntSafe()
                            .coerceIn(0, 100)
                    } else 0

                    val fileOnDisk = selectedFile
                    val hasEnoughBuffer = contiguousStartBytes >= targetBytes ||
                        downloadedBytes >= selectedFileSize
                    val canServe = fileOnDisk != null && fileOnDisk.exists() && hasEnoughBuffer

                    if (streamReadyUrl == null && canServe) {
                        val port = httpServer?.listeningPort ?: STREAM_PORT
                        streamReadyUrl = "http://127.0.0.1:$port$STREAM_PATH"
                    }

                    if (!isRunning.get() || generation.get() != myGen) break

                    _state.value = P2pBufferState(
                        phase = if (streamReadyUrl != null) P2pPhase.READY else P2pPhase.BUFFERING,
                        progressPercent = if (streamReadyUrl != null) 100 else pct,
                        downloadRateBytesPerSec = downloadRate,
                        connectedPeers = peers,
                        totalSeeds = seeds,
                        fileName = fileOnDisk?.name,
                        fileSizeBytes = selectedFileSize,
                        downloadedFileBytes = downloadedBytes,
                        streamUrl = streamReadyUrl,
                    )
                    delay(450L)
                }
            } catch (e: UnsatisfiedLinkError) {
                Log.e(TAG, "jlibtorrent native library unavailable for ABI", e)
                reportFatalError(
                    expectedGen = myGen,
                    msg = "Motor P2P nativo indisponível nesta arquitetura (${android.os.Build.SUPPORTED_ABIS.joinToString()}).",
                )
            } catch (t: Throwable) {
                if (isRunning.get() && generation.get() == myGen) {
                    Log.e(TAG, "Native P2P streaming failed", t)
                    reportFatalError(
                        expectedGen = myGen,
                        msg = t.message ?: "Falha ao iniciar streaming P2P interno.",
                    )
                }
            }
        }
    }

    private fun findFallbackHandle(session: SessionManager): TorrentHandle? {
        return runCatching {
            val h = session.torrentHandles?.firstOrNull { it != null && it.isValid }
            if (h != null) {
                activeHandle = h
            }
            h
        }.getOrNull()
    }

    fun stopAndClear() {
        isRunning.set(false)
        generation.incrementAndGet()
        monitorJob?.cancel()
        monitorJob = null

        val serverToStop: LocalVideoServer?
        val handleToRemove: TorrentHandle?
        val dirToClean: File?

        synchronized(stateLock) {
            pendingFileIdx = null
            serverToStop = httpServer
            handleToRemove = activeHandle
            dirToClean = activeSessionDir
            httpServer = null
            activeHandle = null
            activeTorrentInfo = null
            activeSessionDir = null
            selectedFile = null
            selectedFileIndex = -1
            selectedFileSize = 0L
            selectedFileOffsetInTorrent = 0L
            pieceLength = 0L
            firstPieceIndex = 0
            lastPieceIndex = 0
            totalPiecesCount = 0
        }

        _state.value = P2pBufferState(phase = P2pPhase.IDLE)

        scope.launch {
            runCatching { serverToStop?.stop() }
            synchronized(sessionLock) {
                val session = persistentSession
                if (session != null) {
                    if (handleToRemove != null && runCatching { handleToRemove.isValid }.getOrDefault(false)) {
                        runCatching { session.remove(handleToRemove, SessionHandle.DELETE_FILES) }
                    } else {
                        removeAllExistingTorrents(session)
                    }
                }
            }
            runCatching {
                if (dirToClean != null && dirToClean.exists() && dirToClean != activeSessionDir) {
                    dirToClean.deleteRecursively()
                }
            }
        }
    }

    private fun startLocalServer(): LocalVideoServer {
        return try {
            LocalVideoServer(STREAM_PORT, this).also {
                it.start(NanoHTTPD.SOCKET_READ_TIMEOUT, false)
            }
        } catch (e: IOException) {
            Log.w(TAG, "Port $STREAM_PORT busy, falling back to ephemeral port", e)
            LocalVideoServer(0, this).also {
                it.start(NanoHTTPD.SOCKET_READ_TIMEOUT, false)
            }
        }
    }

    private fun configureSelectedFile(
        handle: TorrentHandle,
        info: TorrentInfo,
        requestedIdx: Int?,
        expectedGen: Long,
    ) {
        synchronized(stateLock) {
            if (!isRunning.get() || generation.get() != expectedGen) return
            if (activeTorrentInfo != null && selectedFileIndex >= 0) return

            val baseDir = activeSessionDir ?: cacheRoot
            val files = runCatching { info.files() }.getOrNull() ?: return
            val numFiles = runCatching { files.numFiles() }.getOrDefault(0)
            val numPieces = runCatching { info.numPieces() }.getOrDefault(0)
            if (numFiles <= 0 || numPieces <= 0) return

            val chosenIdx = when {
                requestedIdx != null && requestedIdx in 0 until numFiles -> requestedIdx
                else -> {
                    var bestVideoIdx = -1
                    var bestVideoSize = -1L
                    var largestIdx = 0
                    var largestSize = -1L
                    for (i in 0 until numFiles) {
                        val path = files.filePath(i).lowercase()
                        val size = files.fileSize(i)
                        if (size > largestSize) {
                            largestSize = size
                            largestIdx = i
                        }
                        if (VIDEO_EXTENSIONS.any { path.endsWith(it) } && size > bestVideoSize) {
                            bestVideoSize = size
                            bestVideoIdx = i
                        }
                    }
                    if (bestVideoIdx >= 0) bestVideoIdx else largestIdx
                }
            }

            if (chosenIdx !in 0 until numFiles) return

            // Download ONLY the chosen video file with TOP priority
            val priorities = Array(numFiles) { idx ->
                if (idx == chosenIdx) Priority.SEVEN else Priority.IGNORE
            }
            runCatching { handle.prioritizeFiles(priorities) }
            runCatching { handle.setFlags(TorrentFlags.SEQUENTIAL_DOWNLOAD) }

            val pLen = info.pieceLength().toLong().coerceAtLeast(1L)
            val fileOffset = files.fileOffset(chosenIdx).coerceAtLeast(0L)
            val fileSize = files.fileSize(chosenIdx).coerceAtLeast(0L)
            val relPath = files.filePath(chosenIdx)
            val lastInfoPiece = (numPieces - 1).coerceAtLeast(0)
            val firstPiece = (fileOffset / pLen).toInt().coerceIn(0, lastInfoPiece)
            val lastByteOffset = (fileOffset + fileSize - 1L).coerceAtLeast(fileOffset)
            val lastPiece = (lastByteOffset / pLen).toInt().coerceIn(firstPiece, lastInfoPiece)

            // Prioritize first ~8 MB (header & start frames) + last ~4 MB (MP4 moov / MKV cues)
            val headPieces = max(4, min(lastPiece - firstPiece + 1, ceil((8.0 * MB) / pLen).toInt()))
            val tailPieces = max(2, min(lastPiece - firstPiece + 1, ceil((4.0 * MB) / pLen).toInt()))

            for (p in firstPiece until (firstPiece + headPieces).coerceAtMost(lastPiece + 1)) {
                runCatching {
                    handle.piecePriority(p, Priority.SEVEN)
                    handle.setPieceDeadline(p, (p - firstPiece) * 200)
                }
            }
            for (p in (lastPiece - tailPieces + 1).coerceAtLeast(firstPiece)..lastPiece) {
                runCatching {
                    handle.piecePriority(p, Priority.SEVEN)
                    handle.setPieceDeadline(p, 450)
                }
            }

            activeTorrentInfo = info
            selectedFileIndex = chosenIdx
            selectedFileSize = fileSize
            selectedFileOffsetInTorrent = fileOffset
            pieceLength = pLen
            firstPieceIndex = firstPiece
            lastPieceIndex = lastPiece
            totalPiecesCount = numPieces
            selectedFile = File(baseDir, relPath)

            _state.value = _state.value.copy(
                phase = P2pPhase.BUFFERING,
                fileName = File(relPath).name,
                fileSizeBytes = fileSize,
            )
        }
    }

    private fun computeInitialBufferTargetBytes(fileSize: Long): Long {
        if (fileSize <= 0L) return 1L
        val target = (fileSize * 0.015).toLong().coerceIn(3L * MB, 10L * MB)
        return min(fileSize, target)
    }

    /**
     * Checks contiguous starting pieces using handle.havePiece(p) directly rather than
     * status().pieces(), because status() uses STATUS_FLAGS_ZERO with an empty bitfield
     * that triggers a native C++ assertion crash in jlibtorrent 2.x.
     */
    private fun computeContiguousStartBytes(handle: TorrentHandle): Long {
        val pLen = pieceLength
        val totalPieces = totalPiecesCount
        val fSize = selectedFileSize
        if (!handle.isValid || pLen <= 0L || fSize <= 0L || totalPieces <= 0) return 0L
        val startPiece = firstPieceIndex.coerceIn(0, totalPieces - 1)
        val endPiece = lastPieceIndex.coerceIn(startPiece, totalPieces - 1)
        val maxPiecesToCheck = min(endPiece - startPiece + 1, 64)
        var contiguousBytes = 0L
        val offsetWithinFirstPiece = selectedFileOffsetInTorrent % pLen
        for (i in 0 until maxPiecesToCheck) {
            val p = startPiece + i
            val hasPiece = runCatching { handle.havePiece(p) }.getOrDefault(false)
            if (!hasPiece) break
            val availableInPiece = if (p == startPiece) {
                pLen - offsetWithinFirstPiece
            } else {
                pLen
            }
            contiguousBytes += availableInPiece
            if (contiguousBytes >= fSize) return fSize
        }
        return contiguousBytes.coerceAtMost(fSize)
    }

    private fun computeFileDownloadedBytes(handle: TorrentHandle): Long {
        val idx = selectedFileIndex
        if (idx < 0 || !handle.isValid) return 0L
        return runCatching {
            val progress = handle.fileProgress()
            if (idx in progress.indices) progress[idx] else 0L
        }.getOrDefault(0L)
    }

    internal fun ensureOffsetPrioritized(fileByteOffset: Long) {
        val handle = activeHandle ?: return
        val pLen = pieceLength
        val totalPieces = totalPiecesCount
        if (!handle.isValid || pLen <= 0L || totalPieces <= 0) return
        val torrentOffset = selectedFileOffsetInTorrent + fileByteOffset.coerceAtLeast(0L)
        val startPiece = (torrentOffset / pLen).toInt().coerceIn(firstPieceIndex, min(lastPieceIndex, totalPieces - 1))
        val lookahead = 10
        for (i in 0 until lookahead) {
            val p = startPiece + i
            if (p > lastPieceIndex || p >= totalPieces) break
            runCatching {
                handle.piecePriority(p, Priority.SEVEN)
                handle.setPieceDeadline(p, i * 180)
            }
        }
    }

    internal fun isOffsetReady(fileByteOffset: Long): Boolean {
        val handle = activeHandle ?: return false
        val pLen = pieceLength
        val totalPieces = totalPiecesCount
        if (!handle.isValid || pLen <= 0L || totalPieces <= 0) return false
        val torrentOffset = selectedFileOffsetInTorrent + fileByteOffset.coerceAtLeast(0L)
        val pieceIdx = (torrentOffset / pLen).toInt().coerceIn(firstPieceIndex, min(lastPieceIndex, totalPieces - 1))
        return runCatching { handle.havePiece(pieceIdx) }.getOrDefault(false)
    }

    internal fun snapshotCurrentFile(): Triple<File, Long, String>? {
        val file = selectedFile ?: return null
        val size = selectedFileSize
        if (size <= 0L) return null
        val mime = when (file.extension.lowercase()) {
            "mp4", "m4v" -> "video/mp4"
            "mkv" -> "video/x-matroska"
            "webm" -> "video/webm"
            "avi" -> "video/x-msvideo"
            "mov" -> "video/quicktime"
            "ts" -> "video/mp2t"
            else -> "video/mp4"
        }
        return Triple(file, size, mime)
    }

    internal fun isSessionActive(): Boolean = isRunning.get()

    private fun Double.roundToIntSafe(): Int = kotlin.math.round(this).toInt()

    data class ByteRangeResult(
        val start: Long,
        val end: Long,
        val isPartial: Boolean,
        val isSatisfiable: Boolean,
    )

    private class LocalVideoServer(
        port: Int,
        private val streamer: NativeTorrentStreamer,
    ) : NanoHTTPD("127.0.0.1", port) {

        override fun serve(session: IHTTPSession): Response {
            val uri = session.uri
            if (uri != STREAM_PATH) {
                return newFixedLengthResponse(Response.Status.NOT_FOUND, MIME_PLAINTEXT, "Not found")
            }
            val (file, fileSize, mimeType) = streamer.snapshotCurrentFile()
                ?: return newFixedLengthResponse(
                    Response.Status.SERVICE_UNAVAILABLE,
                    MIME_PLAINTEXT,
                    "Video stream not ready",
                )

            val rangeHeader = session.headers["range"] ?: session.headers["Range"]
            val parsed = parseByteRange(rangeHeader, fileSize)
            if (!parsed.isSatisfiable) {
                return newFixedLengthResponse(
                    Response.Status.RANGE_NOT_SATISFIABLE,
                    MIME_PLAINTEXT,
                    "",
                ).apply {
                    addHeader("Content-Range", "bytes */$fileSize")
                    addHeader("Accept-Ranges", "bytes")
                }
            }

            val start = parsed.start
            val end = parsed.end
            val isPartial = parsed.isPartial
            val contentLength = (end - start + 1L).coerceAtLeast(0L)

            // Re-prioritize requested byte range immediately for smooth seeking (+/-10s, skip intro)
            streamer.ensureOffsetPrioritized(start)

            val status = if (isPartial) Response.Status.PARTIAL_CONTENT else Response.Status.OK
            val response = if (session.method == Method.HEAD) {
                newFixedLengthResponse(status, mimeType, "")
            } else {
                val inputStream = TorrentStreamingInputStream(
                    file = file,
                    startOffset = start,
                    totalToRead = contentLength,
                    streamer = streamer,
                )
                newFixedLengthResponse(status, mimeType, inputStream, contentLength)
            }

            response.addHeader("Accept-Ranges", "bytes")
            response.addHeader("Content-Length", contentLength.toString())
            if (isPartial) {
                response.addHeader("Content-Range", "bytes $start-$end/$fileSize")
            }
            response.addHeader("Connection", "keep-alive")
            return response
        }
    }

    private class TorrentStreamingInputStream(
        private val file: File,
        startOffset: Long,
        private val totalToRead: Long,
        private val streamer: NativeTorrentStreamer,
    ) : InputStream() {

        private var raf: RandomAccessFile? = null
        private var currentOffset: Long = startOffset
        private var bytesRemaining: Long = totalToRead
        private val singleByte = ByteArray(1)

        override fun read(): Int {
            val read = read(singleByte, 0, 1)
            return if (read == -1) -1 else singleByte[0].toInt() and 0xFF
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            if (len == 0) return 0
            if (bytesRemaining <= 0L || !streamer.isSessionActive()) return -1

            val maxChunk = min(len.toLong(), bytesRemaining).toInt()
            if (!waitForOffset(currentOffset)) return -1

            val access = ensureOpened() ?: return -1
            return try {
                synchronized(access) {
                    access.seek(currentOffset)
                    val n = access.read(b, off, maxChunk)
                    if (n > 0) {
                        currentOffset += n
                        bytesRemaining -= n
                    }
                    n
                }
            } catch (_: IOException) {
                -1
            }
        }

        private fun waitForOffset(offset: Long): Boolean {
            if (streamer.isOffsetReady(offset)) return true
            streamer.ensureOffsetPrioritized(offset)
            val deadlineMs = System.currentTimeMillis() + PIECE_WAIT_TIMEOUT_MS
            while (streamer.isSessionActive() && System.currentTimeMillis() < deadlineMs) {
                if (streamer.isOffsetReady(offset)) return true
                try {
                    Thread.sleep(150L)
                } catch (_: InterruptedException) {
                    return false
                }
            }
            return false
        }

        private fun ensureOpened(): RandomAccessFile? {
            raf?.let { return it }
            val waitUntil = System.currentTimeMillis() + 10_000L
            while (!file.exists() && streamer.isSessionActive() && System.currentTimeMillis() < waitUntil) {
                try {
                    Thread.sleep(150L)
                } catch (_: InterruptedException) {
                    return null
                }
            }
            if (!file.exists()) return null
            return runCatching { RandomAccessFile(file, "r") }
                .getOrNull()
                ?.also { raf = it }
        }

        override fun close() {
            runCatching { raf?.close() }
            raf = null
        }
    }

    companion object {
        private const val TAG = "NativeTorrentStreamer"
        const val TORRENT_CACHE_DIR_NAME = "torrent_stream"
        const val STREAM_PORT = 8899
        const val STREAM_PATH = "/video"
        const val LOCAL_STREAM_URL = "http://127.0.0.1:$STREAM_PORT$STREAM_PATH"
        private const val MB = 1024L * 1024L
        private const val PIECE_WAIT_TIMEOUT_MS = 45_000L
        private const val MAGNET_ADD_TIMEOUT_MS = 12_000L

        private val VIDEO_EXTENSIONS = listOf(".mp4", ".mkv", ".avi", ".webm", ".mov", ".m4v", ".ts")

        val DEFAULT_PUBLIC_TRACKERS = listOf(
            "udp://tracker.opentrackr.org:1337/announce",
            "udp://open.stealth.si:80/announce",
            "udp://tracker.torrent.eu.org:451/announce",
            "udp://exodus.desync.com:6969/announce",
            "udp://tracker.openbittorrent.com:6969/announce",
            "udp://explodie.org:6969/announce",
            "udp://tracker.tiny-vps.com:6969/announce",
            "udp://tracker.internetwarriors.net:1337/announce",
            "udp://tracker.dler.org:6969/announce",
            "udp://movies.zsw.ca:6969/announce",
            "udp://uploads.gamecoast.net:6969/announce",
            "http://tracker.openbittorrent.com:80/announce",
            "http://tracker.gbitt.info:80/announce",
            "wss://tracker.openwebtorrent.com",
            "wss://tracker.btorrent.xyz",
            "wss://tracker.webtorrent.dev",
        )

        fun parseByteRange(rangeHeader: String?, fileSize: Long): ByteRangeResult {
            if (fileSize <= 0L) {
                return ByteRangeResult(0L, 0L, isPartial = false, isSatisfiable = false)
            }
            if (rangeHeader.isNullOrBlank() || !rangeHeader.startsWith("bytes=", ignoreCase = true)) {
                return ByteRangeResult(0L, fileSize - 1L, isPartial = false, isSatisfiable = true)
            }
            val spec = rangeHeader.substring("bytes=".length).substringBefore(',').trim()
            val dashIdx = spec.indexOf('-')
            if (dashIdx < 0) {
                return ByteRangeResult(0L, fileSize - 1L, isPartial = false, isSatisfiable = true)
            }
            val startStr = spec.substring(0, dashIdx).trim()
            val endStr = spec.substring(dashIdx + 1).trim()
            var start = 0L
            var end = fileSize - 1L
            if (startStr.isEmpty() && endStr.isNotEmpty()) {
                val suffixLen = endStr.toLongOrNull() ?: return ByteRangeResult(0L, 0L, true, false)
                start = (fileSize - suffixLen).coerceAtLeast(0L)
                end = fileSize - 1L
            } else {
                start = startStr.toLongOrNull() ?: return ByteRangeResult(0L, 0L, true, false)
                end = if (endStr.isEmpty()) fileSize - 1L else (endStr.toLongOrNull() ?: (fileSize - 1L))
            }
            if (start < 0L || start >= fileSize || end < start) {
                return ByteRangeResult(start, end, isPartial = true, isSatisfiable = false)
            }
            return ByteRangeResult(
                start = start,
                end = end.coerceAtMost(fileSize - 1L),
                isPartial = true,
                isSatisfiable = true,
            )
        }
    }
}
