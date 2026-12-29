package com.joyodigitama.huaweiwear

import java.util.Locale

/**
 * Formats parsed Google Maps instructions for narrow Huawei Band displays (Band 10: 194x368).
 *
 * Default style is `NOTHING`: a 6x7 circular dot-matrix (`●` active, `○` dim) inspired by Nothing OS.
 * Every row contains exclusively equal-width circle glyphs with zero leading spaces so Band firmware
 * never collapses indentation. Trailing road names are clipped first to respect `contentLength`.
 */
internal object MapsNavFormatter {
  fun format(
    nav: ParsedMapsNav,
    style: MapsNavStyle,
    languageTag: String,
    contentLength: Int = 0,
  ): FormattedMapsAlert {
    val isIndonesian = languageTag.lowercase(Locale.ROOT).startsWith("id") ||
      languageTag.lowercase(Locale.ROOT).startsWith("in")
    val label = directionLabel(nav.direction, nav.roundabout, isIndonesian)
    val dist = nav.distanceText?.uppercase(Locale.ROOT)
    val title = when {
      nav.direction == MapsDirection.ARRIVE -> label
      dist != null -> "$dist · $label"
      else -> label
    }

    val visual = when (style) {
      MapsNavStyle.NOTHING -> renderNothing(nav.direction)
      MapsNavStyle.BLOCK -> renderBlock(nav.direction)
      MapsNavStyle.COMPACT -> "${MapsNavPatterns.COMPACT.getValue(nav.direction)} ${dist ?: label}"
      MapsNavStyle.ASCII -> "${MapsNavPatterns.ASCII.getValue(nav.direction)} ${dist ?: label}"
    }

    return FormattedMapsAlert(title = title, body = assembleBody(visual, nav.road, contentLength))
  }

  private fun renderNothing(direction: MapsDirection): String =
    MapsNavPatterns.NOTHING.getValue(direction).joinToString("\n") { row ->
      buildString(row.length) {
        for (ch in row) append(if (ch == '#') '●' else '○')
      }
    }

  private fun renderBlock(direction: MapsDirection): String =
    MapsNavPatterns.BLOCK.getValue(direction).joinToString("\n") { row ->
      buildString(row.length + 1) {
        append('·')
        for (ch in row) {
          append(
            when (ch) {
              '#' -> '█'
              'a' -> '▲'
              'b' -> '▼'
              'l' -> '◀'
              'r' -> '▶'
              else -> ' '
            },
          )
        }
      }
    }

  /** Preserves the visual arrow intact and clips only the trailing street name when constrained. */
  private fun assembleBody(visual: String, road: String, contentLength: Int): String {
    if (road.isEmpty()) return visual
    val full = "$visual\n$road"
    // NotificationPackets.truncate cuts at `contentLength - 13` when contentLength > 13.
    val budget = if (contentLength > 13) contentLength - 13 else Int.MAX_VALUE
    if (full.length <= budget) return full
    val roadBudget = budget - visual.length - 1
    if (roadBudget <= 3) return visual
    return "$visual\n${road.substring(0, roadBudget - 1).trimEnd()}…"
  }

  private fun directionLabel(direction: MapsDirection, roundabout: Boolean, indonesian: Boolean): String {
    if (roundabout && direction != MapsDirection.ROUNDABOUT && direction != MapsDirection.ARRIVE) {
      val dirShort = directionLabel(direction, roundabout = false, indonesian = indonesian)
      return if (indonesian) "BUNDARAN · $dirShort" else "ROUNDABOUT · $dirShort"
    }
    return if (indonesian) {
      when (direction) {
        MapsDirection.STRAIGHT -> "LURUS"
        MapsDirection.LEFT -> "BELOK KIRI"
        MapsDirection.RIGHT -> "BELOK KANAN"
        MapsDirection.SLIGHT_LEFT -> "SERONG KIRI"
        MapsDirection.SLIGHT_RIGHT -> "SERONG KANAN"
        MapsDirection.U_TURN -> "PUTAR BALIK"
        MapsDirection.ROUNDABOUT -> "BUNDARAN"
        MapsDirection.ARRIVE -> "TIBA · TUJUAN"
      }
    } else {
      when (direction) {
        MapsDirection.STRAIGHT -> "STRAIGHT"
        MapsDirection.LEFT -> "TURN LEFT"
        MapsDirection.RIGHT -> "TURN RIGHT"
        MapsDirection.SLIGHT_LEFT -> "SLIGHT LEFT"
        MapsDirection.SLIGHT_RIGHT -> "SLIGHT RIGHT"
        MapsDirection.U_TURN -> "U-TURN"
        MapsDirection.ROUNDABOUT -> "ROUNDABOUT"
        MapsDirection.ARRIVE -> "ARRIVED"
      }
    }
  }
}
