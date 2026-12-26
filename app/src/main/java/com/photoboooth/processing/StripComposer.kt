package com.photoboooth.processing

import android.graphics.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class PhotoFilter(val label: String) { ORIGINAL("Original"), BW("B&W"), WARM("Warm"), COOL("Cool"), VINTAGE("Vintage") }

private fun PhotoFilter.matrix(): ColorMatrix = when (this) {
    PhotoFilter.ORIGINAL -> ColorMatrix()
    PhotoFilter.BW -> ColorMatrix().apply { setSaturation(0f) }
    PhotoFilter.WARM -> ColorMatrix().apply { setScale(1.12f, 1.03f, 0.88f, 1f) }
    PhotoFilter.COOL -> ColorMatrix().apply { setScale(0.9f, 1f, 1.15f, 1f) }
    PhotoFilter.VINTAGE -> ColorMatrix(floatArrayOf(
        .39f, .50f, .11f, 0f, 20f,
        .30f, .60f, .10f, 0f, 10f,
        .25f, .45f, .20f, 0f, 10f,
        0f, 0f, 0f, 1f, 0f))
}

/** Vertical strip of 3:4 cells. The source shots are never modified. */
fun composeStrip(shots: List<Bitmap>, filter: PhotoFilter): Bitmap {
    val w = 900
    val h = 1200
    val pad = 48
    val footer = 180
    val out = Bitmap.createBitmap(w + pad * 2, shots.size * (h + pad) + pad + footer, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    canvas.drawColor(Color.rgb(255, 214, 228))
    val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply { colorFilter = ColorMatrixColorFilter(filter.matrix()) }
    shots.forEachIndexed { i, shot ->
        val cropW = minOf(shot.width, shot.height * w / h)
        val cropH = minOf(shot.height, shot.width * h / w)
        val left = (shot.width - cropW) / 2
        val top = (shot.height - cropH) / 2
        val y = pad + i * (h + pad)
        canvas.drawBitmap(shot, Rect(left, top, left + cropW, top + cropH), Rect(pad, y, pad + w, y + h), paint)
    }
    val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(35, 28, 40)
        textAlign = Paint.Align.CENTER
        textSize = 72f
        typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    }
    canvas.drawText("PhotoBoooth", out.width / 2f, out.height - 100f, text)
    text.textSize = 40f
    canvas.drawText(SimpleDateFormat("dd.MM.yyyy", Locale.US).format(Date()), out.width / 2f, out.height - 40f, text)
    return out
}
