package com.joyodigitama.huaweiwear

import java.util.Locale

/**
 * Pure-JVM anti-spam & hysteresis gate for Google Maps notifications.
 *
 * Google Maps refreshes distance roughly every 10 m. This gate forwards only when:
 * 1. Navigation starts, or the maneuver direction changes;
 * 2. The street name changes meaningfully (debounced);
 * 3. Distance crosses into a strictly tighter threshold band (e.g. 500 m -> 200 m -> 50 m),
 *    preventing GPS boundary jitter (198 m <-> 204 m) from buzzing the band repeatedly.
 */
internal class MapsNavGate {
  private var lastDirection: MapsDirection? = null
  private var lastRoundabout: Boolean = false
  private var lastRoadKey: String? = null
  private var lastBandIndex: Int = -1
  private var lastSentAtMs: Long = Long.MIN_VALUE
  private var arrivedSent: Boolean = false

  fun shouldSend(nav: ParsedMapsNav, nowMs: Long, cadence: MapsNavCadence): Boolean {
    val roadKey = normalizeRoad(nav.road)
    val elapsed = if (lastSentAtMs == Long.MIN_VALUE) Long.MAX_VALUE else nowMs - lastSentAtMs
    val bandIndex = bandIndexOf(nav.distanceMeters, cadence.thresholdsMeters)

    if (nav.direction == MapsDirection.ARRIVE) {
      if (arrivedSent && roadKey == lastRoadKey) return false
      record(nav.direction, nav.roundabout, roadKey, bandIndex, nowMs, arrived = true)
      return true
    }

    val firstAlert = lastDirection == null
    val directionChanged = nav.direction != lastDirection || nav.roundabout != lastRoundabout
    if (firstAlert || directionChanged) {
      record(nav.direction, nav.roundabout, roadKey, bandIndex, nowMs, arrived = false)
      return true
    }

    val roadChanged = roadKey.isNotEmpty() && roadKey != lastRoadKey
    if (roadChanged && elapsed >= ROAD_DEBOUNCE_MS) {
      record(nav.direction, nav.roundabout, roadKey, bandIndex, nowMs, arrived = false)
      return true
    }

    // Tighter distance threshold on the same maneuver (higher index = closer to turn).
    if (bandIndex > lastBandIndex) {
      val urgent = bandIndex == cadence.thresholdsMeters.lastIndex
      val cooldown = if (urgent) URGENT_COOLDOWN_MS else NORMAL_COOLDOWN_MS
      if (elapsed >= cooldown) {
        record(nav.direction, nav.roundabout, roadKey.ifEmpty { lastRoadKey ?: "" }, bandIndex, nowMs, arrived = false)
        return true
      }
    }

    return false
  }

  fun reset() {
    lastDirection = null
    lastRoundabout = false
    lastRoadKey = null
    lastBandIndex = -1
    lastSentAtMs = Long.MIN_VALUE
    arrivedSent = false
  }

  private fun record(
    direction: MapsDirection,
    roundabout: Boolean,
    roadKey: String,
    bandIndex: Int,
    nowMs: Long,
    arrived: Boolean,
  ) {
    lastDirection = direction
    lastRoundabout = roundabout
    lastRoadKey = roadKey
    lastBandIndex = bandIndex
    lastSentAtMs = nowMs
    arrivedSent = arrived
  }

  private fun bandIndexOf(distanceMeters: Int?, thresholds: IntArray): Int {
    if (distanceMeters == null || distanceMeters < 0) return -1
    var matched = -1
    for (i in thresholds.indices) {
      if (distanceMeters <= thresholds[i]) matched = i
    }
    return matched
  }

  private fun normalizeRoad(road: String): String =
    road.lowercase(Locale.ROOT).replace(Regex("""\s+"""), " ").trim()

  private companion object {
    const val ROAD_DEBOUNCE_MS = 1_500L
    const val NORMAL_COOLDOWN_MS = 4_000L
    const val URGENT_COOLDOWN_MS = 2_000L
  }
}
