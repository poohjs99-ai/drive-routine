package com.driveroutine.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.os.Handler
import android.os.Looper
import android.util.LruCache
import android.view.View
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.tan

/** A small OpenStreetMap preview with the place's pin and its radius. */
class MiniMap(context: Context, private val night: Boolean, private val accent: Int) : View(context) {
    private var lat = Double.NaN
    private var lng = Double.NaN
    private var radiusM = 200
    private var zoom = 16
    private val tiles = mutableMapOf<String, Bitmap?>()
    private val main = Handler(Looper.getMainLooper())
    private val density = resources.displayMetrics.density

    private val tilePaint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
        if (night) colorFilter = ColorMatrixColorFilter(ColorMatrix(floatArrayOf(
            // Inverted and dimmed, so the map sits quietly on a dark page.
            -0.75f, 0f, 0f, 0f, 215f,
            0f, -0.75f, 0f, 0f, 215f,
            0f, 0f, -0.72f, 0f, 215f,
            0f, 0f, 0f, 1f, 0f,
        )))
    }
    private val bg = Paint().apply { color = if (night) Color.parseColor("#26272B") else Color.parseColor("#ECECE6") }
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2 * density; color = accent }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = (accent and 0x00FFFFFF) or (0x2E shl 24) }
    private val pin = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E5484D") }
    private val pinDot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    private val credit = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 9 * density; color = if (night) Color.parseColor("#B0B0B0") else Color.parseColor("#555555")
    }
    private val creditBg = Paint().apply { color = if (night) 0xAA000000.toInt() else 0xAAFFFFFF.toInt() }
    private val clip = Path()

    fun show(lat: Double, lng: Double, radius: Int) {
        this.lat = lat; this.lng = lng; radiusM = radius
        invalidate()
    }

    private fun metersPerPixel(z: Int) = 156543.03392 * cos(lat * PI / 180) / (1 shl z)

    /** World pixel position of the place at zoom [z]. */
    private fun world(z: Int): Pair<Double, Double> {
        val n = 256.0 * (1 shl z)
        val x = (lng + 180) / 360 * n
        val latR = lat * PI / 180
        val y = (1 - ln(tan(latR) + 1 / cos(latR)) / PI) / 2 * n
        return x to y
    }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        clip.reset(); clip.addRoundRect(RectF(0f, 0f, w, h), 14 * density, 14 * density, Path.Direction.CW)
        c.save(); c.clipPath(clip)
        c.drawRect(0f, 0f, w, h, bg)
        if (lat.isNaN()) { c.restore(); return }

        // Tiles are drawn at 1 tile pixel = [scale] screen pixels; pick the zoom where the circle fits.
        val scale = density
        zoom = (18 downTo 10).firstOrNull { z -> radiusM / metersPerPixel(z) * scale < h * 0.36 } ?: 10
        val (wx, wy) = world(zoom)
        val left = wx - w / 2 / scale; val top = wy - h / 2 / scale
        val maxTile = (1 shl zoom) - 1
        for (tx in floor(left / 256).toInt()..floor((left + w / scale) / 256).toInt()) {
            for (ty in floor(top / 256).toInt()..floor((top + h / scale) / 256).toInt()) {
                if (ty < 0 || ty > maxTile) continue
                val bmp = tile(zoom, ((tx % (maxTile + 1)) + maxTile + 1) % (maxTile + 1), ty) ?: continue
                val dx = ((tx * 256 - left) * scale).toFloat(); val dy = ((ty * 256 - top) * scale).toFloat()
                c.drawBitmap(bmp, null, RectF(dx, dy, dx + 256 * scale, dy + 256 * scale), tilePaint)
            }
        }

        val cx = w / 2; val cy = h / 2
        val r = (radiusM / metersPerPixel(zoom) * scale).toFloat()
        c.drawCircle(cx, cy, r, fill)
        c.drawCircle(cx, cy, r, ring)
        // Pin: a drop whose tip sits on the place.
        val pr = 9 * density
        c.drawCircle(cx, cy - pr * 1.6f, pr, pin)
        c.drawPath(Path().apply {
            moveTo(cx - pr * 0.82f, cy - pr * 1.1f); lineTo(cx + pr * 0.82f, cy - pr * 1.1f); lineTo(cx, cy); close()
        }, pin)
        c.drawCircle(cx, cy - pr * 1.6f, pr * 0.38f, pinDot)

        val text = "© OpenStreetMap"
        val tw = credit.measureText(text)
        c.drawRect(w - tw - 10 * density, h - 14 * density, w, h, creditBg)
        c.drawText(text, w - tw - 5 * density, h - 4 * density, credit)
        c.restore()
    }

    private fun tile(z: Int, x: Int, y: Int): Bitmap? {
        val key = "$z/$x/$y"
        cache.get(key)?.let { return it }
        if (key in tiles) return tiles[key]
        tiles[key] = null
        thread {
            val bmp = try {
                val conn = URL("https://tile.openstreetmap.org/$key.png").openConnection() as HttpURLConnection
                conn.setRequestProperty("User-Agent", "MyRoutine-Android/${BuildConfig.VERSION_NAME}")
                conn.connectTimeout = 8000; conn.readTimeout = 8000
                try { conn.inputStream.use { BitmapFactory.decodeStream(it) } } finally { conn.disconnect() }
            } catch (e: Exception) { null }
            if (bmp != null) main.post { cache.put(key, bmp); tiles[key] = bmp; invalidate() }
        }
        return null
    }

    companion object {
        /** Tiles shared between screens so reopening the editor doesn't download them again. */
        private val cache = LruCache<String, Bitmap>(24)
    }
}
