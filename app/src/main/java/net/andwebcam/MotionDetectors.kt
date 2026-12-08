package net.andwebcam

import android.graphics.Bitmap
import android.util.Log
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round
import kotlin.math.sqrt

/**
 * What a frame analyser produces for one tick: candidate moving objects in
 * normalized frame coordinates, plus the numbers the debug pane shows.
 *
 * Both detectors work on the same small frame and return the same shape of
 * result, so zone matching, object tracking and triggering stay identical.
 */
class Detection(
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    /** Position on the zone slider's 0-100 "minimum object size" scale. */
    val level: Int,
    /**
     * The motion mask inside this object's box, row-major, at analysis
     * resolution, with [maskX]/[maskY] as its top-left in the analysis
     * frame. A zone is fired by the pixels that are actually moving inside
     * it rather than by the box that contains them: a car's box can clip a
     * footpath while the car itself never does. Null from the grid detector,
     * which has no mask; its blob centre is then the only evidence.
     */
    val mask: ByteArray? = null,
    val maskX: Int = 0,
    val maskY: Int = 0,
    val maskW: Int = 0,
    val maskH: Int = 0,
)

class Analysis(
    val candidates: List<Detection> = emptyList(),
    val changed: Int = 0,
    val total: Int = 0,
    val shift: Double = 0.0,
    val peak: Double = 0.0,
    val skip: Boolean = false,
    val rejectedLight: Int = 0,
)

/** A rectangle of the frame in normalized coordinates. */
class Area(val x: Float, val y: Float, val w: Float, val h: Float)

interface FrameDetector {
    val name: String
    val error: String?

    /**
     * [areas] is the power-saving request: when it is not empty the detector
     * may look only inside those rectangles. The grid ignores it; OpenCV
     * crops to them, which is much cheaper but cannot see anything outside
     * them - including an object arriving from just beyond a zone.
     */
    fun analyse(
        bitmap: Bitmap,
        grey: ByteArray,
        w: Int,
        h: Int,
        sensitivity: Int,
        areas: List<Area>,
    ): Analysis

    fun reset()
}

/**
 * The original detector: cell means against a running background, with the
 * frame-wide median removed to survive exposure steps. Blobs of cells become
 * objects. Kept as the default because it has no native dependency.
 */
class GridDetector : FrameDetector {
    override val name = "grid"
    override val error: String? = null

    private var bg: DoubleArray? = null
    private var gridW = 0
    private var gridH = 0

    override fun reset() {
        bg = null
        gridW = 0
        gridH = 0
    }

    override fun analyse(
        bitmap: Bitmap,
        grey: ByteArray,
        w: Int,
        h: Int,
        sensitivity: Int,
        areas: List<Area>,
    ): Analysis {
        val cells = Prefs.motionGrid.coerceIn(4, 160)
        val gw: Int
        val gh: Int
        if (w >= h) {
            gw = cells
            gh = max(2, round(cells * h.toFloat() / w).toInt())
        } else {
            gh = cells
            gw = max(2, round(cells * w.toFloat() / h).toInt())
        }
        val means = DoubleArray(gw * gh)
        val counts = IntArray(gw * gh)
        for (y in 0 until h) {
            val cy = min(gh - 1, y * gh / h)
            val row = cy * gw
            for (x in 0 until w) {
                val c = row + min(gw - 1, x * gw / w)
                means[c] = means[c] + (grey[y * w + x].toInt() and 0xFF)
                counts[c]++
            }
        }
        for (c in means.indices) if (counts[c] > 0) means[c] = means[c] / counts[c]

        var background = bg
        if (background == null || gridW != gw || gridH != gh || background.size != means.size) {
            bg = means
            gridW = gw
            gridH = gh
            return Analysis(total = means.size)
        }

        // The median of the frame's changes is the exposure step. Subtracting
        // it leaves local objects while removing a whole-frame brightness jump.
        val deltas = DoubleArray(means.size) { means[it] - background[it] }
        val sorted = deltas.copyOf()
        sorted.sort()
        val median = if (sorted.size % 2 == 1) {
            sorted[sorted.size / 2]
        } else {
            (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2.0
        }
        val threshold = 44.0 - sensitivity * 0.4
        val changed = BooleanArray(means.size)
        var changedCount = 0
        var peak = 0.0
        for (c in means.indices) {
            val d = kotlin.math.abs(deltas[c] - median)
            if (d > peak) peak = d
            changed[c] = d > threshold
            if (changed[c]) changedCount++
        }
        if (changedCount > means.size * 0.5) {
            bg = means.copyOf()
            return Analysis(total = means.size, changed = changedCount, shift = median, peak = peak, skip = true)
        }
        for (c in background.indices) background[c] += (means[c] - background[c]) / 32.0

        // 8-connected blobs of changed cells.
        val blobOf = IntArray(means.size) { -1 }
        val sizes = ArrayList<Int>()
        val boxes = ArrayList<IntArray>()  // minX, minY, maxX, maxY per blob
        for (start in means.indices) {
            if (!changed[start] || blobOf[start] >= 0) continue
            val id = sizes.size
            var size = 0
            var minX = gw
            var minY = gh
            var maxX = -1
            var maxY = -1
            val stack = ArrayDeque<Int>()
            stack.add(start)
            blobOf[start] = id
            while (stack.isNotEmpty()) {
                val c = stack.removeLast()
                size++
                val cx = c % gw
                val cy = c / gw
                minX = min(minX, cx); maxX = max(maxX, cx)
                minY = min(minY, cy); maxY = max(maxY, cy)
                for (dy in -1..1) for (dx in -1..1) {
                    if (dx == 0 && dy == 0) continue
                    val nx = cx + dx
                    val ny = cy + dy
                    if (nx < 0 || ny < 0 || nx >= gw || ny >= gh) continue
                    val n = ny * gw + nx
                    if (changed[n] && blobOf[n] < 0) {
                        blobOf[n] = id
                        stack.add(n)
                    }
                }
            }
            sizes.add(size)
            boxes.add(intArrayOf(minX, minY, maxX, maxY))
        }

        val maxBlob = max(4, gw * gh * 60 / 576)
        val out = ArrayList<Detection>()
        for ((id, size) in sizes.withIndex()) {
            if (size <= 0) continue
            val b = boxes[id]
            out.add(
                Detection(
                    x = b[0].toFloat() / gw,
                    y = b[1].toFloat() / gh,
                    w = (b[2] - b[0] + 1).toFloat() / gw,
                    h = (b[3] - b[1] + 1).toFloat() / gh,
                    level = (size * 100 / maxBlob).coerceIn(0, 100),
                )
            )
        }
        return Analysis(out, changedCount, means.size, median, peak)
    }
}

/**
 * OpenCV detector: real connected components after morphology, plus a
 * texture-preservation test that tells illumination changes from objects.
 *
 * A reflection scales the surface's existing texture, so the crop inside the
 * candidate still correlates strongly with the background crop. A moving
 * object replaces that texture and correlates poorly. Bright reflections that
 * clip to flat white are rejected as low variance. The check is deliberately
 * conservative; the pane draws every candidate so it can be judged by eye.
 */
class CvDetector : FrameDetector {
    override val name = "opencv"

    private val loadError: String?
    private val mogLock = Any()

    private var mog: org.opencv.video.BackgroundSubtractor? = null
    private var bg: FloatArray? = null
    private var bgW = 0
    private var bgH = 0
    private var threshold = 16.0
    private var lastSensitivity = -1

    init {
        loadError = try {
            System.loadLibrary("opencv_java4")
            null
        } catch (e: Throwable) {
            Log.w(TAG, "OpenCV native library unavailable: ${e.message}")
            "OpenCV is unavailable: ${e.message}"
        }
    }

    override val error: String? get() = loadError

    /** Per-zone models for the low-battery path; rebuilt when the boxes change. */
    private class RegionModel(val w: Int, val h: Int) {
        var mog: org.opencv.video.BackgroundSubtractor? = null
        var lastSensitivity = -1
        var bg: FloatArray? = null
        var cur: FloatArray? = null
        var bytes: ByteArray? = null
    }

    private class RegionResult(
        val detections: List<Detection>,
        val changed: Int,
        val total: Int,
        val peak: Double,
        val delta: Double,
        val rejected: Int,
        val skip: Boolean = false,
    )

    private var regionKey = ""
    private var regions: List<RegionModel> = emptyList()

    override fun reset() {
        synchronized(mogLock) {
            bg = null
            bgW = 0
            bgH = 0
            mog = null
            lastSensitivity = -1
            regionKey = ""
            regions = emptyList()
        }
    }

    private fun newMog(sensitivity: Int) {
        mog = makeMog(sensitivity)
        lastSensitivity = sensitivity
    }

    /** A fresh model; higher sensitivity means a lower difference is enough. */
    private fun makeMog(sensitivity: Int): org.opencv.video.BackgroundSubtractor {
        threshold = (40 - sensitivity * 0.28).coerceIn(8.0, 40.0)
        return org.opencv.video.Video.createBackgroundSubtractorMOG2(400, threshold, true)
    }

    /**
     * The motion pixels inside one contour's box. A zone is judged on these,
     * not on the box, so the empty space inside a bounding rectangle — the
     * verge beside a car, the gap between swaying branches — cannot fire it.
     */
    private fun cropMask(mask: org.opencv.core.Mat, x: Int, y: Int, w: Int, h: Int): ByteArray {
        val out = ByteArray(w * h)
        val sub = mask.submat(y, y + h, x, x + w)
        try {
            sub.get(0, 0, out)
        } finally {
            sub.release()
        }
        return out
    }

    override fun analyse(
        bitmap: Bitmap,
        grey: ByteArray,
        w: Int,
        h: Int,
        sensitivity: Int,
        areas: List<Area>,
    ): Analysis {
        val err = loadError
        if (err != null) return Analysis(skip = true)
        if (areas.isNotEmpty()) return analyseAreas(grey, w, h, sensitivity, areas)
        val n = w * h
        val cur = FloatArray(n) { (grey[it].toInt() and 0xFF).toFloat() }

        var background = bg
        if (background == null || bgW != w || bgH != h || background.size != n) {
            bg = cur
            bgW = w
            bgH = h
            synchronized(mogLock) { newMog(sensitivity) }
            return Analysis(total = n)
        }

        val rgba = org.opencv.core.Mat()
        val gmat = org.opencv.core.Mat()
        val mask = org.opencv.core.Mat()
        val opened = org.opencv.core.Mat()
        val cleaned = org.opencv.core.Mat()
        val closed = org.opencv.core.Mat()
        val contours = ArrayList<org.opencv.core.MatOfPoint>()
        val hierarchy = org.opencv.core.Mat()
        // A 2x2 opening preserves thin, distant silhouettes that a 3x3 one
        // erases completely; dilate back with 3x3 to rejoin the pieces.
        val openKernel = org.opencv.imgproc.Imgproc.getStructuringElement(
            org.opencv.imgproc.Imgproc.MORPH_ELLIPSE, org.opencv.core.Size(2.0, 2.0)
        )
        val dilateKernel = org.opencv.imgproc.Imgproc.getStructuringElement(
            org.opencv.imgproc.Imgproc.MORPH_ELLIPSE, org.opencv.core.Size(3.0, 3.0)
        )
        // Thin flower stems cut an object into side-by-side pieces. A wide,
        // shallow closing bridges those horizontal gaps without joining
        // objects that are separated vertically. It is kept short (5 px): a
        // 9 px kernel also chains a row of independent specks — leaves
        // swaying in the wind — into one contour whose bounding box spans
        // ground where nothing is moving.
        val closeKernel = org.opencv.imgproc.Imgproc.getStructuringElement(
            org.opencv.imgproc.Imgproc.MORPH_RECT, org.opencv.core.Size(5.0, 3.0)
        )
        try {
            val bmp = if (bitmap.config == Bitmap.Config.ARGB_8888) bitmap
            else bitmap.copy(Bitmap.Config.ARGB_8888, false)
            org.opencv.android.Utils.bitmapToMat(bmp, rgba)
            org.opencv.imgproc.Imgproc.cvtColor(rgba, gmat, org.opencv.imgproc.Imgproc.COLOR_RGBA2GRAY)

            synchronized(mogLock) {
                if (mog == null || lastSensitivity != sensitivity) newMog(sensitivity)
                mog!!.apply(gmat, mask)
            }
            // MOG2 paints shadow pixels 127. They are not objects.
            val bytes = ByteArray(n)
            mask.get(0, 0, bytes)
            var shadowCount = 0
            for (i in 0 until n) {
                val v = bytes[i].toInt() and 0xFF
                if (v == 127) { bytes[i] = 0; shadowCount++ }
            }
            mask.put(0, 0, bytes)

            var changed = 0
            for (i in 0 until n) if (bytes[i].toInt() and 0xFF != 0) changed++
            if (changed > n * 0.45) {
                // A scene cut or a big exposure step: reseat both models.
                synchronized(mogLock) { newMog(sensitivity) }
                bg = cur
                return Analysis(total = n, changed = changed, skip = true)
            }

            org.opencv.imgproc.Imgproc.morphologyEx(
                mask, opened, org.opencv.imgproc.Imgproc.MORPH_OPEN, openKernel
            )
            org.opencv.imgproc.Imgproc.dilate(opened, cleaned, dilateKernel)
            org.opencv.imgproc.Imgproc.morphologyEx(
                cleaned, closed, org.opencv.imgproc.Imgproc.MORPH_CLOSE, closeKernel
            )
            contours.clear()
            org.opencv.imgproc.Imgproc.findContours(
                closed, contours, hierarchy,
                org.opencv.imgproc.Imgproc.RETR_EXTERNAL,
                org.opencv.imgproc.Imgproc.CHAIN_APPROX_SIMPLE,
            )

            val gate = Prefs.motionLightGate
            // At the default sensitivity a distant car is only a few dozen
            // pixels at this size; an over-large minimum loses those entirely.
            // The floor has to be low enough for a person across the road:
            // ~15 px at sensitivity 92, ~6 px at 100, in a 320-wide frame.
            // Tiny blobs still need two ticks to become a visible box, so
            // the extra contours cost accuracy, not a shower of specks.
            val minArea = n * (0.0001 + (100 - sensitivity) * 0.00002)
            val maxArea = n * 0.12
            // The slider is logarithmic between the smallest detectable blob
            // and 12% of the frame. A linear area scale squeezed everything
            // from a speck to a distant car into the bottom ten points, so a
            // limit of 6 could not express "bigger than a vehicle".
            val levelSpan = ln(maxArea / minArea)
            val out = ArrayList<Detection>()
            var rejected = 0
            var peak = 0.0
            var sumDelta = 0.0
            for (i in 0 until n) {
                val d = kotlin.math.abs(cur[i] - background!![i])
                sumDelta += d
                if (d > peak) peak = d.toDouble()
            }
            for (c in contours) {
                val area = org.opencv.imgproc.Imgproc.contourArea(c)
                if (area < minArea) continue
                val r = org.opencv.imgproc.Imgproc.boundingRect(c)
                if (r.width < 3 || r.height < 3) continue
                if (r.width.toFloat() / r.height > 6f || r.height.toFloat() / r.width > 6f) continue
                if (area / (r.width * r.height).toDouble() < 0.25) continue
                if (gate && looksLikeLight(background!!, cur, w, h, r.x, r.y, r.width, r.height)) {
                    rejected++
                    continue
                }
                out.add(
                    Detection(
                        x = r.x.toFloat() / w,
                        y = r.y.toFloat() / h,
                        w = r.width.toFloat() / w,
                        h = r.height.toFloat() / h,
                        level = (100.0 * ln(max(area, minArea) / minArea) / levelSpan)
                            .toInt().coerceIn(1, 100),
                        // The pixels this box is standing on, so a zone can be
                        // judged by them instead of by the box's extent.
                        mask = cropMask(closed, r.x, r.y, r.width, r.height),
                        maskX = r.x,
                        maskY = r.y,
                        maskW = r.width,
                        maskH = r.height,
                    )
                )
            }
            // Slow background absorption: somebody standing still becomes
            // scenery in a few tens of seconds and a recording can end.
            for (i in 0 until n) background!![i] += (cur[i] - background!![i]) / 24f
            return Analysis(out, changed, n, sumDelta / n, peak, false, rejected + shadowCount)
        } finally {
            rgba.release(); gmat.release(); mask.release()
            opened.release(); cleaned.release(); closed.release(); hierarchy.release()
            openKernel.release(); dilateKernel.release(); closeKernel.release()
            contours.forEach { it.release() }
        }
    }

    /**
     * The low-battery path: the same detection run on each zone's bounding
     * box instead of the whole frame, straight from the grey bytes (no RGBA
     * copy, no bitmap). Each box keeps its own background, so a tree just
     * outside a zone cannot teach the model that the zone is empty.
     *
     * It cannot see an object coming from outside a zone until it is inside,
     * which is why it is only used while the level is low: the boxes on the
     * pane stop matching what the full-frame run would show.
     */
    private fun analyseAreas(
        grey: ByteArray,
        fw: Int,
        fh: Int,
        sensitivity: Int,
        areas: List<Area>,
    ): Analysis {
        val boxes = areas.mapNotNull { a ->
            val x0 = (a.x * fw).toInt().coerceIn(0, fw - 1)
            val y0 = (a.y * fh).toInt().coerceIn(0, fh - 1)
            val x1 = ((a.x + a.w) * fw).toInt().coerceIn(x0 + 1, fw)
            val y1 = ((a.y + a.h) * fh).toInt().coerceIn(y0 + 1, fh)
            if (x1 - x0 < 8 || y1 - y0 < 8) null else intArrayOf(x0, y0, x1, y1)
        }
        if (boxes.isEmpty()) return Analysis(total = fw * fh)

        val key = boxes.joinToString(";") { "${it[0]},${it[1]},${it[2]},${it[3]}" }
        if (key != regionKey || regions.size != boxes.size) {
            regionKey = key
            regions = boxes.map { RegionModel(it[2] - it[0], it[3] - it[1]) }
        }

        val out = ArrayList<Detection>()
        var changed = 0
        var total = 0
        var rejected = 0
        var peak = 0.0
        var delta = 0.0
        for ((i, box) in boxes.withIndex()) {
            val r = analyseRegion(regions[i], box, grey, fw, fh, sensitivity)
            changed += r.changed
            total += r.total
            rejected += r.rejected
            delta += r.delta
            if (r.peak > peak) peak = r.peak
            if (r.skip) {
                // A scene cut in one box: drop every model so the next tick
                // compares like with like, as the full-frame path does.
                regions = emptyList()
                regionKey = ""
                return Analysis(total = total, changed = changed, skip = true)
            }
            out.addAll(r.detections)
        }
        return Analysis(out, changed, total, 0.0, peak, false, rejected)
    }

    private fun analyseRegion(
        model: RegionModel,
        box: IntArray,
        grey: ByteArray,
        fw: Int,
        fh: Int,
        sensitivity: Int,
    ): RegionResult {
        val x0 = box[0]
        val y0 = box[1]
        val w = model.w
        val h = model.h
        val n = w * h
        val bytes = model.bytes ?: ByteArray(n).also { model.bytes = it }
        for (row in 0 until h) {
            System.arraycopy(grey, (y0 + row) * fw + x0, bytes, row * w, w)
        }
        val cur = model.cur ?: FloatArray(n).also { model.cur = it }
        for (i in 0 until n) cur[i] = (bytes[i].toInt() and 0xFF).toFloat()

        var background = model.bg
        if (background == null || background.size != n) {
            model.bg = cur.copyOf()
            model.mog = makeMog(sensitivity)
            model.lastSensitivity = sensitivity
            return RegionResult(emptyList(), 0, n, 0.0, 0.0, 0)
        }
        if (model.mog == null || model.lastSensitivity != sensitivity) {
            model.mog = makeMog(sensitivity)
            model.lastSensitivity = sensitivity
        }

        val gmat = org.opencv.core.Mat(h, w, org.opencv.core.CvType.CV_8UC1)
        val mask = org.opencv.core.Mat()
        val opened = org.opencv.core.Mat()
        val cleaned = org.opencv.core.Mat()
        val closed = org.opencv.core.Mat()
        val contours = ArrayList<org.opencv.core.MatOfPoint>()
        val hierarchy = org.opencv.core.Mat()
        val openKernel = org.opencv.imgproc.Imgproc.getStructuringElement(
            org.opencv.imgproc.Imgproc.MORPH_ELLIPSE, org.opencv.core.Size(2.0, 2.0)
        )
        val dilateKernel = org.opencv.imgproc.Imgproc.getStructuringElement(
            org.opencv.imgproc.Imgproc.MORPH_ELLIPSE, org.opencv.core.Size(3.0, 3.0)
        )
        val closeKernel = org.opencv.imgproc.Imgproc.getStructuringElement(
            org.opencv.imgproc.Imgproc.MORPH_RECT, org.opencv.core.Size(5.0, 3.0)
        )
        try {
            gmat.put(0, 0, bytes)
            synchronized(mogLock) { model.mog!!.apply(gmat, mask) }
            mask.get(0, 0, bytes)
            var shadowCount = 0
            for (i in 0 until n) {
                val v = bytes[i].toInt() and 0xFF
                if (v == 127) { bytes[i] = 0; shadowCount++ }
            }
            mask.put(0, 0, bytes)

            var changed = 0
            for (i in 0 until n) if (bytes[i].toInt() and 0xFF != 0) changed++
            if (changed > n * 0.45) {
                model.mog = makeMog(sensitivity)
                return RegionResult(emptyList(), changed, n, 0.0, 0.0, shadowCount, skip = true)
            }

            org.opencv.imgproc.Imgproc.morphologyEx(
                mask, opened, org.opencv.imgproc.Imgproc.MORPH_OPEN, openKernel
            )
            org.opencv.imgproc.Imgproc.dilate(opened, cleaned, dilateKernel)
            org.opencv.imgproc.Imgproc.morphologyEx(
                cleaned, closed, org.opencv.imgproc.Imgproc.MORPH_CLOSE, closeKernel
            )
            contours.clear()
            org.opencv.imgproc.Imgproc.findContours(
                closed, contours, hierarchy,
                org.opencv.imgproc.Imgproc.RETR_EXTERNAL,
                org.opencv.imgproc.Imgproc.CHAIN_APPROX_SIMPLE,
            )

            val gate = Prefs.motionLightGate
            // Areas are compared against the whole frame's scale, so an
            // object's level means the same here as it does in the full run.
            val full = fw.toFloat() * fh
            val minArea = full * (0.0001 + (100 - sensitivity) * 0.00002)
            val maxArea = full * 0.12
            val levelSpan = ln(maxArea / minArea)
            val out = ArrayList<Detection>()
            var rejected = shadowCount
            var peak = 0.0
            var sumDelta = 0.0
            for (i in 0 until n) {
                val d = kotlin.math.abs(cur[i] - background!![i])
                sumDelta += d
                if (d > peak) peak = d.toDouble()
            }
            for (c in contours) {
                val area = org.opencv.imgproc.Imgproc.contourArea(c)
                if (area < minArea) continue
                val r = org.opencv.imgproc.Imgproc.boundingRect(c)
                if (r.width < 3 || r.height < 3) continue
                if (r.width.toFloat() / r.height > 6f || r.height.toFloat() / r.width > 6f) continue
                if (area / (r.width * r.height).toDouble() < 0.25) continue
                if (gate && looksLikeLight(background!!, cur, w, h, r.x, r.y, r.width, r.height)) {
                    rejected++
                    continue
                }
                out.add(
                    Detection(
                        x = (x0 + r.x).toFloat() / fw,
                        y = (y0 + r.y).toFloat() / fh,
                        w = r.width.toFloat() / fw,
                        h = r.height.toFloat() / fh,
                        level = (100.0 * ln(max(area, minArea) / minArea) / levelSpan)
                            .toInt().coerceIn(1, 100),
                        mask = cropMask(closed, r.x, r.y, r.width, r.height),
                        maskX = x0 + r.x,
                        maskY = y0 + r.y,
                        maskW = r.width,
                        maskH = r.height,
                    )
                )
            }
            for (i in 0 until n) background!![i] += (cur[i] - background!![i]) / 24f
            return RegionResult(out, changed, n, peak, sumDelta, rejected)
        } finally {
            gmat.release(); mask.release(); opened.release(); cleaned.release(); closed.release()
            hierarchy.release()
            openKernel.release(); dilateKernel.release(); closeKernel.release()
            contours.forEach { it.release() }
        }
    }

    /**
     * Correlation of the mean-centred crops. Illumination scales the surface
     * pattern, so the shapes still line up; a different object does not.
     * A clipped white reflection has almost no texture of its own and is also
     * treated as light, provided the background behind it had texture.
     */
    private fun looksLikeLight(
        bg: FloatArray, cur: FloatArray, w: Int, h: Int,
        x: Int, y: Int, bw: Int, bh: Int,
    ): Boolean {
        val x0 = max(0, x); val y0 = max(0, y)
        val x1 = min(w, x + bw); val y1 = min(h, y + bh)
        if (x1 - x0 < 4 || y1 - y0 < 4) return false
        var count = 0
        var sb = 0.0; var sc = 0.0
        for (yy in y0 until y1 step 2) for (xx in x0 until x1 step 2) {
            val i = yy * w + xx
            sb += bg[i]; sc += cur[i]; count++
        }
        if (count < 12) return false
        val mb = sb / count; val mc = sc / count
        var vb = 0.0; var vc = 0.0; var cov = 0.0
        for (yy in y0 until y1 step 2) for (xx in x0 until x1 step 2) {
            val i = yy * w + xx
            val a = bg[i] - mb
            val b = cur[i] - mc
            vb += a * a; vc += b * b; cov += a * b
        }
        if (vb < 1.0) return false  // a flat background: compare normally
        if (vc < vb * 0.15) {
            // A flat crop is only a clipped reflection if it is brighter than
            // what was behind it *and* has saturated pixels. Smooth clothing
            // is flat too, and calling it "light" made pedestrians and
            // cyclists disappear.
            if (mc <= mb + 12) return false
            var hot = 0
            for (yy in y0 until y1 step 2) for (xx in x0 until x1 step 2) {
                if (cur[yy * w + xx] >= 235f) hot++
            }
            return hot * 4 >= count
        }
        val corr = cov / sqrt(vb * vc)
        return corr > 0.55
    }

    private companion object {
        const val TAG = "andWebCam"
    }
}
