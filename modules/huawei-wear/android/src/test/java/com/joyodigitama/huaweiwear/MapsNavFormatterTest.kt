package com.joyodigitama.huaweiwear

import nodomain.freeyourgadget.gadgetbridge.devices.huawei.HuaweiTLV
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MapsNavFormatterTest {
  @Test
  fun nothingMinimalStyleFormatsOpsiACleanlyForEveryDirection() {
    for (dir in MapsDirection.entries) {
      val nav = ParsedMapsNav(
        direction = dir,
        distanceText = if (dir == MapsDirection.ARRIVE) null else "200 m",
        distanceMeters = if (dir == MapsDirection.ARRIVE) 0 else 200,
        road = "Jl. Sudirman",
        roundabout = dir == MapsDirection.ROUNDABOUT,
      )
      val formatted = MapsNavFormatter.format(nav, MapsNavStyle.NOTHING, "id")
      val glyph = MapsNavPatterns.SINGLE_GLYPH.getValue(dir)
      assertTrue("Title must start with single glyph '$glyph' for $dir: '${formatted.title}'", formatted.title.startsWith(glyph))

      val lines = formatted.body.lines()
      assertEquals("Expected action + 7-dot bar + road for $dir", 3, lines.size)
      assertEquals("Proximity bar must be 7 dots wide for $dir", 7, lines[1].length)
      assertTrue("Proximity bar must use only ● and ○", lines[1].all { it == '●' || it == '○' })
      assertEquals("Jl. Sudirman", lines[2])
    }
  }

  @Test
  fun proximityBarScalesMonotonicallyAcrossDistancesAndFailsSafeOnNullOrNegative() {
    assertEquals("●●●●●●●", MapsNavPatterns.proximityBar(0, MapsDirection.ARRIVE))
    assertEquals("●●●●●●●", MapsNavPatterns.proximityBar(50, MapsDirection.LEFT))
    assertEquals("●●●●●●○", MapsNavPatterns.proximityBar(100, MapsDirection.LEFT))
    assertEquals("●●●●●○○", MapsNavPatterns.proximityBar(150, MapsDirection.LEFT))
    assertEquals("●●●●○○○", MapsNavPatterns.proximityBar(200, MapsDirection.LEFT))
    assertEquals("●●●○○○○", MapsNavPatterns.proximityBar(350, MapsDirection.LEFT))
    assertEquals("●●○○○○○", MapsNavPatterns.proximityBar(500, MapsDirection.LEFT))
    assertEquals("●○○○○○○", MapsNavPatterns.proximityBar(900, MapsDirection.LEFT))
    assertNull(MapsNavPatterns.proximityBar(null, MapsDirection.LEFT))
    assertNull(MapsNavPatterns.proximityBar(-10, MapsDirection.LEFT))

    // When distance is absent, Opsi A omits the bar cleanly instead of fabricating dots.
    val noDist = MapsNavFormatter.format(ParsedMapsNav(MapsDirection.LEFT, null, null, "Jl. Braga"), MapsNavStyle.NOTHING, "id")
    assertEquals("← BELOK KIRI", noDist.title)
    assertEquals(listOf("BELOK KIRI", "Jl. Braga"), noDist.body.lines())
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
  fun formatsIndonesianAndEnglishOpsiAHeadersCleanly() {
    val nav = ParsedMapsNav(MapsDirection.LEFT, "200 m", 200, "Jl. Sudirman")
    assertEquals("← 200 M", MapsNavFormatter.format(nav, MapsNavStyle.NOTHING, "id").title)
    assertEquals("← 200 M", MapsNavFormatter.format(nav, MapsNavStyle.NOTHING, "en").title)
    assertEquals("BELOK KIRI", MapsNavFormatter.format(nav, MapsNavStyle.NOTHING, "id").body.lines().first())
    assertEquals("TURN LEFT", MapsNavFormatter.format(nav, MapsNavStyle.NOTHING, "en").body.lines().first())

    val rbExit = ParsedMapsNav(MapsDirection.RIGHT, "150 m", 150, "Bundaran HI", roundabout = true)
    assertEquals("→ 150 M", MapsNavFormatter.format(rbExit, MapsNavStyle.NOTHING, "id").title)
    assertEquals("BUNDARAN · BELOK KANAN", MapsNavFormatter.format(rbExit, MapsNavStyle.NOTHING, "id").body.lines().first())
    assertEquals("ROUNDABOUT · TURN RIGHT", MapsNavFormatter.format(rbExit, MapsNavStyle.NOTHING, "en").body.lines().first())

    val arrive = ParsedMapsNav(MapsDirection.ARRIVE, null, 0, "Shopee Hub")
    assertEquals("★ TIBA", MapsNavFormatter.format(arrive, MapsNavStyle.NOTHING, "id").title)
    assertEquals("★ ARRIVED", MapsNavFormatter.format(arrive, MapsNavStyle.NOTHING, "en").title)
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
          assertTrue("ASCII title must stay 7-bit ASCII: '${out.title}'", out.title.all { it.code < 128 })
        }
      }
    }
  }

  @Test
  fun clipsRoadBeforeActionAndProgressBarUnderTightContentLengthBudgets() {
    val nav = ParsedMapsNav(MapsDirection.LEFT, "200 m", 200, "Jl. Jenderal Sudirman Kavling 52-53")

    // contentLength = 46 -> packet budget = 33 chars; "BELOK KIRI\n●●●●○○○" = 18 chars -> road clipped cleanly.
    val tight = MapsNavFormatter.format(nav, MapsNavStyle.NOTHING, "id", contentLength = 46)
    assertTrue("Body length ${tight.body.length} exceeded budget 33", tight.body.length <= 33)
    val tightLines = tight.body.lines()
    assertEquals(3, tightLines.size)
    assertEquals("BELOK KIRI", tightLines[0])
    assertEquals("●●●●○○○", tightLines[1])
    assertTrue(tightLines[2].endsWith("…"))

    // contentLength = 32 -> budget = 19 chars -> drops road cleanly while keeping label + progress bar intact.
    val coreOnly = MapsNavFormatter.format(nav, MapsNavStyle.NOTHING, "id", contentLength = 32)
    assertEquals(listOf("BELOK KIRI", "●●●●○○○"), coreOnly.body.lines())
    assertFalse(coreOnly.body.contains("Sudirman"))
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
