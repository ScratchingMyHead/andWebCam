package net.andwebcam

import android.content.Context
import android.util.Base64
import android.util.Log
import com.jcraft.jsch.ChannelSftp
import com.jcraft.jsch.HostKey
import com.jcraft.jsch.UserInfo
import com.jcraft.jsch.HostKeyRepository
import com.jcraft.jsch.JSch
import com.jcraft.jsch.Session
import com.jcraft.jsch.SftpException
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream
import java.io.InterruptedIOException
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Uploads finished recordings and the still that started a motion recording
 * to an SSH server over SFTP.
 *
 * The queue is the local files themselves: every finished video that is not
 * in the uploaded set, plus every still waiting in the private still folder.
 * That survives app restarts without a separate queue file, and a file that
 * was deleted locally simply stops being pending.
 *
 * One worker thread does all the SFTP work. It wakes when a recording ends,
 * a still is captured, or the settings change, and otherwise retries with a
 * growing delay. The camera never waits for it.
 */
class Uploader(private val ctx: Context) {
    companion object {
        private const val TAG = "andWebCam"

        /** Private staging folder for stills that have not reached the server yet. */
        private const val STILL_DIR = "upload-stills"

        /** "zone1-20261206-141502.jpg" or "video-20261206-141502.mp4". */
        private val LOCAL_NAME = Regex("^(video|zone\\d+)-(\\d{8}-\\d{6})\\.(mp4|jpg)$")

        /** The names the app owns on the server; nothing else is ever deleted. */
        private val REMOTE_NAME = Regex("^(\\d{8}-\\d{6})-(video|zone\\d+)\\.(mp4|jpg)$")

        private const val CONNECT_TIMEOUT_MS = 15_000
        private const val IDLE_SCAN_MS = 30_000L
        private const val MAX_WALK_DEPTH = 8
        private const val GB = 1024L * 1024L * 1024L

        /**
         * Nothing is sent below this level. A phone that goes flat at a
         * remote site loses the camera as well as the upload, and the radio
         * is the largest draw that can be given up without losing the picture.
         */
        private const val MIN_BATTERY = 20

        private val BACKOFF_MS = longArrayOf(
            30_000L, 60_000L, 120_000L, 300_000L, 600_000L, 1_800_000L, 3_600_000L,
        )
    }

    private enum class Kind { VIDEO, STILL }

    private class Job(
        val name: String,
        val stamp: String,
        val remoteName: String,
        val size: Long,
        val kind: Kind,
        val open: () -> InputStream?,
        val done: (Boolean) -> Unit,
    )

    private class RemoteFile(val path: String, val name: String, val size: Long, val at: Long)

    private val lock = Object()
    @Volatile private var running = false
    private var thread: Thread? = null

    @Volatile private var current: String? = null
    @Volatile private var lastError: String? = null
    @Volatile private var lastSuccessMs = 0L
    @Volatile private var pendingVideos = 0
    @Volatile private var pendingStills = 0

    private var failures = 0
    private var nextAttempt = 0L

    /** True while the level is too low to spend on the radio. */
    @Volatile private var pausedBattery = false

    /**
     * A killed upload leaves a `.part` behind. They are removed once, when the
     * queue is empty, rather than on a timer: that is exactly when nothing
     * could still be writing one.
     */
    private var partsChecked = false

    /** Start the worker. Safe to call more than once. */
    @Synchronized
    fun start() {
        if (thread?.isAlive == true) return
        running = true
        thread = Thread({
            while (running) {
                try {
                    step()
                } catch (_: InterruptedException) {
                    return@Thread
                } catch (e: Exception) {
                    Log.w(TAG, "uploader: ${e.message}")
                }
            }
        }, "andwebcam-upload").apply { isDaemon = true; start() }
    }

    @Synchronized
    fun stop() {
        running = false
        thread?.interrupt()
        thread = null
    }

    /** Something new to send, or settings to reread: do it now. */
    fun wake() {
        synchronized(lock) {
            nextAttempt = 0
            lock.notifyAll()
        }
    }

    /** Settings changed: forget the backoff so a corrected credential is tried at once. */
    fun settingsChanged() {
        failures = 0
        partsChecked = false
        synchronized(lock) {
            nextAttempt = 0
            lock.notifyAll()
        }
    }

    /** The still that started a motion recording, saved before the video exists. */
    fun addStill(name: String, jpeg: ByteArray) {
        if (!Prefs.uploadEnabled || !Prefs.uploadStills) return
        if (!LOCAL_NAME.matches(name) || !name.endsWith(".jpg")) return
        try {
            val dir = stillDir()
            if (!dir.isDirectory && !dir.mkdirs()) return
            val tmp = java.io.File(dir, "$name.tmp")
            tmp.writeBytes(jpeg)
            val dest = java.io.File(dir, name)
            if (!tmp.renameTo(dest)) {
                dest.writeBytes(jpeg)
                tmp.delete()
            }
            Log.i(TAG, "still ready for upload: $name")
            wake()
        } catch (e: Exception) {
            Log.w(TAG, "cannot save the upload still: ${e.message}")
        }
    }

    /**
     * Drop the still that belongs to [videoName], if it is still waiting. One
     * timestamp names both files, so a video the operator deleted must not
     * leave its still behind to be uploaded as though the event still existed.
     */
    fun discardStill(videoName: String) {
        val base = videoName.removeSuffix(".tmp.mp4").removeSuffix(".mp4")
        val f = java.io.File(stillDir(), "$base.jpg")
        if (f.delete()) {
            Log.i(TAG, "discarded the still for $videoName")
            wake()
        }
    }

    /** Drop every waiting still; the videos they belong to are all going. Returns how many went. */
    fun discardAllStills(): Int {
        val files = stillDir().listFiles() ?: return 0
        var n = 0
        for (f in files) if (f.isFile && f.name.endsWith(".jpg") && f.delete()) n++
        if (n > 0) {
            Log.i(TAG, "discarded $n waiting stills")
            wake()
        }
        return n
    }

    /**
     * Drop stills whose video is not on the phone any more. Run once at
     * startup: a video that is still being recorded has its temporary file
     * there, so its still is never mistaken for an orphan, and nothing that
     * was deleted while the app was down can be left waiting for ever.
     */
    fun discardStillsNotIn(videos: Set<String>) {
        val files = stillDir().listFiles() ?: return
        var n = 0
        for (f in files) {
            if (!f.isFile || !f.name.endsWith(".jpg")) continue
            if (f.name.removeSuffix(".jpg") in videos) continue
            if (f.delete()) n++
        }
        if (n > 0) {
            Log.i(TAG, "discarded $n stills whose video is gone")
            wake()
        }
    }

    /** Whether a finished local video is already on the server. */
    fun isUploaded(name: String, size: Long): Boolean =
        Prefs.uploadedKeys().contains("$name|$size")

    /** Everything the settings page and status banner need, without touching the network. */
    fun statusMap(): Map<String, Any?> = mapOf(
        "enabled" to Prefs.uploadEnabled,
        "host" to Prefs.uploadHost,
        "port" to Prefs.uploadPort,
        "user" to Prefs.uploadUser,
        "auth" to Prefs.uploadAuth,
        "dir" to Prefs.uploadDir,
        "videos" to Prefs.uploadVideos,
        "stills" to Prefs.uploadStills,
        "rateKbps" to Prefs.uploadRateKbps,
        "retainEnabled" to Prefs.uploadRetainEnabled,
        "retainDays" to Prefs.uploadRetainDays,
        "retainGb" to Prefs.uploadRetainGb,
        "subdirYear" to Prefs.uploadSubdirYear,
        "subdirMonth" to Prefs.uploadSubdirMonth,
        "subdirDay" to Prefs.uploadSubdirDay,
        "hasPassword" to Prefs.hasUploadPassword(),
        "hasKey" to Prefs.hasUploadPrivateKey(),
        "hasPassphrase" to Prefs.hasUploadPassphrase(),
        "hostKey" to Prefs.uploadHostKey,
        "pending" to (pendingStills + pendingVideos),
        "pendingStills" to pendingStills,
        "pendingVideos" to pendingVideos,
        "uploading" to current,
        "pausedBattery" to pausedBattery,
        "lastError" to lastError,
        "lastSuccess" to lastSuccessMs,
    )

    // ---- the worker -------------------------------------------------------

    private fun step() {
        val enabled = Prefs.uploadEnabled
        if (!enabled) {
            waitFor(IDLE_SCAN_MS)
            return
        }
        // A flat phone at a remote site is worse than a late video. The radio
        // and the SSH session are the largest draw that can be given up
        // without losing the picture, so nothing is sent under a fifth.
        val level = batteryLevel()
        val paused = level != null && level < MIN_BATTERY
        if (paused != pausedBattery) {
            pausedBattery = paused
            if (paused) {
                Log.i(TAG, "uploads paused: battery $level% (resume at $MIN_BATTERY%)")
            } else {
                Log.i(TAG, "battery ${level ?: "?"}%; uploads resumed")
                nextAttempt = 0
            }
        }
        val now = System.currentTimeMillis()
        if (now < nextAttempt) {
            waitFor(nextAttempt - now)
            return
        }
        // The queue is still walked while paused: it is a local listing, and
        // the page must not claim everything is uploaded when it is not.
        val job = nextJob()
        if (job == null) {
            if (!partsChecked) {
                partsChecked = true
                cleanPartialUploads()
            }
            // Nothing left to send: an error about a file that has since
            // been deleted is not worth showing for ever.
            if (pendingVideos == 0 && pendingStills == 0) lastError = null
            waitFor(IDLE_SCAN_MS)
            return
        }
        if (paused) {
            waitFor(IDLE_SCAN_MS)
            return
        }
        upload(job)
    }

    private fun waitFor(ms: Long) {
        synchronized(lock) {
            if (ms > 0) lock.wait(ms)
        }
    }

    /** Percentage from the sticky battery broadcast, or null when unavailable. */
    private fun batteryLevel(): Int? = try {
        val i = ctx.registerReceiver(
            null,
            android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED),
        )
        val level = i?.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = i?.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, -1) ?: -1
        if (level >= 0 && scale > 0) level * 100 / scale else null
    } catch (e: Exception) {
        null
    }

    /** Stills first: a still is small and is the picture worth having if the phone disappears. */
    private fun nextJob(): Job? {
        val stills = stillJobs()
        pendingStills = stills.size
        if (stills.isNotEmpty()) {
            pendingVideos = videoJobs().size
            return stills.first()
        }
        val videos = videoJobs()
        pendingVideos = videos.size
        return videos.firstOrNull()
    }

    private fun stillJobs(): List<Job> {
        val dir = stillDir()
        val files = dir.listFiles() ?: return emptyList()
        return files.asSequence()
            .filter { it.isFile && LOCAL_NAME.matches(it.name) && it.name.endsWith(".jpg") }
            .mapNotNull { f ->
                val m = LOCAL_NAME.matchEntire(f.name) ?: return@mapNotNull null
                val stamp = m.groupValues[2]
                Job(
                    name = f.name,
                    stamp = stamp,
                    remoteName = "$stamp-${m.groupValues[1]}.jpg",
                    size = f.length(),
                    kind = Kind.STILL,
                    open = { f.inputStream() },
                    done = { ok -> if (ok) f.delete() },
                )
            }
            .sortedBy { it.stamp }
            .toList()
    }

    private fun videoJobs(): List<Job> {
        // Videos are still recorded with uploads off; only what is selected
        // for sending belongs in the queue.
        if (!Prefs.uploadVideos) return emptyList()
        val t = Saf.tree ?: return emptyList()
        val d = Saf.findDoc(ctx.contentResolver, t, t, Recorder.VIDEOS_DIR) ?: return emptyList()
        val done = Prefs.uploadedKeys()
        return Saf.listChildren(ctx.contentResolver, t, d).asSequence()
            .mapNotNull { c ->
                val m = LOCAL_NAME.matchEntire(c.name) ?: return@mapNotNull null
                if (m.groupValues[3] != "mp4") return@mapNotNull null
                if (done.contains("${c.name}|${c.size}")) return@mapNotNull null
                val stamp = m.groupValues[2]
                Job(
                    name = c.name,
                    stamp = stamp,
                    remoteName = "$stamp-${m.groupValues[1]}.mp4",
                    size = c.size,
                    kind = Kind.VIDEO,
                    open = { ctx.contentResolver.openInputStream(c.doc) },
                    done = { ok ->
                        if (ok) Prefs.markUploaded("${c.name}|${c.size}")
                    },
                )
            }
            .sortedBy { it.stamp }
            .toList()
    }

    private fun stillDir(): java.io.File = java.io.File(ctx.filesDir, STILL_DIR)

    // ---- one file ---------------------------------------------------------

    private fun upload(job: Job) {
        if (job.kind == Kind.VIDEO && !Prefs.uploadVideos) return
        current = job.name
        var session: Session? = null
        try {
            val pin = Prefs.uploadHostKey.ifBlank { null }
            session = connect(PinnedHostKey(pin))
            val ch = openSftp(session)
            val dir = remoteDir(ch, job.stamp)
            val remote = "$dir/${job.remoteName}"
            val part = "$remote.part"
            // The file can go away while it waits: the operator deleted the
            // video and its still, or the startup sweep dropped a still whose
            // video was gone. Nothing to send and nothing to retry.
            val input = job.open()
            if (input == null) {
                Log.i(TAG, "skipped ${job.name}: the local file is gone")
                lastError = null
                failures = 0
                nextAttempt = 0
                return
            }
            input.use { raw ->
                val safe = SafeInputStream(raw)
                val stream: InputStream = if (Prefs.uploadRateKbps > 0) {
                    ThrottledInputStream(safe, Prefs.uploadRateKbps * 1024)
                } else {
                    safe
                }
                // RESUME skips over whatever an interrupted attempt left in
                // the .part file, so a long recording is not sent again.
                ch.put(stream, part, ChannelSftp.RESUME)
            }
            // If the finished name already exists (a crash between rename and
            // marking it uploaded), keep the server copy when it is complete.
            val existing = try { ch.stat(remote).size } catch (_: SftpException) { -1L }
            when {
                existing == job.size && job.size > 0 -> {
                    try { ch.rm(part) } catch (_: SftpException) {}
                }
                else -> {
                    if (existing >= 0) {
                        try { ch.rm(remote) } catch (_: SftpException) {}
                    }
                    ch.rename(part, remote)
                }
            }
            job.done(true)
            lastSuccessMs = System.currentTimeMillis()
            lastError = null
            failures = 0
            nextAttempt = 0
            partsChecked = false
            Log.i(TAG, "uploaded ${job.name} to $remote")
            if (Prefs.uploadRetainEnabled) {
                try {
                    pruneRemote(ch)
                } catch (e: Exception) {
                    Log.w(TAG, "remote retention failed: ${e.message}")
                    lastError = "Uploaded, but remote cleanup failed: ${e.message}"
                }
            }
        } catch (e: Exception) {
            failures++
            partsChecked = false
            val msg = e.message?.takeIf { it.isNotBlank() } ?: e.javaClass.simpleName
            lastError = msg
            nextAttempt = System.currentTimeMillis() + backoffMs()
            Log.w(TAG, "upload of ${job.name} failed (retry in ${backoffMs() / 1000}s): $msg")
        } finally {
            current = null
            try { session?.disconnect() } catch (_: Exception) {}
        }
    }

    private fun backoffMs(): Long =
        BACKOFF_MS[(failures - 1).coerceIn(0, BACKOFF_MS.size - 1)]

    // ---- connection and authentication -----------------------------------

    private fun connect(repo: HostKeyRepository): Session {
        val jsch = JSch()
        jsch.hostKeyRepository = repo
        val auth = Prefs.uploadAuth
        if (auth == "key") {
            val key = Prefs.uploadPrivateKey()
                ?: throw IllegalStateException("the private key is missing; save it again")
            jsch.addIdentity("andwebcam-upload", key.toByteArray(Charsets.UTF_8), null,
                Prefs.uploadPassphrase()?.toByteArray(Charsets.UTF_8))
        }
        val s = jsch.getSession(Prefs.uploadUser, Prefs.uploadHost, Prefs.uploadPort)
        s.setConfig("StrictHostKeyChecking", "yes")
        s.setConfig(
            "PreferredAuthentications",
            if (auth == "key") "publickey" else "password,keyboard-interactive",
        )
        if (auth != "key") {
            val password = Prefs.uploadPassword()
                ?: throw IllegalStateException("the password is missing; save it again")
            s.setPassword(password)
            // Many servers offer keyboard-interactive rather than the
            // password method; the same saved password answers the prompt.
            s.userInfo = PromptUserInfo(password, Prefs.uploadPassphrase())
        }
        s.timeout = CONNECT_TIMEOUT_MS
        s.serverAliveInterval = 15_000
        s.connect(CONNECT_TIMEOUT_MS)
        return s
    }

    private fun openSftp(session: Session): ChannelSftp {
        val ch = session.openChannel("sftp") as ChannelSftp
        ch.connect(CONNECT_TIMEOUT_MS)
        return ch
    }

    /** Where this file goes: the camera's folder plus the chosen date levels. */
    private fun remoteDir(ch: ChannelSftp, stamp: String): String {
        val parts = Prefs.uploadDir.split('/').filter { it.isNotBlank() }.toMutableList()
        if (Prefs.uploadSubdirYear) {
            parts += stamp.substring(0, 4)
            if (Prefs.uploadSubdirMonth) {
                parts += stamp.substring(4, 6)
                if (Prefs.uploadSubdirDay) parts += stamp.substring(6, 8)
            }
        }
        val path = "/" + parts.joinToString("/")
        ensureDir(ch, path)
        return path
    }

    /** mkdir -p, one segment at a time: SFTP has no recursive mkdir. */
    private fun ensureDir(ch: ChannelSftp, path: String) {
        ch.cd("/")
        for (seg in path.split('/').filter { it.isNotBlank() }) {
            try {
                ch.cd(seg)
            } catch (e: SftpException) {
                if (e.id != ChannelSftp.SSH_FX_NO_SUCH_FILE) throw e
                try {
                    ch.mkdir(seg)
                } catch (e2: SftpException) {
                    // Another attempt may have created it, or it is a file.
                    if (e2.id != ChannelSftp.SSH_FX_FAILURE) throw e2
                }
                ch.cd(seg)
            }
        }
    }

    /** A concise validation shared by the test button and the worker. */
    private fun configError(): String? {
        if (Prefs.uploadHost.isBlank()) return "Enter the server address."
        if (Prefs.uploadUser.isBlank()) return "Enter the user name."
        if (Prefs.uploadPort !in 1..65535) return "The port is not valid."
        val dir = Prefs.uploadDir
        if (dir.isBlank() || dir == "/") return "Choose the camera's own folder on the server."
        if (!dir.startsWith("/")) return "The remote folder must be an absolute path."
        if (dir.split('/').any { it == ".." }) return "The remote folder must not contain '..'."
        if (Prefs.uploadAuth == "key") {
            if (Prefs.uploadPrivateKey() == null) return "Save the private key again."
        } else if (Prefs.uploadPassword() == null) {
            return "Save the password again."
        }
        return null
    }

    // ---- test and host-key pinning ---------------------------------------

    /**
     * Connect once and report what happened. When the host key is not pinned
     * yet (or has changed) the fingerprint is returned and nothing is saved:
     * the page asks the operator to trust it explicitly.
     */
    fun test(): Map<String, Any?> {
        configError()?.let { return mapOf("ok" to false, "error" to it) }
        val pinned = Prefs.uploadHostKey.ifBlank { null }
        val repo = PinnedHostKey(pinned)
        var session: Session? = null
        try {
            session = connect(repo)
            val ch = openSftp(session)
            ensureDir(ch, Prefs.uploadDir)
            // Finding the folder is not enough: prove the account can write
            // there before the page tells anyone the setup works.
            val probe = Prefs.uploadDir.trimEnd('/') + "/.andwebcam-write-test"
            try {
                ch.put(java.io.ByteArrayInputStream(ByteArray(0)), probe)
            } catch (e: SftpException) {
                return mapOf(
                    "ok" to false,
                    "error" to "Connected, but the folder cannot be written to: ${e.message}",
                )
            }
            try { ch.rm(probe) } catch (_: SftpException) {}
            return mapOf(
                "ok" to true,
                "fingerprint" to (pinned ?: repo.observed),
                "message" to "Connected to ${Prefs.uploadHost} and can write to the folder.",
            )
        } catch (e: Exception) {
            val seen = repo.observed
            if (pinned == null && seen != null) {
                return mapOf(
                    "ok" to false,
                    "needTrust" to true,
                    "fingerprint" to seen,
                    "error" to "The host key is not trusted yet.",
                )
            }
            if (pinned != null && seen != null && seen != pinned) {
                return mapOf(
                    "ok" to false,
                    "needTrust" to true,
                    "mismatch" to true,
                    "fingerprint" to seen,
                    "error" to "The server's host key has changed. Check the fingerprint before trusting it.",
                )
            }
            return mapOf("ok" to false, "error" to (e.message ?: e.javaClass.simpleName))
        } finally {
            try { session?.disconnect() } catch (_: Exception) {}
        }
    }

    /**
     * Pin the host key the server presents now. The fingerprint the page saw
     * must match, so a key that changed between test and trust is refused.
     */
    fun trust(fingerprint: String): String? {
        if (fingerprint.isBlank()) return "Test the connection first."
        val repo = PinnedHostKey(null)
        var session: Session? = null
        try {
            session = connect(repo)
        } catch (_: Exception) {
            // Expected: an unknown host key aborts before authentication.
        } finally {
            try { session?.disconnect() } catch (_: Exception) {}
        }
        val seen = repo.observed ?: return "The server did not present a host key."
        if (seen != fingerprint.trim()) return "The server's host key changed again. Try the test once more."
        Prefs.uploadHostKey = seen
        Log.i(TAG, "pinned SSH host key $seen")
        return null
    }

    fun forgetHostKey() {
        Prefs.uploadHostKey = ""
    }

    // ---- remote retention -------------------------------------------------

    /**
     * Delete files this app put in this camera's folder, oldest first, while
     * either limit is exceeded. Only names matching the app's own pattern are
     * ever touched; a remotely-run pruning script remains possible when this
     * option is off.
     */
    private fun pruneRemote(ch: ChannelSftp) {
        val days = Prefs.uploadRetainDays
        val gb = Prefs.uploadRetainGb
        if (days <= 0 && gb <= 0) return
        val base = "/" + Prefs.uploadDir.split('/').filter { it.isNotBlank() }.joinToString("/")
        val files = ArrayList<RemoteFile>()
        val dirs = ArrayList<String>()
        walk(ch, base, 0, files, dirs)
        val now = System.currentTimeMillis()
        var total = files.sumOf { it.size }
        val maxAge = if (days > 0) days * 86_400_000L else 0L
        val maxBytes = if (gb > 0) gb.toLong() * GB else 0L
        var removed = 0
        for (f in files.sortedBy { it.at }) {
            val tooOld = maxAge > 0 && now - f.at > maxAge
            val tooBig = maxBytes > 0 && total > maxBytes
            if (!tooOld && !tooBig) break
            try {
                ch.rm(f.path)
                total -= f.size
                removed++
                Log.i(TAG, "remote retention: deleted ${f.name}")
            } catch (e: Exception) {
                Log.w(TAG, "remote retention: could not delete ${f.name}: ${e.message}")
                break
            }
        }
        if (removed > 0) {
            // Empty date folders are tidy-up only; a failure is not important.
            for (d in dirs.sortedByDescending { it.length }) {
                try { ch.rmdir(d) } catch (_: SftpException) {}
            }
            Log.i(TAG, "remote retention: $removed file(s) removed, ${total / 1024 / 1024} MB remain")
        }
    }

    private fun walk(
        ch: ChannelSftp,
        dir: String,
        depth: Int,
        files: MutableList<RemoteFile>,
        dirs: MutableList<String>,
    ) {
        if (depth > MAX_WALK_DEPTH) return
        val list = try { ch.ls(dir) } catch (_: SftpException) { return }
        for (e in list) {
            val n = e.filename
            if (n == "." || n == "..") continue
            val path = if (dir.endsWith("/")) "$dir$n" else "$dir/$n"
            val a = e.attrs
            if (a.isDir) {
                dirs.add(path)
                walk(ch, path, depth + 1, files, dirs)
                continue
            }
            val m = REMOTE_NAME.matchEntire(n) ?: continue
            val at = parseStamp(m.groupValues[1]) ?: continue
            files.add(RemoteFile(path, n, a.size, at))
        }
    }

    private fun parseStamp(s: String): Long? = try {
        SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).parse(s)?.time
    } catch (_: Exception) {
        null
    }

    /**
     * Remove partial uploads that no local file is waiting to resume. A killed
     * process can leave one behind, and a file deleted on the phone will never
     * resume its own. This runs only when the queue is empty, so no upload is
     * writing one at the same time.
     */
    private fun cleanPartialUploads() {
        if (configError() != null) return
        val keep = HashSet<String>()
        for (j in stillJobs()) keep.add(j.remoteName + ".part")
        if (Prefs.uploadVideos) for (j in videoJobs()) keep.add(j.remoteName + ".part")
        var session: Session? = null
        try {
            session = connect(PinnedHostKey(Prefs.uploadHostKey.ifBlank { null }))
            val ch = openSftp(session)
            val base = "/" + Prefs.uploadDir.split('/').filter { it.isNotBlank() }.joinToString("/")
            val parts = ArrayList<RemoteFile>()
            walkParts(ch, base, 0, parts)
            var removed = 0
            for (p in parts) {
                if (keep.contains(p.name)) continue
                try {
                    ch.rm(p.path)
                    removed++
                } catch (e: Exception) {
                    Log.w(TAG, "could not remove stale ${p.name}: ${e.message}")
                }
            }
            if (removed > 0) Log.i(TAG, "removed $removed stale partial upload(s)")
        } catch (e: Exception) {
            Log.i(TAG, "stale partial upload check skipped: ${e.message}")
        } finally {
            try { session?.disconnect() } catch (_: Exception) {}
        }
    }

    private fun walkParts(
        ch: ChannelSftp,
        dir: String,
        depth: Int,
        parts: MutableList<RemoteFile>,
    ) {
        if (depth > MAX_WALK_DEPTH) return
        val list = try { ch.ls(dir) } catch (_: SftpException) { return }
        for (e in list) {
            val n = e.filename
            if (n == "." || n == "..") continue
            val path = if (dir.endsWith("/")) "$dir$n" else "$dir/$n"
            val a = e.attrs
            if (a.isDir) {
                walkParts(ch, path, depth + 1, parts)
                continue
            }
            if (!n.endsWith(".part")) continue
            if (!REMOTE_NAME.matches(n.removeSuffix(".part"))) continue
            parts.add(RemoteFile(path, n, a.size, 0))
        }
    }

    // ---- helpers ----------------------------------------------------------

    private fun fingerprint(key: ByteArray): String {
        val md = MessageDigest.getInstance("SHA-256")
        val b64 = Base64.encodeToString(md.digest(key), Base64.NO_WRAP)
        return "SHA256:" + b64.trimEnd('=')
    }

    /**
     * Answers JSch's prompts from the saved credentials. Only passwords and
     * passphrases are supplied; nothing else (such as a host-key question) is
     * ever answered automatically.
     */
    private class PromptUserInfo(
        private val password: String?,
        private val passphrase: String?,
    ) : UserInfo {
        override fun getPassphrase(): String? = passphrase
        override fun getPassword(): String? = password
        override fun promptPassword(message: String?): Boolean = password != null
        override fun promptPassphrase(message: String?): Boolean = passphrase != null
        override fun promptYesNo(message: String?): Boolean = false
        override fun showMessage(message: String?) {}
    }

    /**
     * The host-key check. An unknown key is captured and reported as unknown;
     * a changed key is reported as changed. Nothing is ever auto-accepted.
     */
    private class PinnedHostKey(private val pin: String?) : HostKeyRepository {
        @Volatile var observed: String? = null

        override fun check(host: String?, key: ByteArray?): Int {
            if (key == null) return HostKeyRepository.NOT_INCLUDED
            observed = "SHA256:" + Base64.encodeToString(
                MessageDigest.getInstance("SHA-256").digest(key), Base64.NO_WRAP
            ).trimEnd('=')
            if (pin.isNullOrBlank()) return HostKeyRepository.NOT_INCLUDED
            return if (pin == observed) HostKeyRepository.OK else HostKeyRepository.CHANGED
        }

        override fun add(hostkey: HostKey?, ui: UserInfo?) {}
        override fun remove(host: String?, type: String?) {}
        override fun remove(host: String?, type: String?, key: ByteArray?) {}
        override fun getKnownHostsRepositoryID(): String = "andwebcam-upload"
        override fun getHostKey(): Array<HostKey> = emptyArray()
        override fun getHostKey(host: String?, type: String?): Array<HostKey> = emptyArray()
    }

    /**
     * A resuming upload jumps over the bytes already on the server. Some
     * document providers report that they cannot skip, and then JSch would
     * append the wrong part of the file: reading and discarding them instead
     * is slower but always lands on the right offset.
     */
    private class SafeInputStream(input: InputStream) : FilterInputStream(input) {
        override fun skip(n: Long): Long {
            if (n <= 0) return 0
            var skipped = super.skip(n)
            if (skipped > 0) return skipped
            val buf = ByteArray(8192)
            var left = n
            skipped = 0
            while (left > 0) {
                val r = read(buf, 0, minOf(buf.size.toLong(), left).toInt())
                if (r < 0) break
                skipped += r
                left -= r
            }
            return skipped
        }
    }

    /**
     * Slow the bytes down to the configured rate. JSch reads in larger chunks;
     * sleeping after each one keeps the average at the requested speed
     * without a timer per byte.
     */
    private class ThrottledInputStream(
        input: InputStream,
        private val bytesPerSecond: Int,
    ) : FilterInputStream(input) {
        // The clock starts with the first read, not when the stream was made:
        // time spent connecting must not become a burst of unthrottled bytes.
        private var startNs = 0L
        private var sent = 0L

        override fun read(): Int {
            val one = ByteArray(1)
            val n = read(one, 0, 1)
            return if (n == 1) one[0].toInt() and 0xff else -1
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            val n = super.read(b, off, len)
            if (n > 0) {
                if (startNs == 0L) startNs = System.nanoTime()
                sent += n
                val targetNs = sent * 1_000_000_000L / bytesPerSecond
                val elapsedNs = System.nanoTime() - startNs
                val waitMs = (targetNs - elapsedNs) / 1_000_000L
                if (waitMs > 0) {
                    try {
                        Thread.sleep(waitMs)
                    } catch (_: InterruptedException) {
                        Thread.currentThread().interrupt()
                        throw InterruptedIOException("upload stopped")
                    }
                }
            }
            return n
        }
    }
}
