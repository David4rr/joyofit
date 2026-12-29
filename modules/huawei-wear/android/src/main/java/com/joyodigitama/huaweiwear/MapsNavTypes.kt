package com.joyodigitama.huaweiwear

/** Turn-by-turn maneuver directions extracted from Google Maps notifications. */
internal enum class MapsDirection(val wire: String) {
  STRAIGHT("straight"),
  LEFT("left"),
  RIGHT("right"),
  SLIGHT_LEFT("slight_left"),
  SLIGHT_RIGHT("slight_right"),
  U_TURN("u_turn"),
  ROUNDABOUT("roundabout"),
  ARRIVE("arrive");

  companion object {
    fun fromWire(value: String?): MapsDirection? = entries.firstOrNull { it.wire == value }
  }
}

/** Visual presentation style rendered inside the watch/Band notification body. */
internal enum class MapsNavStyle(val wire: String) {
  /** Nothing-inspired 6x7 circular dot-matrix (●/○): zero leading spaces, aligned on Band 10. */
  NOTHING("nothing"),
  /** High-contrast 6x6 Unicode block & triangle arrow (█◢◣◥◤) anchored on the left with `·`. */
  BLOCK("block"),
  /** Single-line bold directional arrows (←←← 200 M) for minimal vertical footprint. */
  COMPACT("compact"),
  /** Plain ASCII chevron glyphs (<<< / >>> / ^^^) for legacy band fonts. */
  ASCII("ascii");

  companion object {
    fun fromWire(value: String?): MapsNavStyle? = entries.firstOrNull { it.wire == value }
  }
}

/** Distance thresholds (meters) that trigger a fresh alert on the same maneuver. */
internal enum class MapsNavCadence(val wire: String, val thresholdsMeters: IntArray) {
  /** Fewer wrist buzzes while riding: 500 m, 200 m, 50 m. */
  ESSENTIAL("essential", intArrayOf(500, 200, 50)),
  /** Extra cue before tight turns: 500 m, 200 m, 100 m, 50 m. */
  FREQUENT("frequent", intArrayOf(500, 200, 100, 50));

  companion object {
    fun fromWire(value: String?): MapsNavCadence? = entries.firstOrNull { it.wire == value }
  }
}

/** Persisted user preferences for Google Maps turn-by-turn relay. */
internal data class MapsNavConfig(
  val enabled: Boolean = false,
  val style: MapsNavStyle = MapsNavStyle.NOTHING,
  val cadence: MapsNavCadence = MapsNavCadence.ESSENTIAL,
)

/** Raw, Android-free snapshot of a Google Maps navigation notification. */
internal data class MapsNoticeInput(
  val title: String,
  val text: String = "",
  val subText: String = "",
  val chipText: String = "",
  val iconDirection: MapsDirection? = null,
  val iconRoundabout: Boolean = false,
)

/** Verified navigation instruction ready for throttling and formatting. */
internal data class ParsedMapsNav(
  val direction: MapsDirection,
  val distanceText: String?,
  val distanceMeters: Int?,
  val road: String,
  val roundabout: Boolean = false,
)

/** Formatted notification payload sent over BLE `02/01`. */
internal data class FormattedMapsAlert(
  val title: String,
  val body: String,
)
