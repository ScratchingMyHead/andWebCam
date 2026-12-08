package net.andwebcam

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.util.Log
import java.nio.ByteBuffer
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round

/**
 * Motion activation and the live object highlights in the motion pane.
 *
 * Frames from the camera thread are kept in [latest]; one analysis thread
 * decodes the newest frame to a small greyscale image and hands it to the
 * selected [FrameDetector]. Both detectors produce normalized object boxes;
 * the rest - tracking across ticks, matching objects to zones, triggering
 * recordings and feeding the pane - is shared, so switching detectors changes
 * only how objects are found, not what a zone means.
 *
 * Analysis runs while motion is armed **or** while the motion pane is open.
 * The latter is a lease refreshed by the pane's poll so that boxes are drawn
 * even with motion switched off, and so a closed browser releases the camera.
 */
class Motion {
    companion object {
        private const val TAG = "andWebCam"
        private const val ANALYSE_EVERY_MS = 200L   // ~5 fps is plenty for motion
        private const val COOLDOWN_MS = 5000L       // quiet time between triggers
        private const val HISTORY_MS = 20000L       // how far back a late poll can reach
        private const val TARGET_W = 320            // analysis frame width
        private const val PREVIEW_MS = 10_000L      // pane lease; poll refreshes it
        private const val MIN_HITS = 2              // object must survive two ticks
        private const val FIRST_SIGHT_LEVEL = 10    // big enough to draw on first sighting
        private const val UNCONFIRMED_MS = 600L     // a one-tick track is short-lived
        private const val TRACK_MS = 1500L          // confirmed tracks linger a little
        private const val DUPLICATE_MS = 500L       // ignore overlaps of a fresh track
        private const val ZONE_MIN_PIXELS = 3       // moving pixels that make a zone hit
    }

    /** A parsed zone with its live state. */
    class Zone(val sensitivity: Int, val max: Int, val points: List<Pair<Double, Double>>) {
        var level = 0            // largest object seen in the zone, on the slider's scale
    }

    /** A tracked object. Boxes are normalized to the displayed frame. */
    private class Track(
        var x: Float, var y: Float, var w: Float, var h: Float,
        var level: Int, val id: Int,
    ) {
        var hits = 1
        var seen = System.currentTimeMillis()
        var zone = 0
        var firing = false
        /** Centre velocity, in frame widths/heights per second. */
        var vx = 0f
        var vy = 0f
        /** True while this tick has a candidate backing the track. */
        var fresh = true
        /** The current candidate's motion pixels, for the zone test. */
        var mask: ByteArray? = null
        var maskX = 0
        var maskY = 0
        var maskW = 0
        var maskH = 0
    }

    /** Invoked when a zone fires; arguments are the zone's 1-based position and the frame. */
    @Volatile var onTrigger: ((Int, ByteArray) -> Unit)? = null

    @Volatile var enabled = false
        private set

    private val zones = ArrayList<Zone>()
    private var aspect = 0.0

    /** Newest frame; the camera thread only sets it. */
    private val latest = AtomicReference<ByteArray?>()

    @Volatile private var thread: Thread? = null

    @Volatile private var previewUntil = 0L

    private val grid = GridDetector()
    private var cv: CvDetector? = null
    @Volatile private var detector: FrameDetector = grid
    @Volatile var detectorName: String = "grid"
        private set
    @Volatile var detectorError: String? = null
        private set

    private val tracks = ArrayList<Track>()
    private var nextTrackId = 1
    @Volatile private var boxes: List<Map<String, Any>> = emptyList()

    @Volatile var active = false
        private set

    /**
     * True while the analyser may look only inside the zones. Set by the
     * service's battery guard (below 30%); the grid ignores it and OpenCV
     * crops to the zone boxes, which is cheaper but blind outside them.
     */
    @Volatile private var zoneOnly = false

    private var lastTrigger = 0L
    private var lastDecodeSig = ""

    // Latest tick's numbers, for the log and /api/status while tuning.
    @Volatile private var diagChanged = 0
    @Volatile private var diagCells = 0
    @Volatile private var diagShift = 0
    @Volatile private var diagPeak = 0
    @Volatile private var diagBiggest = 0
    @Volatile private var diagSkip = false
    @Volatile private var diagRejected = 0
    private var lastDiagLog = 0L

    /** Recent activation events: overall level jumped by more than 2 points. */
    private val events = ArrayDeque<Map<String, Any>>()
    private var lastOverall = 0

    /** One analysis tick's per-zone levels, kept briefly for late polls. */
    private class Tick(val t: Long, val levels: IntArray)
    private val history = ArrayDeque<Tick>()

    fun diagnostics(): Map<String, Any> = mapOf(
        "changed" to diagChanged,
        "cells" to diagCells,
        "shift" to diagShift,
        "peak" to diagPeak,
        "biggest" to diagBiggest,
        "skip" to diagSkip,
        "rejected" to diagRejected,
        "boxes" to boxes.size,
        "detector" to detectorName,
        "preview" to previewing(),
        "zoneOnly" to zoneOnly,
    )

    /** Newest activation event last; a small ring buffer for the debug pane. */
    fun eventLog(): List<Map<String, Any>> = synchronized(events) { events.toList() }

    fun zoneCount(): Int = synchronized(zones) { zones.size }

    /** The aspect ratio the zones were drawn for, or 0 with no zones. */
    fun zoneAspect(): Double = synchronized(zones) { aspect }

    /** The current object boxes for the pane's overlay. */
    fun boxSnapshot(): List<Map<String, Any>> = boxes

    fun previewing(): Boolean = System.currentTimeMillis() < previewUntil

    /**
     * The motion pane keeps its analysis alive by polling. A stale lease
     * expires on its own, so closing the tab lets the camera go to sleep.
     */
    fun leasePreview(ms: Long = PREVIEW_MS) {
        previewUntil = System.currentTimeMillis() + ms
        start()
    }

    fun stopPreview() {
        previewUntil = 0
        if (!enabled) stop()
    }

    class Snapshot(
        val id: Int,
        val sensitivity: Int,
        val max: Int,
        val points: List<Pair<Double, Double>>,
        val level: Int,
        val peakSince: Int,
    )

    /**
     * The zone list plus, for each zone, the highest level since [since] (a
     * server timestamp the page echoes back from its previous poll). The page
     * polls faster than the analysis runs, so this is how a spike between two
     * polls is still delivered.
     */
    fun snapshotSince(since: Long): List<Snapshot> = synchronized(zones) {
        val peaks = IntArray(zones.size)
        if (since > 0) {
            synchronized(history) {
                for (tick in history) {
                    if (tick.t <= since) continue
                    val n = minOf(peaks.size, tick.levels.size)
                    for (i in 0 until n) if (tick.levels[i] > peaks[i]) peaks[i] = tick.levels[i]
                }
            }
        }
        zones.mapIndexed { i, z ->
            val peak = if (since > 0) maxOf(peaks[i], z.level) else z.level
            Snapshot(i + 1, z.sensitivity, z.max, z.points, z.level, peak)
        }
    }

    // ---- configuration ----------------------------------------------------

    /** Load zones and the enabled flag from Prefs; called at service start. */
    fun resume() {
        load(Prefs.motionZones)
        selectDetector(Prefs.motionDetector)
        setEnabled(Prefs.motionEnabled && Saf.tree != null)
    }

    /** Arm or disarm monitoring. Arming needs somewhere to put recordings. */
    fun setEnabled(on: Boolean): String? {
        if (on && Saf.tree == null) {
            return "Choose a storage location on the phone first: motion recordings go into its video subfolder."
        }
        enabled = on
        Prefs.motionEnabled = on
        Log.i(TAG, "motion activation ${if (on) "on" else "off"} with ${zoneCount()} zones")
        if (on) start() else if (!previewing()) stop()
        return null
    }

    /** Replace the zones ("aspect;sens:x,y,...;...") and remember them. */
    fun setZones(spec: String): String? {
        load(spec)
        Prefs.motionZones = if (zones.isEmpty()) null else spec
        synchronized(history) { history.clear() }
        Log.i(TAG, "zones set: ${zoneCount()} at aspect $aspect")
        return null
    }

    /** Forget the zones; used when a resolution change invalidates them. */
    fun clearZones() {
        synchronized(zones) { zones.clear() }
        Prefs.motionZones = null
        synchronized(history) { history.clear() }
    }

    /** Seconds of quiet after the last motion before a motion recording ends. */
    fun quietSeconds(): Int = Prefs.motionQuiet

    /** The configured trigger sensitivity, 0-100, higher = more sensitive. */
    fun triggerLevel(): Int = Prefs.motionLevel

    fun setTriggerLevel(v: Int) { Prefs.motionLevel = v }

    /** Low battery: may the analyser look only inside the zones? */
    fun zoneOnly(): Boolean = zoneOnly

    fun setZoneOnly(on: Boolean) {
        if (on == zoneOnly) return
        zoneOnly = on
        // The two modes keep different backgrounds; start clean so the first
        // tick in the new mode does not look like a scene cut.
        detector.reset()
        Log.i(TAG, "motion analysis ${if (on) "limited to the zones" else "over the whole frame"}")
    }

    /** Grid cells across the long edge, 4-160; the next tick picks it up. */
    fun gridSize(): Int = Prefs.motionGrid

    fun setGrid(cells: Int) { Prefs.motionGrid = cells }

    fun setQuiet(seconds: Int) { Prefs.motionQuiet = seconds }

    /**
     * Switch analysers. OpenCV is loaded on first use, so grid-only users pay
     * nothing at runtime; if its native library is missing we keep using the
     * grid and report the reason in the pane.
     */
    fun selectDetector(name: String): String? {
        if (name !in listOf("grid", "opencv")) return "unknown detector"
        Prefs.motionDetector = name
        val next: FrameDetector
        if (name == "opencv") {
            val c = cv ?: CvDetector().also { cv = it }
            if (c.error != null) {
                detector = grid
                detectorName = "grid"
                detectorError = c.error
                Log.w(TAG, "OpenCV unavailable; staying on grid: ${c.error}")
                return c.error
            }
            next = c
        } else {
            next = grid
        }
        // The two detectors keep independent backgrounds; a switch starts
        // fresh so an old model cannot fire on the new detector's first frame.
        next.reset()
        detector = next
        detectorName = name
        detectorError = null
        Log.i(TAG, "motion detector: $name")
        return null
    }

    fun lightGate(): Boolean = Prefs.motionLightGate

    fun setLightGate(on: Boolean) { Prefs.motionLightGate = on }

    private fun load(spec: String?) {
        synchronized(zones) {
            zones.clear()
            aspect = 0.0
            spec ?: return
            try {
                val parts = spec.split(';')
                aspect = parts[0].toDoubleOrNull() ?: 0.0
                for (z in parts.drop(1)) {
                    // Zero would keep a zone firing on an empty frame.
                    val s = z.substringBefore(':').toIntOrNull()?.coerceIn(1, 100) ?: continue
                    // New form is "min:max:x,y,..."; older zones have no max
                    // and keep their old meaning of "anything above min".
                    val rest = z.substringAfter(':')
                    val max: Int
                    val coords: String
                    if (rest.contains(':')) {
                        max = rest.substringBefore(':').toIntOrNull()?.coerceIn(0, 100) ?: 100
                        coords = rest.substringAfter(':')
                    } else {
                        max = 100
                        coords = rest
                    }
                    val nums = coords.split(',').map { it.toDouble() }
                    if (nums.size < 6 || nums.size % 2 != 0) continue
                    zones.add(Zone(s, max, nums.chunked(2).map { Pair(it[0], it[1]) }))
                }
            } catch (e: Exception) {
                Log.w(TAG, "bad zone data: ${e.message}")
                zones.clear()
            }
        }
    }

    // ---- frame path -------------------------------------------------------

    /** Cheap camera-thread callback: only remember the newest frame. */
    fun push(jpeg: ByteArray) {
        if (enabled || previewing()) latest.set(jpeg)
    }

    @Synchronized
    private fun start() {
        if (thread?.isAlive == true) return
        thread = Thread({
            while (enabled || previewing()) {
                val jpeg = latest.getAndSet(null)
                if (jpeg != null) {
                    try {
                        analyse(jpeg)
                    } catch (e: Exception) {
                        Log.w(TAG, "motion analysis failed: ${e.message}")
                    }
                }
                try { Thread.sleep(ANALYSE_EVERY_MS) } catch (_: InterruptedException) { break }
            }
        }, "andwebcam-motion").apply { isDaemon = true; start() }
    }

    private fun stop() {
        thread?.interrupt()
        thread = null
        latest.set(null)
        active = false
        lastOverall = 0
        tracks.clear()
        nextTrackId = 1
        boxes = emptyList()
        synchronized(zones) { zones.forEach { it.level = 0 } }
        synchronized(history) { history.clear() }
    }

    // ---- the analysis -----------------------------------------------------

    private fun analyse(jpeg: ByteArray) {
        // Decode straight to the size the analyser wants. ImageDecoder honours
        // EXIF orientation, so the analysis frame matches what the viewer sees.
        var srcW = 0
        var srcH = 0
        var tw = TARGET_W
        var th = TARGET_W
        val bmp = ImageDecoder.decodeBitmap(
            ImageDecoder.createSource(ByteBuffer.wrap(jpeg)),
        ) { decoder, info, _ ->
            srcW = info.size.width
            srcH = info.size.height
            if (srcW >= srcH) {
                tw = TARGET_W
                th = max(1, round(TARGET_W.toFloat() * srcH / srcW).toInt())
            } else {
                th = TARGET_W
                tw = max(1, round(TARGET_W.toFloat() * srcW / srcH).toInt())
            }
            decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE)
            decoder.setTargetSize(tw, th)
        }
        val w = bmp.width
        val h = bmp.height
        val pixels = IntArray(w * h)
        bmp.getPixels(pixels, 0, w, 0, 0, w, h)
        val sig = "$srcW x $srcH -> $tw x $th"
        if (sig != lastDecodeSig) {
            lastDecodeSig = sig
            Log.i(TAG, "motion decode: $sig (got ${w}x${h})")
        }

        val grey = ByteArray(w * h)
        for (i in pixels.indices) {
            val v = pixels[i]
            grey[i] = (((v shr 16 and 0xFF) * 66 + (v shr 8 and 0xFF) * 129 + (v and 0xFF) * 25) shr 8).toByte()
        }
        // OpenCV needs the bitmap itself; the grid works from the grey bytes.
        val result = try {
            detector.analyse(
                bmp, grey, w, h, Prefs.motionLevel,
                if (zoneOnly) zoneAreas() else emptyList(),
            )
        } finally {
            bmp.recycle()
        }

        if (result.skip) {
            tracks.clear()
            nextTrackId = 1
            boxes = emptyList()
            synchronized(zones) { zones.forEach { it.level = 0 } }
            active = false
            lastOverall = 0
            record(result, 0, true)
            return
        }

        // Track objects between ticks. A light sweep or a single noisy frame
        // never reaches two hits; a real object keeps its box and gets an id,
        // which also makes the pane's highlights stay still.
        val cand = result.candidates
        val matchedCand = BooleanArray(cand.size)
        val matchedTrack = BooleanArray(tracks.size)
        val now = System.currentTimeMillis()
        for (track in tracks) {
            track.fresh = false
            track.vx *= 0.85f
            track.vy *= 0.85f
        }
        // Score every track against every candidate, then take the cheapest
        // pairs first. Two things keep unrelated blobs apart:
        //  - the gate is a fraction of the object's own size, not a fixed
        //    slice of the frame, so a leaf cannot inherit a car's identity;
        //  - the comparison is against where the track is *going*, using its
        //    measured velocity, so a car crossing half the picture between
        //    ticks still matches while wind-blown specks only match nearby.
        val pairs = ArrayList<IntArray>()   // track index, candidate index, cost
        for (ti in tracks.indices) {
            val t = tracks[ti]
            val dt = ((now - t.seen).coerceIn(1L, 1000L)) / 1000f
            val pcx = t.x + t.w / 2f + t.vx * dt
            val pcy = t.y + t.h / 2f + t.vy * dt
            val speed = kotlin.math.hypot(t.vx, t.vy)
            val gate = (0.6f * kotlin.math.hypot(t.w, t.h)).coerceIn(0.06f, 0.5f) +
                (speed * dt * 1.5f).coerceAtMost(0.2f)
            val trackArea = max(t.w * t.h, 1e-4f)
            for (i in cand.indices) {
                val c = cand[i]
                val ccx = c.x + c.w / 2f
                val ccy = c.y + c.h / 2f
                val d = kotlin.math.hypot(ccx - pcx, ccy - pcy)
                if (d > gate) continue
                val sizePen = kotlin.math.abs(
                    kotlin.math.ln(max(c.w * c.h, 1e-4f) / trackArea)
                )
                val cost = d / gate + 0.15f * sizePen
                pairs.add(intArrayOf(ti, i, (cost * 1000f).toInt()))
            }
        }
        pairs.sortBy { it[2] }
        for (p in pairs) {
            if (matchedTrack[p[0]] || matchedCand[p[1]]) continue
            matchedTrack[p[0]] = true
            matchedCand[p[1]] = true
            val t = tracks[p[0]]
            val c = cand[p[1]]
            val dt = ((now - t.seen).coerceIn(1L, 1000L)) / 1000f
            val oldCx = t.x + t.w / 2f
            val oldCy = t.y + t.h / 2f
            t.vx += ((c.x + c.w / 2f - oldCx) / dt - t.vx) * 0.5f
            t.vy += ((c.y + c.h / 2f - oldCy) / dt - t.vy) * 0.5f
            t.x += (c.x - t.x) * 0.7f
            t.y += (c.y - t.y) * 0.7f
            t.w += (c.w - t.w) * 0.7f
            t.h += (c.h - t.h) * 0.7f
            t.level = c.level
            t.hits++
            t.seen = now
            t.fresh = true
            t.mask = c.mask
            t.maskX = c.maskX
            t.maskY = c.maskY
            t.maskW = c.maskW
            t.maskH = c.maskH
        }
        for (i in cand.indices) if (!matchedCand[i]) {
            val c = cand[i]
            // One car often produces several blobs. Ignore a second candidate
            // that touches one already assigned to a track this tick, or a
            // track seen in the last half second. Comparing against the other
            // detections as well as the tracks catches fragments whose boxes
            // only just overlap while the smoothed track box still lags.
            if ((0 until i).any { matchedCand[it] && boxesIntersect(cand[it], c) }) continue
            if (tracks.any { overlapsFreshTrack(it, c, now) }) continue
            tracks.add(Track(c.x, c.y, c.w, c.h, c.level, nextTrackId++))
        }
        // An object seen on only one tick is probably real but unproven, so it
        // is kept just long enough to draw a box, not for a second and a half.
        tracks.removeAll {
            now - it.seen > if (it.hits >= MIN_HITS) TRACK_MS else UNCONFIRMED_MS
        }
        while (tracks.size > 16) tracks.removeAt(0)
        // Ids are only meant to tell apart the boxes on screen now, so start
        // again at 1 once the last object has gone. Never reset while tracks
        // remain, or a live one could collide with a freshly issued id.
        if (tracks.isEmpty()) nextTrackId = 1
        // A reasonably sized object is worth drawing on the first sighting;
        // small specks still need two ticks to prove they are not noise.
        val visible = tracks.filter { it.hits >= MIN_HITS || it.level >= FIRST_SIGHT_LEVEL }

        var nowActive = false
        val fired = ArrayList<Int>()
        val met = ArrayList<Int>()
        var biggestAny = 0
        var overall = 0
        val levels = StringBuilder()
        val rejectInfo = StringBuilder()
        val tickLevels = IntArray(zones.size)
        for (track in tracks) { track.zone = 0; track.firing = false }
        synchronized(zones) {
            for ((index, zone) in zones.withIndex()) {
                var biggest = 0
                var dominant: Track? = null
                for (track in visible) {
                    // A hit needs moving pixels inside the polygon. A box that
                    // merely clips the zone — a car's rectangle reaching over
                    // the verge — has none where it counts.
                    if (!inZone(track, zone.points, w, h)) continue
                    if (track.zone == 0) track.zone = index + 1
                    // Only a track that this tick's candidate still backs can
                    // give the zone a level. A lingering box is drawn, but it
                    // is no evidence of current motion, and single-tick specks
                    // (wind in foliage) never fire anything.
                    if (!track.fresh || track.hits < MIN_HITS) continue
                    if (track.level > biggest) {
                        biggest = track.level
                        dominant = track
                    }
                }
                // Trigger on the largest object in the zone, the same value
                // its meter shows. Otherwise a small fragment of a vehicle
                // could fire a zone the vehicle itself is too big for.
                val fires = biggest >= zone.sensitivity &&
                    (zone.max >= 100 || biggest <= zone.max)
                // Red means "would record": only the object that decided the
                // trigger gets marked, so an out-of-range vehicle cannot
                // leave a small fragment looking like a hit.
                if (dominant != null && fires) dominant.firing = true
                if (fires) met.add(index + 1)
                if (biggest > biggestAny) biggestAny = biggest
                zone.level = biggest
                tickLevels[index] = biggest
                if (biggest > overall) overall = biggest
                // Show why a zone ignored an object in the debug line: (<)
                // too small for the minimum, (>) too big for the maximum.
                val rejected = if (biggest <= 0) "" else when {
                    biggest < zone.sensitivity -> "(<)"
                    zone.max < 100 && biggest > zone.max -> "(>)"
                    else -> ""
                }
                if (rejected.isNotEmpty()) {
                    if (rejectInfo.isNotEmpty()) rejectInfo.append(' ')
                    rejectInfo.append("z${index + 1} $biggest$rejected")
                }
                if (levels.isNotEmpty()) levels.append(' ')
                levels.append("z${index + 1}=$biggest")
                if (enabled && fires) {
                    nowActive = true
                    if (now - lastTrigger > COOLDOWN_MS) {
                        lastTrigger = now
                        fired.add(index + 1)
                    }
                }
            }
        }
        synchronized(history) {
            history.addLast(Tick(now, tickLevels))
            while (history.isNotEmpty() && now - history.first().t > HISTORY_MS) history.removeFirst()
        }
        active = nowActive
        boxes = visible.map { t ->
            mapOf(
                "x" to round(t.x * 1000) / 1000f,
                "y" to round(t.y * 1000) / 1000f,
                "w" to round(t.w * 1000) / 1000f,
                "h" to round(t.h * 1000) / 1000f,
                "id" to t.id,
                "level" to t.level,
                "zone" to t.zone,
                "firing" to t.firing,
            )
        }
        record(result, biggestAny, false, levels.toString())
        // A tick that starts a recording is always worth a debug line, even
        // when the overall level did not rise. "match" means the zone's size
        // criteria were met; "trigger" means a recording actually started.
        if (overall - lastOverall > 2 || fired.isNotEmpty()) {
            synchronized(events) {
                events.addLast(
                    mapOf(
                        "t" to System.currentTimeMillis(),
                        "overall" to overall,
                        "changed" to result.changed,
                        "cells" to result.total,
                        "shift" to Math.round(result.shift).toInt(),
                        "peak" to Math.round(result.peak).toInt(),
                        "biggest" to biggestAny,
                        "rejected" to result.rejectedLight,
                        "zones" to levels.toString(),
                        "reject" to rejectInfo.toString(),
                        "match" to met.joinToString(","),
                        "trigger" to fired.joinToString(","),
                    ),
                )
                while (events.size > 40) events.removeFirst()
            }
        }
        lastOverall = overall
        if (fired.isNotEmpty()) {
            Log.i(TAG, "motion in zone ${fired.joinToString(", ")}")
            onTrigger?.invoke(fired.first(), jpeg)
        }
    }

    /** Is a new candidate a fragment sitting on top of a freshly seen object? */
    private fun overlapsFreshTrack(track: Track, c: Detection, now: Long): Boolean {
        if (now - track.seen > DUPLICATE_MS) return false
        return boxesIntersect(track.x, track.y, track.w, track.h, c.x, c.y, c.w, c.h)
    }

    /** Any shared area counts: fragments of one object tend to just touch. */
    private fun boxesIntersect(a: Detection, b: Detection): Boolean =
        boxesIntersect(a.x, a.y, a.w, a.h, b.x, b.y, b.w, b.h)

    private fun boxesIntersect(
        ax: Float, ay: Float, aw: Float, ah: Float,
        bx: Float, by: Float, bw: Float, bh: Float,
    ): Boolean = ax < bx + bw && bx < ax + aw && ay < by + bh && by < ay + ah

    /** Each zone's bounding box, for the low-battery detector path. */
    private fun zoneAreas(): List<Area> = synchronized(zones) {
        zones.mapNotNull { z ->
            if (z.points.isEmpty()) return@mapNotNull null
            var minX = 1.0
            var minY = 1.0
            var maxX = 0.0
            var maxY = 0.0
            for (p in z.points) {
                minX = min(minX, p.first)
                minY = min(minY, p.second)
                maxX = max(maxX, p.first)
                maxY = max(maxY, p.second)
            }
            if (maxX - minX <= 0.0 || maxY - minY <= 0.0) return@mapNotNull null
            Area(minX.toFloat(), minY.toFloat(), (maxX - minX).toFloat(), (maxY - minY).toFloat())
        }
    }

    /**
     * Does the object put enough moving pixels inside the polygon to count as
     * being in it? [fw]/[fh] are the analysis frame's size, matching the
     * [Track.mask] crop's coordinates.
     *
     * The grid detector has no mask; its blob centre is the only evidence
     * available, and that is what it gets.
     */
    private fun inZone(
        t: Track,
        points: List<Pair<Double, Double>>,
        fw: Int,
        fh: Int,
    ): Boolean {
        val mask = t.mask
        if (mask == null || t.maskW <= 0 || t.maskH <= 0 || fw <= 0 || fh <= 0) {
            return inside(points, t.x + t.w / 2.0, t.y + t.h / 2.0)
        }
        var hits = 0
        for (row in 0 until t.maskH) {
            val y = (t.maskY + row + 0.5) / fh
            val base = row * t.maskW
            for (col in 0 until t.maskW) {
                if (mask[base + col].toInt() and 0xFF == 0) continue
                val x = (t.maskX + col + 0.5) / fw
                if (!inside(points, x, y)) continue
                if (++hits >= ZONE_MIN_PIXELS) return true
            }
        }
        return false
    }

    private fun record(result: Analysis, biggest: Int, skip: Boolean, levels: String = "") {
        diagChanged = result.changed
        diagCells = result.total
        diagShift = Math.round(result.shift).toInt()
        diagPeak = Math.round(result.peak).toInt()
        diagBiggest = biggest
        diagSkip = skip
        diagRejected = result.rejectedLight
        val now = System.currentTimeMillis()
        if ((!skip && result.changed == 0) || now - lastDiagLog < 1000) return
        lastDiagLog = now
        Log.i(
            TAG,
            "motion tick: changed ${result.changed}/${result.total} shift $diagShift peak $diagPeak " +
                "biggest $biggest rejected $diagRejected${if (levels.isEmpty()) "" else " $levels"}" +
                (if (skip) " (skipped)" else ""),
        )
    }

    private fun inside(points: List<Pair<Double, Double>>, x: Double, y: Double): Boolean {
        var inside = false
        var j = points.size - 1
        for (i in points.indices) {
            val (xi, yi) = points[i]
            val (xj, yj) = points[j]
            if ((yi > y) != (yj > y) && x < (xj - xi) * (y - yi) / (yj - yi) + xi) inside = !inside
            j = i
        }
        return inside
    }
}
