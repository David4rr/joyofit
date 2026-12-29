package com.joyodigitama.huaweiwear

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MapsNavGateTest {
  private fun nav(
    dir: MapsDirection,
    meters: Int?,
    road: String = "Jl. Sudirman",
    roundabout: Boolean = false,
  ) = ParsedMapsNav(
    direction = dir,
    distanceText = meters?.let(MapsNavParser::formatDistance),
    distanceMeters = meters,
    road = road,
    roundabout = roundabout,
  )

  @Test
  fun forwardsInitialThenOnlyTighterDistanceThresholdsWithoutJitterSpam() {
    val gate = MapsNavGate()
    val cadence = MapsNavCadence.ESSENTIAL // 500, 200, 50

    assertTrue(gate.shouldSend(nav(MapsDirection.LEFT, 800), nowMs = 1_000, cadence = cadence))
    // Same band (> 500 m): silent
    assertFalse(gate.shouldSend(nav(MapsDirection.LEFT, 750), nowMs = 6_000, cadence = cadence))
    // Enters 500 m band
    assertTrue(gate.shouldSend(nav(MapsDirection.LEFT, 490), nowMs = 12_000, cadence = cadence))
    // Updates inside 500 m band: silent
    assertFalse(gate.shouldSend(nav(MapsDirection.LEFT, 350), nowMs = 20_000, cadence = cadence))
    // Enters 200 m band
    assertTrue(gate.shouldSend(nav(MapsDirection.LEFT, 195), nowMs = 26_000, cadence = cadence))
    // GPS jitter back above 200 m and down again must NEVER re-trigger 200 m
    assertFalse(gate.shouldSend(nav(MapsDirection.LEFT, 208), nowMs = 31_000, cadence = cadence))
    assertFalse(gate.shouldSend(nav(MapsDirection.LEFT, 197), nowMs = 36_000, cadence = cadence))
    // Enters urgent 50 m band (allowed after 2s urgent cooldown)
    assertTrue(gate.shouldSend(nav(MapsDirection.LEFT, 48), nowMs = 38_500, cadence = cadence))
    // Further updates under 50 m stay silent
    assertFalse(gate.shouldSend(nav(MapsDirection.LEFT, 20), nowMs = 45_000, cadence = cadence))
  }

  @Test
  fun frequentCadenceAdds100MeterCue() {
    val gate = MapsNavGate()
    val cadence = MapsNavCadence.FREQUENT // 500, 200, 100, 50

    assertTrue(gate.shouldSend(nav(MapsDirection.RIGHT, 450), nowMs = 1_000, cadence = cadence))
    assertTrue(gate.shouldSend(nav(MapsDirection.RIGHT, 190), nowMs = 6_000, cadence = cadence))
    assertTrue(gate.shouldSend(nav(MapsDirection.RIGHT, 95), nowMs = 11_000, cadence = cadence))
    assertTrue(gate.shouldSend(nav(MapsDirection.RIGHT, 45), nowMs = 14_000, cadence = cadence))
  }

  @Test
  fun directionChangeFiresImmediatelyAndResetsBands() {
    val gate = MapsNavGate()
    assertTrue(gate.shouldSend(nav(MapsDirection.LEFT, 40), nowMs = 1_000, cadence = MapsNavCadence.ESSENTIAL))
    // Immediately after turning, next cue is RIGHT at 480 m within 500 ms -> must fire immediately.
    assertTrue(gate.shouldSend(nav(MapsDirection.RIGHT, 480), nowMs = 1_500, cadence = MapsNavCadence.ESSENTIAL))
    assertTrue(gate.shouldSend(nav(MapsDirection.RIGHT, 190), nowMs = 6_000, cadence = MapsNavCadence.ESSENTIAL))
  }

  @Test
  fun roadChangeRespectsDebounce() {
    val gate = MapsNavGate()
    assertTrue(gate.shouldSend(nav(MapsDirection.STRAIGHT, 600, "Jl. Sudirman"), nowMs = 1_000, cadence = MapsNavCadence.ESSENTIAL))
    assertFalse(gate.shouldSend(nav(MapsDirection.STRAIGHT, 590, "Jl. Thamrin"), nowMs = 1_800, cadence = MapsNavCadence.ESSENTIAL))
    assertTrue(gate.shouldSend(nav(MapsDirection.STRAIGHT, 580, "Jl. Thamrin"), nowMs = 3_000, cadence = MapsNavCadence.ESSENTIAL))
  }

  @Test
  fun arrivalFiresOnceAndResetStartsFreshSession() {
    val gate = MapsNavGate()
    assertTrue(gate.shouldSend(nav(MapsDirection.ARRIVE, 0, "Shopee Hub"), nowMs = 1_000, cadence = MapsNavCadence.ESSENTIAL))
    assertFalse(gate.shouldSend(nav(MapsDirection.ARRIVE, 0, "Shopee Hub"), nowMs = 10_000, cadence = MapsNavCadence.ESSENTIAL))

    gate.reset()
    assertTrue(gate.shouldSend(nav(MapsDirection.ARRIVE, 0, "Shopee Hub"), nowMs = 11_000, cadence = MapsNavCadence.ESSENTIAL))
  }

  @Test
  fun handlesNegativeAndNullDistanceSafely() {
    val gate = MapsNavGate()
    assertTrue(gate.shouldSend(nav(MapsDirection.LEFT, null), nowMs = 1_000, cadence = MapsNavCadence.ESSENTIAL))
    assertFalse(gate.shouldSend(nav(MapsDirection.LEFT, -10), nowMs = 10_000, cadence = MapsNavCadence.ESSENTIAL))
  }
}
