package com.joyodigitama.huaweiwear

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MapsNavFormatterTest {
  @Test
  fun nothingStyleProducesSpaceFreeEqualWidth6x7DotMatrixForEveryDirection() {
    for (dir in MapsDirection.entries) {
      val nav = ParsedMapsNav(
        direction = dir,
        distanceText = if (dir == MapsDirection.ARRIVE) null else "200 m",
        distanceMeters = if (dir == MapsDirection.ARRIVE) 0 else 200,
        road = "Jl. Sudirman",
        roundabout = dir == MapsDirection.ROUNDABOUT,
      )
      val formatted = MapsNavFormatter.format(nav, MapsNavStyle.NOTHING, "id")
      val lines = formatted.body.lines()
      assertEquals("Expected 6 matrix rows + 1 road row for $dir", 7, lines.size)
      for (row in lines.take(6)) {
        assertEquals("Matrix row width must be 7 for $dir", 7, row.length)
        assertTrue(
          "Nothing dot-matrix must use only ● and ○ (zero spaces to prevent Band 10 trim) for $dir, got '$row'",
          row.all { it == '●' || it == '○' },
        )
      }
      assertEquals("Jl. Sudirman", lines.last())
    }
  }

  @Test
  fun formatsIndonesianAndEnglishHeadersCleanly() {
    val nav = ParsedMapsNav(MapsDirection.LEFT, "200 m", 200, "Jl. Sudirman")
    assertEquals("200 M · BELOK KIRI", MapsNavFormatter.format(nav, MapsNavStyle.NOTHING, "id").title)
    assertEquals("200 M · TURN LEFT", MapsNavFormatter.format(nav, MapsNavStyle.NOTHING, "en").title)

    val rbExit = ParsedMapsNav(MapsDirection.RIGHT, "150 m", 150, "Bundaran HI", roundabout = true)
    assertEquals("150 M · BUNDARAN · BELOK KANAN", MapsNavFormatter.format(rbExit, MapsNavStyle.NOTHING, "id").title)
    assertEquals("150 M · ROUNDABOUT · TURN RIGHT", MapsNavFormatter.format(rbExit, MapsNavStyle.NOTHING, "en").title)

    val arrive = ParsedMapsNav(MapsDirection.ARRIVE, null, 0, "Shopee Hub")
    assertEquals("TIBA · TUJUAN", MapsNavFormatter.format(arrive, MapsNavStyle.NOTHING, "id").title)
    assertEquals("ARRIVED", MapsNavFormatter.format(arrive, MapsNavStyle.NOTHING, "en").title)
  }

  @Test
  fun blockCompactAndAsciiStylesRenderForAllDirections() {
    for (style in listOf(MapsNavStyle.BLOCK, MapsNavStyle.COMPACT, MapsNavStyle.ASCII)) {
      for (dir in MapsDirection.entries) {
        val nav = ParsedMapsNav(dir, "100 m", 100, "Jl. Braga")
        val out = MapsNavFormatter.format(nav, style, "id")
        assertTrue(out.title.isNotEmpty())
        assertTrue(out.body.contains("Jl. Braga"))
        if (style == MapsNavStyle.BLOCK) {
          assertTrue(out.body.lines().dropLast(1).all { it.startsWith("·") })
        }
        if (style == MapsNavStyle.ASCII) {
          val firstLine = out.body.lines().first()
          assertTrue("ASCII line must stay 7-bit ASCII: '$firstLine'", firstLine.all { it.code < 128 })
        }
      }
    }
  }

  @Test
  fun clipsRoadBeforeDotMatrixUnderTightContentLengthBudgets() {
    val nav = ParsedMapsNav(MapsDirection.LEFT, "200 m", 200, "Jl. Jenderal Sudirman Kavling 52-53")

    // contentLength = 80 -> packet budget = 67 chars; matrix is 47 chars -> road clipped to 19 chars, matrix untouched.
    val tight = MapsNavFormatter.format(nav, MapsNavStyle.NOTHING, "id", contentLength = 80)
    assertTrue("Body length ${tight.body.length} exceeded budget 67", tight.body.length <= 67)
    val tightLines = tight.body.lines()
    assertEquals(7, tightLines.size)
    assertTrue(tightLines.take(6).all { it.length == 7 && it.all { c -> c == '●' || c == '○' } })
    assertTrue(tightLines.last().endsWith("…"))

    // contentLength = 60 -> budget = 47 chars -> drops road cleanly while keeping matrix 100% intact.
    val matrixOnly = MapsNavFormatter.format(nav, MapsNavStyle.NOTHING, "id", contentLength = 60)
    assertEquals(6, matrixOnly.body.lines().size)
    assertFalse(matrixOnly.body.contains("Sudirman"))
  }
}
