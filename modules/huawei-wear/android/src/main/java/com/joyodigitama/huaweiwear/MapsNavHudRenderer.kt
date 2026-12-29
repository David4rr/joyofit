package com.joyodigitama.huaweiwear

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import java.io.ByteArrayOutputStream
import java.util.Locale
import kotlin.math.min

/** Encoded full-screen HUD frame ready for `PhotoFaceOps.save` (PNG + RLE `.bin`). */
internal class RenderedHudFrame(
  val width: Int,
  val height: Int,
  val pixels: IntArray,
  val png: ByteArray,
  val bin: ByteArray,
)

/**
 * Draws a pixel-perfect full-screen Nothing-OS navigation HUD at the Band's native resolution
 * (e.g. `194 x 368` on Huawei Band 10) optimized for AMOLED contrast and tiny RLE `.bin` size.
 *
 * Layout leaves the top ~21% clear black for the Band's built-in Gallery clock overlay so time
 * never collides with the 9x9 circular LED dot-matrix arrow, distance telemetry, or road label.
 */
internal object MapsNavHudRenderer {
  private const val BG_BLACK = 0xFF000000.toInt()
  private const val DOT_LIT = 0xFFFFFFFF.toInt()
  private const val DOT_DIM = 0xFF222228.toInt()
  private const val NOTHING_RED = 0xFFD71921.toInt()
  private const val TEXT_MAIN = 0xFFFFFFFF.toInt()
  private const val TEXT_MUTED = 0xFFB8B8C4.toInt()
  private const val DIVIDER_DOT = 0xFF3A3A44.toInt()

  fun render(
    nav: ParsedMapsNav,
    width: Int,
    height: Int,
    format: PhotoBin.Format,
    languageTag: String,
  ): RenderedHudFrame {
    require(width in 64..1024 && height in 64..1024) { "Unsupported HUD screen size ${width}x$height" }

    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val pixels = IntArray(width * height)
    try {
      drawFrame(Canvas(bitmap), nav, width, height, languageTag)
      bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

      val pngOut = ByteArrayOutputStream(4096)
      bitmap.compress(Bitmap.CompressFormat.PNG, 100, pngOut)
      val bin = PhotoBin.encode(pixels, width, height, format)
      return RenderedHudFrame(width, height, pixels, pngOut.toByteArray(), bin)
    } finally {
      bitmap.recycle()
    }
  }

  private fun drawFrame(canvas: Canvas, nav: ParsedMapsNav, w: Int, h: Int, languageTag: String) {
    canvas.drawColor(BG_BLACK)

    val isIndonesian = languageTag.lowercase(Locale.ROOT).startsWith("id") ||
      languageTag.lowercase(Locale.ROOT).startsWith("in")
    val wf = w.toFloat()
    val hf = h.toFloat()
    val padX = wf * 0.08f

    // Subtle Nothing telemetry tag sitting cleanly below the Band's built-in top clock area.
    val tagY = hf * 0.24f
    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    dotPaint.color = NOTHING_RED
    canvas.drawCircle(padX + wf * 0.03f, tagY - wf * 0.025f, wf * 0.022f, dotPaint)

    val tagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = TEXT_MUTED
      typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
      textSize = (wf * 0.068f).coerceAtLeast(11f)
      letterSpacing = 0.14f
    }
    canvas.drawText("GMAPS", padX + wf * 0.08f, tagY, tagPaint)

    // 9x9 circular Nothing Glyph Matrix centered in the hero region (28% .. 66% height).
    val matrix = MapsNavPatterns.FULLSCREEN_GLYPH.getValue(nav.direction)
    val rows = matrix.size
    val cols = matrix.first().length
    val maxGridW = wf - padX * 2f
    val maxGridH = hf * 0.37f
    val cell = min(maxGridW / cols, maxGridH / rows)
    val radius = cell * 0.36f
    val gridW = cell * cols
    val gridH = cell * rows
    val startX = (wf - gridW) * 0.5f
    val startY = hf * 0.285f + (maxGridH - gridH) * 0.5f

    // Crisp un-antialiased circles keep horizontal RGB565 RLE runs ultra compact on high-DPI AMOLED.
    val ledPaint = Paint().apply { style = Paint.Style.FILL }
    for (r in 0 until rows) {
      val row = matrix[r]
      val cy = startY + r * cell + cell * 0.5f
      for (c in 0 until cols) {
        ledPaint.color = when (row[c]) {
          '#' -> DOT_LIT
          '!' -> NOTHING_RED
          else -> DOT_DIM
        }
        val cx = startX + c * cell + cell * 0.5f
        canvas.drawCircle(cx, cy, radius, ledPaint)
      }
    }

    // Distance & uppercase action label below the matrix.
    val distText = nav.distanceText?.uppercase(Locale.ROOT)
    val actionText = hudActionLabel(nav.direction, nav.roundabout, isIndonesian)
    val centerX = wf * 0.5f

    val distPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = TEXT_MAIN
      typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
      textAlign = Paint.Align.CENTER
      textSize = (wf * 0.185f).coerceAtLeast(24f)
    }
    val actionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = if (nav.direction == MapsDirection.ARRIVE) NOTHING_RED else TEXT_MUTED
      typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
      textAlign = Paint.Align.CENTER
      textSize = (wf * 0.088f).coerceAtLeast(13f)
      letterSpacing = 0.08f
    }

    val textBlockTop = hf * 0.745f
    if (distText != null && nav.direction != MapsDirection.ARRIVE) {
      drawFittedCentered(canvas, distText, centerX, textBlockTop, wf - padX * 1.5f, distPaint)
      drawFittedCentered(canvas, actionText, centerX, textBlockTop + hf * 0.062f, wf - padX * 1.5f, actionPaint)
    } else {
      drawFittedCentered(canvas, actionText, centerX, textBlockTop + hf * 0.015f, wf - padX * 1.5f, distPaint)
    }

    // Dotted Nothing divider + street name strip along the bottom.
    val divY = hf * 0.845f
    ledPaint.color = DIVIDER_DOT
    val dotStep = (wf - padX * 2f) / 14f
    for (i in 0..14) {
      canvas.drawCircle(padX + i * dotStep, divY, 1.8f, ledPaint)
    }

    if (nav.road.isNotEmpty()) {
      val roadPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = TEXT_MAIN
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        textAlign = Paint.Align.CENTER
        textSize = (wf * 0.082f).coerceAtLeast(12f)
      }
      val lines = wrapRoad(nav.road, wf - padX * 1.6f, roadPaint)
      val firstLineY = hf * 0.905f
      val lineGap = roadPaint.textSize * 1.25f
      lines.take(2).forEachIndexed { idx, line ->
        canvas.drawText(line, centerX, firstLineY + idx * lineGap, roadPaint)
      }
    }
  }

  private fun drawFittedCentered(canvas: Canvas, text: String, cx: Float, y: Float, maxW: Float, paint: Paint) {
    val measured = paint.measureText(text)
    if (measured > maxW && measured > 0f) {
      val scaled = Paint(paint).apply { textSize = paint.textSize * (maxW / measured) }
      canvas.drawText(text, cx, y, scaled)
    } else {
      canvas.drawText(text, cx, y, paint)
    }
  }

  private fun wrapRoad(road: String, maxW: Float, paint: Paint): List<String> {
    if (paint.measureText(road) <= maxW) return listOf(road)
    val words = road.split(' ')
    val line1 = StringBuilder()
    var idx = 0
    while (idx < words.size) {
      val candidate = if (line1.isEmpty()) words[idx] else "$line1 ${words[idx]}"
      if (paint.measureText(candidate) <= maxW || line1.isEmpty()) {
        line1.clear().append(candidate)
        idx++
      } else {
        break
      }
    }
    if (idx >= words.size) return listOf(clipToWidth(line1.toString(), maxW, paint))
    val rest = words.subList(idx, words.size).joinToString(" ")
    return listOf(clipToWidth(line1.toString(), maxW, paint), clipToWidth(rest, maxW, paint))
  }

  private fun clipToWidth(text: String, maxW: Float, paint: Paint): String {
    if (paint.measureText(text) <= maxW) return text
    var end = text.length
    while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxW) end--
    return text.substring(0, end).trimEnd() + "…"
  }

  private fun hudActionLabel(direction: MapsDirection, roundabout: Boolean, indonesian: Boolean): String {
    if (roundabout && direction != MapsDirection.ROUNDABOUT && direction != MapsDirection.ARRIVE) {
      val shortDir = hudActionLabel(direction, roundabout = false, indonesian = indonesian)
      return if (indonesian) "BUNDARAN · $shortDir" else "ROUNDABOUT · $shortDir"
    }
    return if (indonesian) {
      when (direction) {
        MapsDirection.STRAIGHT -> "LURUS"
        MapsDirection.LEFT -> "BELOK KIRI"
        MapsDirection.RIGHT -> "BELOK KANAN"
        MapsDirection.SLIGHT_LEFT -> "SERONG KIRI"
        MapsDirection.SLIGHT_RIGHT -> "SERONG KANAN"
        MapsDirection.U_TURN -> "PUTAR BALIK"
        MapsDirection.ROUNDABOUT -> "BUNDARAN"
        MapsDirection.ARRIVE -> "TIBA · TUJUAN"
      }
    } else {
      when (direction) {
        MapsDirection.STRAIGHT -> "STRAIGHT"
        MapsDirection.LEFT -> "TURN LEFT"
        MapsDirection.RIGHT -> "TURN RIGHT"
        MapsDirection.SLIGHT_LEFT -> "SLIGHT LEFT"
        MapsDirection.SLIGHT_RIGHT -> "SLIGHT RIGHT"
        MapsDirection.U_TURN -> "U-TURN"
        MapsDirection.ROUNDABOUT -> "ROUNDABOUT"
        MapsDirection.ARRIVE -> "ARRIVED"
      }
    }
  }
}
