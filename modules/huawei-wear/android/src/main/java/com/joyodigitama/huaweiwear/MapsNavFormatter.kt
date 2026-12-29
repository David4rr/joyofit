package com.joyodigitama.huaweiwear

import java.util.Locale

/**
 * Formats parsed Google Maps instructions for narrow Huawei Band notification cards (Band 10: 194x368).
 *
 * Default style is `NOTHING`:
 * - Title: uppercase distance + maneuver (`200 M · BELOK KIRI`, `TIBA · TUJUAN`)
 * - Body: compact proportional 5x5 solid Nothing dot-matrix arrow (`●`/`○`, zero spaces) + street name.
 * `COMPACT` offers the single-line minimal card (`← 200 M`, maneuver label, 7-dot proximity bar, street).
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
    val isAscii = style == MapsNavStyle.ASCII
    val label = directionLabel(nav.direction, nav.roundabout, isIndonesian, ascii = isAscii)
    val dist = nav.distanceText?.uppercase(Locale.ROOT)

    return when (style) {
      MapsNavStyle.NOTHING -> formatNothingDotMatrix(nav, label, dist, contentLength)
      MapsNavStyle.COMPACT -> formatMinimalBar(nav, label, dist, isIndonesian, contentLength)
      MapsNavStyle.BLOCK -> formatBlock(nav, label, dist, contentLength)
      MapsNavStyle.ASCII -> formatBanner(nav, MapsNavPatterns.ASCII.getValue(nav.direction), label, dist, contentLength, ascii = true)
    }
  }

  private fun formatNothingDotMatrix(
    nav: ParsedMapsNav,
    label: String,
    dist: String?,
    contentLength: Int,
  ): FormattedMapsAlert {
    val title = when {
      nav.direction == MapsDirection.ARRIVE -> label
      dist != null -> "$dist · $label"
      else -> label
    }
    val matrix = MapsNavPatterns.NOTHING.getValue(nav.direction).joinToString("\n") { row ->
      buildString(row.length) {
        for (ch in row) append(if (ch == '#' || ch == '!') '●' else '○')
      }
    }
    return FormattedMapsAlert(title = title, body = assembleBody(matrix, nav.road, contentLength))
  }

  private fun formatMinimalBar(
    nav: ParsedMapsNav,
    label: String,
    dist: String?,
    isIndonesian: Boolean,
    contentLength: Int,
  ): FormattedMapsAlert {
    val glyph = MapsNavPatterns.SINGLE_GLYPH.getValue(nav.direction)
    val title = when {
      nav.direction == MapsDirection.ARRIVE -> "$glyph ${if (isIndonesian) "TIBA" else "ARRIVED"}"
      dist != null -> "$glyph $dist"
      else -> "$glyph $label"
    }
    val bar = MapsNavPatterns.proximityBar(nav.distanceMeters, nav.direction)
    val core = if (bar != null) "$label\n$bar" else label
    return FormattedMapsAlert(title = title, body = assembleBody(core, nav.road, contentLength))
  }

  private fun formatBanner(
    nav: ParsedMapsNav,
    banner: String,
    label: String,
    dist: String?,
    contentLength: Int,
    ascii: Boolean,
  ): FormattedMapsAlert {
    val title = when {
      nav.direction == MapsDirection.ARRIVE -> "$banner $label"
      dist != null -> "$banner $dist"
      else -> "$banner $label"
    }
    return FormattedMapsAlert(title = title, body = assembleBody(label, nav.road, contentLength, ascii))
  }

  private fun formatBlock(
    nav: ParsedMapsNav,
    label: String,
    dist: String?,
    contentLength: Int,
  ): FormattedMapsAlert {
    val title = when {
      nav.direction == MapsDirection.ARRIVE -> label
      dist != null -> "$dist · $label"
      else -> label
    }
    val visual = MapsNavPatterns.BLOCK.getValue(nav.direction).joinToString("\n") { row ->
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
    return FormattedMapsAlert(title = title, body = assembleBody(visual, nav.road, contentLength))
  }

  /** Preserves the arrow matrix/bar intact and clips only the trailing street name when constrained. */
  private fun assembleBody(core: String, road: String, contentLength: Int, ascii: Boolean = false): String {
    if (road.isEmpty()) return core
    val full = "$core\n$road"
    // NotificationPackets.truncate cuts at `contentLength - 13` when contentLength > 13.
    val budget = if (contentLength > 13) contentLength - 13 else Int.MAX_VALUE
    if (full.length <= budget) return full
    val roadBudget = budget - core.length - 1
    if (roadBudget <= 3) return core
    val ellipsis = if (ascii) "." else "…"
    return "$core\n${road.substring(0, roadBudget - 1).trimEnd()}$ellipsis"
  }

  private fun directionLabel(direction: MapsDirection, roundabout: Boolean, indonesian: Boolean, ascii: Boolean = false): String {
    val sep = if (ascii) "-" else "·"
    if (roundabout && direction != MapsDirection.ROUNDABOUT && direction != MapsDirection.ARRIVE) {
      val dirShort = directionLabel(direction, roundabout = false, indonesian = indonesian, ascii = ascii)
      return if (indonesian) "BUNDARAN $sep $dirShort" else "ROUNDABOUT $sep $dirShort"
    }
    return if (indonesian) {
      when (direction) {
        MapsDirection.STRAIGHT -> "LURUS TERUS"
        MapsDirection.LEFT -> "BELOK KIRI"
        MapsDirection.RIGHT -> "BELOK KANAN"
        MapsDirection.SLIGHT_LEFT -> "SERONG KIRI"
        MapsDirection.SLIGHT_RIGHT -> "SERONG KANAN"
        MapsDirection.U_TURN -> "PUTAR BALIK"
        MapsDirection.ROUNDABOUT -> "BUNDARAN"
        MapsDirection.ARRIVE -> "TIBA $sep TUJUAN"
      }
    } else {
      when (direction) {
        MapsDirection.STRAIGHT -> "GO STRAIGHT"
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
