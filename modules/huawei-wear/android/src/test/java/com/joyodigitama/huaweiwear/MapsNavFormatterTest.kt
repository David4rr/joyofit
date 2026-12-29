package com.joyodigitama.huaweiwear

import nodomain.freeyourgadget.gadgetbridge.devices.huawei.HuaweiPacket
import nodomain.freeyourgadget.gadgetbridge.devices.huawei.HuaweiTLV
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MapsNavFormatterTest {
  @After
  fun resetCaps() = DeviceCaps.reset()

  @Test
  fun nothingDotMatrixIsStrict5x5SolidSymmetricAndProportionalForEveryDirection() {
    for (dir in MapsDirection.entries) {
      val rows = MapsNavPatterns.NOTHING.getValue(dir)
      assertEquals("Nothing matrix must have 5 rows for $dir", 5, rows.size)
      for (row in rows) {
        assertEquals("Nothing row must have 5 columns for $dir", 5, row.length)
        assertTrue("Nothing row must only use '#', '!', '.' for $dir: '$row'", row.all { it == '#' || it == '!' || it == '.' })
      }

      val nav = ParsedMapsNav(
        direction = dir,
        distanceText = if (dir == MapsDirection.ARRIVE) null else "200 m",
        distanceMeters = if (dir == MapsDirection.ARRIVE) 0 else 200,
        road = "Jl. Sudirman",
        roundabout = dir == MapsDirection.ROUNDABOUT,
      )
      val formatted = MapsNavFormatter.format(nav, MapsNavStyle.NOTHING, "id")
      val lines = formatted.body.lines()
      assertEquals("Expected 5 matrix rows + road line for $dir", 6, lines.size)
      for (row in lines.take(5)) {
        assertEquals("Rendered dot row must be 5 dots wide for $dir", 5, row.length)
        assertTrue("Rendered dot row must only use ● and ○", row.all { it == '●' || it == '○' })
      }
      assertEquals("Jl. Sudirman", lines.last())
    }

    // Left and right arrows are vertically symmetric (zero bulky bottom stem) and horizontal mirrors.
    val left = MapsNavPatterns.NOTHING.getValue(MapsDirection.LEFT)
    val right = MapsNavPatterns.NOTHING.getValue(MapsDirection.RIGHT)
    for (r in 0 until 5) {
      assertEquals("LEFT must be vertically symmetric", left[r], left[4 - r])
      assertEquals("RIGHT must mirror LEFT horizontally", left[r].reversed(), right[r])
    }

    // Slight left and slight right are exact diagonal-symmetric arrows and horizontal mirrors.
    val sLeft = MapsNavPatterns.NOTHING.getValue(MapsDirection.SLIGHT_LEFT)
    val sRight = MapsNavPatterns.NOTHING.getValue(MapsDirection.SLIGHT_RIGHT)
    for (r in 0 until 5) {
      assertEquals("SLIGHT_RIGHT must mirror SLIGHT_LEFT", sLeft[r].reversed(), sRight[r])
      for (c in 0 until 5) {
        assertEquals("SLIGHT_LEFT must be symmetric across diagonal ($r,$c)", sLeft[r][c], sLeft[c][r])
      }
    }
  }

  @Test
  fun minimalStyleFormatsSingleLineHeaderAndProximityBarCleanly() {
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

    val nav = ParsedMapsNav(MapsDirection.LEFT, "200 m", 200, "Jl. Braga")
    val minimal = MapsNavFormatter.format(nav, MapsNavStyle.COMPACT, "id")
    assertEquals("← 200 M", minimal.title)
    assertEquals(listOf("BELOK KIRI", "●●●●○○○", "Jl. Braga"), minimal.body.lines())

    // Absent distance omits the bar instead of fabricating dots.
    val noDist = MapsNavFormatter.format(ParsedMapsNav(MapsDirection.LEFT, null, null, "Jl. Braga"), MapsNavStyle.COMPACT, "id")
    assertEquals("← BELOK KIRI", noDist.title)
    assertEquals(listOf("BELOK KIRI", "Jl. Braga"), noDist.body.lines())
  }

  @Test
  fun blockArrowsAreStrict5x5AndProportionalWithoutBulkyBottomStems() {
    for (dir in MapsDirection.entries) {
      val rows = MapsNavPatterns.BLOCK.getValue(dir)
      assertEquals("Block matrix must have 5 rows for $dir", 5, rows.size)
      for (row in rows) {
        assertEquals("Block row must have 5 columns for $dir", 5, row.length)
      }
    }
    val left = MapsNavPatterns.BLOCK.getValue(MapsDirection.LEFT)
    val right = MapsNavPatterns.BLOCK.getValue(MapsDirection.RIGHT)
    assertEquals(left[0], left[4])
    assertEquals(left[1], left[3])
    assertEquals(right[0], right[4])
    assertEquals(right[1], right[3])
    val slightLeft = MapsNavPatterns.BLOCK.getValue(MapsDirection.SLIGHT_LEFT)
    val slightRight = MapsNavPatterns.BLOCK.getValue(MapsDirection.SLIGHT_RIGHT)
    for (r in 0 until 5) {
      assertEquals(slightLeft[r].reversed(), slightRight[r])
    }
  }

  @Test
  fun navigationPacketUsesUniqueKeyPerAlertAndOmitsNavigationCategory() {
    val caps = ByteArray(16)
    caps[94 / 8] = (caps[94 / 8].toInt() or (1 shl (94 % 8))).toByte()
    caps[120 / 8] = (caps[120 / 8].toInt() or (1 shl (120 % 8))).toByte()
    DeviceCaps.expandCapabilities = caps

    val params = HuaweiPacket.ParamsProvider().also { it.setSecretKey(ByteArray(16)) }
    val state = HuaweiNotificationState(2)
    val first = WatchNotification(1, "", MapsNavRelay.GOOGLE_MAPS_PACKAGE, "Maps", "200 M · BELOK KIRI", "○○●○○", null, null, 1000L, false)
    val second = WatchNotification(2, "", MapsNavRelay.GOOGLE_MAPS_PACKAGE, "Maps", "50 M · BELOK KIRI", "○○●○○", null, null, 2000L, false)

    val p1 = NotificationPackets.build(params, state, first, 1)
    val p2 = NotificationPackets.build(params, state, second, 2)

    if (p1.getTlv().contains(0x12)) assertEquals("", p1.getTlv().getString(0x12))
    if (p2.getTlv().contains(0x12)) assertEquals("", p2.getTlv().getString(0x12))
    assertNotEquals("Each cue needs a unique key (0x19) so Band 10 expands it fresh", p1.getTlv().getString(0x19), p2.getTlv().getString(0x19))
    assertEquals("0|com.google.android.apps.maps|1||0", p1.getTlv().getString(0x19))
    assertEquals("0|com.google.android.apps.maps|2||0", p2.getTlv().getString(0x19))
  }

  @Test
  fun formatsIndonesianAndEnglishNothingHeadersCleanly() {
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
          assertTrue("ASCII title must stay 7-bit ASCII: '${out.title}'", out.title.all { it.code < 128 })
        }
      }
    }
  }

  @Test
  fun clipsRoadBeforeDotMatrixUnderTightContentLengthBudgets() {
    val nav = ParsedMapsNav(MapsDirection.LEFT, "200 m", 200, "Jl. Jenderal Sudirman Kavling 52-53")

    // 5x5 dot matrix = 5*5 + 4 newlines = 29 chars. contentLength = 54 -> budget = 41 -> 11 chars left for road.
    val tight = MapsNavFormatter.format(nav, MapsNavStyle.NOTHING, "id", contentLength = 54)
    assertTrue("Body length ${tight.body.length} exceeded budget 41", tight.body.length <= 41)
    val tightLines = tight.body.lines()
    assertEquals(6, tightLines.size)
    assertTrue(tightLines.take(5).all { it.length == 5 })
    assertTrue(tightLines.last().endsWith("…"))

    // contentLength = 44 -> budget = 31 -> roadBudget = 1 -> drops road cleanly while keeping all 5 dot rows intact.
    val matrixOnly = MapsNavFormatter.format(nav, MapsNavStyle.NOTHING, "id", contentLength = 44)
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
