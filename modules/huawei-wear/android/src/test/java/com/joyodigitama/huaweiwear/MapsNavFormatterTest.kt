package com.joyodigitama.huaweiwear

import nodomain.freeyourgadget.gadgetbridge.devices.huawei.HuaweiTLV
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MapsNavFormatterTest {
  @Test
  fun nothingNotificationStyleProducesSpaceFreeEqualWidth5x5DotMatrixForEveryDirection() {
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
      assertEquals("Expected 5 matrix rows + 1 road row for $dir", 6, lines.size)
      for (row in lines.take(5)) {
        assertEquals("Matrix row width must be 5 for $dir", 5, row.length)
        assertTrue(
          "Nothing dot-matrix must use only ● and ○ (zero spaces to prevent Band 10 trim) for $dir, got '$row'",
          row.all { it == '●' || it == '○' },
        )
      }
      assertEquals("Jl. Sudirman", lines.last())
    }
  }

  @Test
  fun fullscreenNothingGlyphPatternsAreStrict9x9ForEveryDirection() {
    for (dir in MapsDirection.entries) {
      val rows = MapsNavPatterns.FULLSCREEN_GLYPH.getValue(dir)
      assertEquals("Fullscreen matrix must have 9 rows for $dir", 9, rows.size)
      for (row in rows) {
        assertEquals("Fullscreen row must have 9 columns for $dir", 9, row.length)
        assertTrue(
          "Fullscreen glyph must only use '#', '!', '.' for $dir, got '$row'",
          row.all { it == '#' || it == '!' || it == '.' },
        )
      }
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

    // contentLength = 62 -> packet budget = 49 chars; 5x5 matrix is 29 chars -> road clipped cleanly, matrix untouched.
    val tight = MapsNavFormatter.format(nav, MapsNavStyle.NOTHING, "id", contentLength = 62)
    assertTrue("Body length ${tight.body.length} exceeded budget 49", tight.body.length <= 49)
    val tightLines = tight.body.lines()
    assertEquals(6, tightLines.size)
    assertTrue(tightLines.take(5).all { it.length == 5 && it.all { c -> c == '●' || c == '○' } })
    assertTrue(tightLines.last().endsWith("…"))

    // contentLength = 42 -> budget = 29 chars -> drops road cleanly while keeping 5x5 matrix 100% intact.
    val matrixOnly = MapsNavFormatter.format(nav, MapsNavStyle.NOTHING, "id", contentLength = 42)
    assertEquals(5, matrixOnly.body.lines().size)
    assertFalse(matrixOnly.body.contains("Sudirman"))
  }

  @Test
  fun photoFaceCodecParsesLegacy8283BandPhotoListWhen8485IsAbsent() {
    val entry = HuaweiTLV().put(0x04, 0.toByte()).put(0x05, "legacy.png")
    val tlv = HuaweiTLV()
      .put(0x01, 5.toByte())
      .put(0x0b, 2.toByte())
      .put(0x82, HuaweiTLV().put(0x83, entry))

    val parsed = PhotoFaceCodec.parseInfo(tlv)
    assertEquals(5, parsed.maxPhotos)
    assertEquals(2, parsed.imageOption)
    assertEquals(1, parsed.photos.size)
    assertEquals("legacy.png", parsed.photos[0].name)
  }
}
