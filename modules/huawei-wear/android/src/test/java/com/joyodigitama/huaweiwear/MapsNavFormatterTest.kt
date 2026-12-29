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
    // Exact vertical symmetry on left/right proves there is no bulky hanging bottom leg.
    assertEquals(left[0], left[4])
    assertEquals(left[1], left[3])
    assertEquals(right[0], right[4])
    assertEquals(right[1], right[3])
    // Slight left and slight right are exact horizontal mirrors of each other.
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
    val first = WatchNotification(1, "", MapsNavRelay.GOOGLE_MAPS_PACKAGE, "Maps", "← 200 M", "BELOK KIRI\n●●●●○○○\nJl. Sudirman", null, null, 1000L, false)
    val second = WatchNotification(2, "", MapsNavRelay.GOOGLE_MAPS_PACKAGE, "Maps", "← 50 M", "BELOK KIRI\n●●●●●●●\nJl. Sudirman", null, null, 2000L, false)

    val p1 = NotificationPackets.build(params, state, first, 1)
    val p2 = NotificationPackets.build(params, state, second, 2)

    // On Android devices TextUtils.isEmpty("") omits tag 0x12; under JVM default-value stubs it writes "".
    if (p1.getTlv().contains(0x12)) assertEquals("", p1.getTlv().getString(0x12))
    if (p2.getTlv().contains(0x12)) assertEquals("", p2.getTlv().getString(0x12))
    assertNotEquals("Each cue needs a unique key (0x19) so Band 10 expands it fresh", p1.getTlv().getString(0x19), p2.getTlv().getString(0x19))
    assertEquals("0|com.google.android.apps.maps|1||0", p1.getTlv().getString(0x19))
    assertEquals("0|com.google.android.apps.maps|2||0", p2.getTlv().getString(0x19))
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
