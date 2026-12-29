package com.joyodigitama.huaweiwear

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MapsNavParserTest {
  @Test
  fun parsesClassicFormatWithIconDirection() {
    val parsed = MapsNavParser.parse(
      MapsNoticeInput(
        title = "200 m",
        text = "Jl. Jend. Sudirman menuju Jl. MH Thamrin",
        iconDirection = MapsDirection.LEFT,
      ),
    )
    assertNotNull(parsed)
    assertEquals(MapsDirection.LEFT, parsed!!.direction)
    assertEquals(200, parsed.distanceMeters)
    assertEquals("200 m", parsed.distanceText)
    assertEquals("Jl. Jend. Sudirman menuju Jl. MH Thamrin", parsed.road)
    assertFalse(parsed.roundabout)
  }

  @Test
  fun parsesCombinedTitleAndStripsEtaOnlyText() {
    val parsed = MapsNavParser.parse(
      MapsNoticeInput(
        title = "1,2 km - Jl. Gatot Subroto",
        text = "12 mnt · tiba pukul 10.45",
        iconDirection = MapsDirection.RIGHT,
      ),
    )
    assertNotNull(parsed)
    assertEquals(MapsDirection.RIGHT, parsed!!.direction)
    assertEquals(1200, parsed.distanceMeters)
    assertEquals("1.2 km", parsed.distanceText)
    assertEquals("Jl. Gatot Subroto", parsed.road)
  }

  @Test
  fun parsesAndroid16ExplicitTextWithChipDistance() {
    val parsed = MapsNavParser.parse(
      MapsNoticeInput(
        title = "Belok kanan ke Jl. Kemang Raya",
        text = "",
        chipText = "150 m",
      ),
    )
    assertNotNull(parsed)
    assertEquals(MapsDirection.RIGHT, parsed!!.direction)
    assertEquals(150, parsed.distanceMeters)
    assertEquals("150 m", parsed.distanceText)
  }

  @Test
  fun parsesIndonesianAndEnglishManeuverKeywords() {
    val cases = listOf(
      "Lurus terus di Jl. Asia Afrika" to MapsDirection.STRAIGHT,
      "Belok kiri ke Jl. Braga" to MapsDirection.LEFT,
      "Belok tajam kanan" to MapsDirection.RIGHT,
      "Serong kiri menuju Tol" to MapsDirection.SLIGHT_LEFT,
      "Tetap di kanan" to MapsDirection.SLIGHT_RIGHT,
      "Putar balik di depan" to MapsDirection.U_TURN,
      "Di bundaran ambil jalan keluar ke-2" to MapsDirection.ROUNDABOUT,
      "Anda telah tiba di tujuan" to MapsDirection.ARRIVE,
      "Turn left onto Main St" to MapsDirection.LEFT,
      "Slight right onto 5th Ave" to MapsDirection.SLIGHT_RIGHT,
      "Make a U-turn" to MapsDirection.U_TURN,
      "You have arrived at Shopee Hub" to MapsDirection.ARRIVE,
    )
    for ((title, expected) in cases) {
      val parsed = MapsNavParser.parse(MapsNoticeInput(title = title, text = "100 m"))
      assertNotNull("Expected parse for '$title'", parsed)
      assertEquals("Direction mismatch for '$title'", expected, parsed!!.direction)
    }
  }

  @Test
  fun convertsImperialUnitsToMeters() {
    val feet = MapsNavParser.parse(
      MapsNoticeInput(title = "500 ft", text = "Market St", iconDirection = MapsDirection.STRAIGHT),
    )
    assertEquals(152, feet!!.distanceMeters)

    val miles = MapsNavParser.parse(
      MapsNoticeInput(title = "0.5 mi", text = "Highway 1", iconDirection = MapsDirection.RIGHT),
    )
    assertEquals(805, miles!!.distanceMeters)
  }

  @Test
  fun preservesRoundaboutFlagWithExitIconDirection() {
    val parsed = MapsNavParser.parse(
      MapsNoticeInput(
        title = "300 m",
        text = "Bundaran HI",
        iconDirection = MapsDirection.LEFT,
        iconRoundabout = true,
      ),
    )
    assertNotNull(parsed)
    assertEquals(MapsDirection.LEFT, parsed!!.direction)
    assertTrue(parsed.roundabout)
  }

  @Test
  fun rejectsNonNavigationAndAmbiguousNotificationsFailFast() {
    assertNull(MapsNavParser.parse(MapsNoticeInput(title = "", text = "")))
    assertNull(MapsNavParser.parse(MapsNoticeInput(title = "Mengunduh peta offline", text = "50%")))
    assertNull(MapsNavParser.parse(MapsNoticeInput(title = "Downloading offline map", text = "Jakarta")))
    assertNull(MapsNavParser.parse(MapsNoticeInput(title = "Ulas tempat ini", text = "Kopi Kenangan")))
    // Distance without text maneuver or recognized bitmap icon must not guess a fake direction.
    assertNull(MapsNavParser.parse(MapsNoticeInput(title = "200 m", text = "Jl. Sudirman", iconDirection = null)))
  }

  @Test
  fun sanitizesControlCharsAndRejectsOverflowDistances() {
    val sanitized = MapsNavParser.parse(
      MapsNoticeInput(
        title = "\u0000200 m\u0007",
        text = "\u0000Jl.\tSudirman\u0001",
        iconDirection = MapsDirection.LEFT,
      ),
    )
    assertNotNull(sanitized)
    assertEquals(200, sanitized!!.distanceMeters)
    assertEquals("Jl. Sudirman", sanitized.road)

    val overflow = MapsNavParser.parse(
      MapsNoticeInput(
        title = "999999999999 km",
        text = "Belok kiri ke Jl. Panjang",
      ),
    )
    assertNotNull(overflow)
    assertNull("Absurd overflow distance must be dropped", overflow!!.distanceMeters)
    assertEquals(MapsDirection.LEFT, overflow.direction)
  }

  @Test
  fun clipsVeryLongRoadNamesCleanly() {
    val longRoad = "Jalan Raya Perjuangan Kemerdekaan Republik Indonesia Nomor 99999"
    val parsed = MapsNavParser.parse(
      MapsNoticeInput(title = "100 m", text = longRoad, iconDirection = MapsDirection.STRAIGHT),
    )
    assertNotNull(parsed)
    assertTrue(parsed!!.road.length <= 48)
    assertTrue(parsed.road.endsWith("…"))
  }
}
