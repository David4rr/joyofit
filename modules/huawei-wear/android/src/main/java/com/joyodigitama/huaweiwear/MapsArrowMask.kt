package com.joyodigitama.huaweiwear

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

/**
 * Pure-JVM foreground mask and topology helpers for 48x48 Google Maps navigation icons.
 * Separates transparent or solid-badge icons into binary masks and detects roundabout rings
 * and U-turn top arches.
 */
internal object MapsArrowMask {
  const val GRID_SIZE = 48

  /** Extracts a binary foreground mask from a 48x48 ARGB buffer, returning null if blank or solid. */
  fun extractForeground(argb: IntArray): BooleanArray? {
    if (argb.size != GRID_SIZE * GRID_SIZE) return null

    var borderCount = 0
    var transparentBorder = 0
    var sumR = 0L
    var sumG = 0L
    var sumB = 0L

    for (y in 0 until GRID_SIZE) {
      for (x in 0 until GRID_SIZE) {
        if (x < 2 || x >= GRID_SIZE - 2 || y < 2 || y >= GRID_SIZE - 2) {
          val px = argb[y * GRID_SIZE + x]
          val a = (px ushr 24) and 0xFF
          borderCount++
          if (a < 32) {
            transparentBorder++
          } else {
            sumR += (px ushr 16) and 0xFF
            sumG += (px ushr 8) and 0xFF
            sumB += px and 0xFF
          }
        }
      }
    }

    val fg = BooleanArray(argb.size)
    var fgCount = 0
    val useAlpha = transparentBorder * 10 >= borderCount * 6

    if (useAlpha) {
      for (i in argb.indices) {
        if (((argb[i] ushr 24) and 0xFF) >= 112) {
          fg[i] = true
          fgCount++
        }
      }
    } else {
      val opaqueBorder = max(1, borderCount - transparentBorder)
      val bgR = (sumR / opaqueBorder).toInt()
      val bgG = (sumG / opaqueBorder).toInt()
      val bgB = (sumB / opaqueBorder).toInt()
      for (i in argb.indices) {
        val px = argb[i]
        val a = (px ushr 24) and 0xFF
        if (a < 64) continue
        val dist = abs(((px ushr 16) and 0xFF) - bgR) +
          abs(((px ushr 8) and 0xFF) - bgG) +
          abs((px and 0xFF) - bgB)
        if (dist >= 110) {
          fg[i] = true
          fgCount++
        }
      }
    }

    if (fgCount < argb.size * 0.02 || fgCount > argb.size * 0.65) return null
    return fg
  }

  /** True when the mask encloses a centered background hole characteristic of a roundabout ring. */
  fun hasRoundaboutRing(fg: BooleanArray): Boolean {
    val visited = BooleanArray(fg.size)
    val queue = IntArray(fg.size)
    var head = 0
    var tail = 0

    fun enqueue(idx: Int) {
      if (!fg[idx] && !visited[idx]) {
        visited[idx] = true
        queue[tail++] = idx
      }
    }

    for (i in 0 until GRID_SIZE) {
      enqueue(i)
      enqueue((GRID_SIZE - 1) * GRID_SIZE + i)
      enqueue(i * GRID_SIZE)
      enqueue(i * GRID_SIZE + GRID_SIZE - 1)
    }

    while (head < tail) {
      val cur = queue[head++]
      val x = cur % GRID_SIZE
      val y = cur / GRID_SIZE
      if (x > 0) enqueue(cur - 1)
      if (x + 1 < GRID_SIZE) enqueue(cur + 1)
      if (y > 0) enqueue(cur - GRID_SIZE)
      if (y + 1 < GRID_SIZE) enqueue(cur + GRID_SIZE)
    }

    var holePixels = 0
    var sumY = 0.0
    for (i in fg.indices) {
      if (!fg[i] && !visited[i]) {
        holePixels++
        sumY += (i / GRID_SIZE)
      }
    }
    if (holePixels < 20) return false
    val holeCenterY = sumY / holePixels
    return holeCenterY in 12.0..38.0 && sqrt(holePixels.toDouble()) >= 4.4
  }

  /** True when the upper half contains a horizontal arch bridging two separated vertical legs. */
  fun hasTopArch(fg: BooleanArray): Boolean {
    var archRows = 0
    for (y in 4..18) {
      var minX = GRID_SIZE
      var maxX = -1
      for (x in 0 until GRID_SIZE) {
        if (fg[y * GRID_SIZE + x]) {
          if (x < minX) minX = x
          if (x > maxX) maxX = x
        }
      }
      if (maxX - minX >= 12) archRows++
    }
    if (archRows < 2) return false

    var splitRows = 0
    for (y in 18..34) {
      var segments = 0
      var inFg = false
      for (x in 0 until GRID_SIZE) {
        val cur = fg[y * GRID_SIZE + x]
        if (cur && !inFg) segments++
        inFg = cur
      }
      if (segments >= 2) splitRows++
    }
    return splitRows >= 3
  }
}
