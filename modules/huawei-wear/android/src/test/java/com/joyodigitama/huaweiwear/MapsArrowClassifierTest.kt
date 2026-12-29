package com.joyodigitama.huaweiwear

import kotlin.math.abs
import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MapsArrowClassifierTest {
  private val s = MapsArrowClassifier.GRID_SIZE
  private val white = 0xFFFFFFFF.toInt()
  private val clear = 0x00000000
  private val greenBg = 0xFF0F9D58.toInt()

  private fun canvas(bg: Int = clear): IntArray = IntArray(s * s) { bg }

  private fun fillRect(buf: IntArray, x0: Int, y0: Int, x1: Int, y1: Int, color: Int = white) {
    for (y in y0.coerceAtLeast(0)..y1.coerceAtMost(s - 1)) {
      for (x in x0.coerceAtLeast(0)..x1.coerceAtMost(s - 1)) {
        buf[y * s + x] = color
      }
    }
  }

  private fun drawThickLine(buf: IntArray, x0: Double, y0: Double, x1: Double, y1: Double, radius: Double, color: Int = white) {
    val dx = x1 - x0
    val dy = y1 - y0
    val lenSq = dx * dx + dy * dy
    for (y in 0 until s) {
      for (x in 0 until s) {
        val t = if (lenSq == 0.0) 0.0 else (((x - x0) * dx + (y - y0) * dy) / lenSq).coerceIn(0.0, 1.0)
        val px = x0 + t * dx
        val py = y0 + t * dy
        if (hypot(x - px, y - py) <= radius) buf[y * s + x] = color
      }
    }
  }

  private fun drawTriangle(buf: IntArray, tipX: Double, tipY: Double, dirX: Double, dirY: Double, length: Double, halfWidth: Double) {
    val perpX = -dirY
    val perpY = dirX
    for (y in 0 until s) {
      for (x in 0 until s) {
        val vx = tipX - x
        val vy = tipY - y
        val along = vx * dirX + vy * dirY
        val across = abs(vx * perpX + vy * perpY)
        if (along in 0.0..length && across <= (along / length) * halfWidth) {
          buf[y * s + x] = white
        }
      }
    }
  }

  @Test
  fun classifiesStraightArrowOnTransparentAndOpaqueGreenBackground() {
    for (bg in listOf(clear, greenBg)) {
      val buf = canvas(bg)
      fillRect(buf, 21, 16, 26, 42)
      drawTriangle(buf, tipX = 23.5, tipY = 6.0, dirX = 0.0, dirY = -1.0, length = 11.0, halfWidth = 10.0)

      val res = MapsArrowClassifier.classify(buf)
      assertNotNull("Expected straight for bg=$bg", res)
      assertEquals(MapsDirection.STRAIGHT, res!!.direction)
    }
  }

  @Test
  fun classifiesLeftAndRight90DegreeTurnArrows() {
    val left = canvas(greenBg)
    fillRect(left, 28, 18, 33, 42)
    fillRect(left, 16, 18, 33, 23)
    drawTriangle(left, tipX = 6.0, tipY = 20.5, dirX = -1.0, dirY = 0.0, length = 11.0, halfWidth = 9.5)
    assertEquals(MapsDirection.LEFT, MapsArrowClassifier.classify(left)?.direction)

    val right = canvas(greenBg)
    fillRect(right, 14, 18, 19, 42)
    fillRect(right, 14, 18, 31, 23)
    drawTriangle(right, tipX = 41.0, tipY = 20.5, dirX = 1.0, dirY = 0.0, length = 11.0, halfWidth = 9.5)
    assertEquals(MapsDirection.RIGHT, MapsArrowClassifier.classify(right)?.direction)
  }

  @Test
  fun classifiesSlightLeftAndSlightRightDiagonalArrows() {
    val inv = 0.7071067811865475

    val sl = canvas(clear)
    fillRect(sl, 26, 24, 31, 42)
    drawThickLine(sl, 28.5, 25.0, 16.0, 12.5, 2.8)
    drawTriangle(sl, tipX = 9.0, tipY = 5.5, dirX = -inv, dirY = -inv, length = 11.0, halfWidth = 9.0)
    assertEquals(MapsDirection.SLIGHT_LEFT, MapsArrowClassifier.classify(sl)?.direction)

    val sr = canvas(clear)
    fillRect(sr, 16, 24, 21, 42)
    drawThickLine(sr, 18.5, 25.0, 31.0, 12.5, 2.8)
    drawTriangle(sr, tipX = 38.0, tipY = 5.5, dirX = inv, dirY = -inv, length = 11.0, halfWidth = 9.0)
    assertEquals(MapsDirection.SLIGHT_RIGHT, MapsArrowClassifier.classify(sr)?.direction)
  }

  @Test
  fun classifiesUTurnEvenWhenEntryShaftExtendsLowerThanArrowhead() {
    val uturn = canvas(greenBg)
    // Entry shaft on left extending to y=43
    fillRect(uturn, 11, 12, 16, 43)
    // Top arch bridging left to right
    fillRect(uturn, 11, 8, 35, 13)
    // Right leg descending to downward arrowhead tip at y=38 (higher than entry shaft bottom)
    fillRect(uturn, 30, 12, 35, 28)
    drawTriangle(uturn, tipX = 32.5, tipY = 38.0, dirX = 0.0, dirY = 1.0, length = 10.5, halfWidth = 9.0)

    val res = MapsArrowClassifier.classify(uturn)
    assertNotNull(res)
    assertEquals(MapsDirection.U_TURN, res!!.direction)
  }

  @Test
  fun detectsRoundaboutRingWithExitArrow() {
    val rb = canvas(clear)
    // Draw hollow ring centered at (24, 26)
    for (y in 0 until s) {
      for (x in 0 until s) {
        val d = hypot(x - 24.0, y - 26.0)
        if (d in 6.0..10.0) rb[y * s + x] = white
      }
    }
    // Entry stem + straight exit arrow
    fillRect(rb, 22, 35, 26, 44)
    fillRect(rb, 22, 11, 26, 17)
    drawTriangle(rb, tipX = 24.0, tipY = 4.0, dirX = 0.0, dirY = -1.0, length = 9.0, halfWidth = 8.0)

    val res = MapsArrowClassifier.classify(rb)
    assertNotNull(res)
    assertTrue("Expected roundabout ring detected", res!!.roundabout)
    assertEquals(MapsDirection.STRAIGHT, res.direction)
  }

  @Test
  fun failsFastOnInvalidBlankSolidAndAmbiguousBitmaps() {
    assertNull(MapsArrowClassifier.classify(IntArray(0)))
    assertNull(MapsArrowClassifier.classify(IntArray(48 * 47)))
    assertNull(MapsArrowClassifier.classify(canvas(clear)))
    assertNull(MapsArrowClassifier.classify(canvas(white)))
    assertNull(MapsArrowClassifier.classify(canvas(greenBg)))

    // Plain filled square in center has no arrowhead wedge.
    val box = canvas(clear)
    fillRect(box, 14, 14, 34, 34)
    assertNull(MapsArrowClassifier.classify(box))

    // Tiny noise below 2% threshold.
    val noise = canvas(clear)
    fillRect(noise, 20, 20, 22, 22)
    assertNull(MapsArrowClassifier.classify(noise))
  }
}
