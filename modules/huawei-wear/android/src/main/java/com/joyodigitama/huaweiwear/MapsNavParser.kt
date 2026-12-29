package com.joyodigitama.huaweiwear

import java.util.Locale
import kotlin.math.roundToInt

/**
 * Pure-JVM parser for Google Maps turn-by-turn notifications (Indonesian & English).
 *
 * Handles classic (`title = "200 m"`, `text = "Jl. Sudirman"` + icon), combined (`"200 m - Jl. X"`),
 * and Android 15/16 explicit-text formats (`"Belok kiri ke Jl. X"` + chip/text distance).
 * Non-navigation or unverified notifications return `null` (fail-fast, zero guessed directions).
 */
internal object MapsNavParser {
  private val DISTANCE_REGEX = Regex(
    """(?i)\b(\d+(?:[.,]\d+)?)\s*(km|m|mi|ft)\b""",
  )
  private val LEADING_DISTANCE_REGEX = Regex(
    """(?i)^\s*(\d+(?:[.,]\d+)?)\s*(km|m|mi|ft)\b""",
  )
  private val SEPARATOR_PREFIX = Regex("""^[\s\-–—·•,:]+""")
  private val WHITESPACE = Regex("""\s+""")

  /** Phrases that identify non-navigation Google Maps notifications so they are never misread. */
  private val NON_NAV_PATTERNS = listOf(
    "mengunduh peta",
    "downloading offline",
    "offline map",
    "peta offline",
    "ulas tempat",
    "rate this",
    "bagikan lokasi",
    "location sharing",
    "timeline",
    "linimasa",
  )

  private val DIRECTION_RULES: List<Pair<MapsDirection, List<String>>> = listOf(
    MapsDirection.ARRIVE to listOf(
      "tiba di",
      "anda telah tiba",
      "telah sampai",
      "tujuan di",
      "tujuan ada",
      "you have arrived",
      "arrived at",
      "destination is",
      "destination on",
    ),
    MapsDirection.U_TURN to listOf(
      "putar balik",
      "u-turn",
      "make a u-turn",
      "u turn",
    ),
    MapsDirection.ROUNDABOUT to listOf(
      "bundaran",
      "roundabout",
      "rotary",
    ),
    MapsDirection.SLIGHT_LEFT to listOf(
      "serong kiri",
      "tetap di kiri",
      "ambil kiri",
      "agak ke kiri",
      "slight left",
      "keep left",
      "bear left",
      "merge left",
    ),
    MapsDirection.SLIGHT_RIGHT to listOf(
      "serong kanan",
      "tetap di kanan",
      "ambil kanan",
      "agak ke kanan",
      "slight right",
      "keep right",
      "bear right",
      "merge right",
    ),
    MapsDirection.LEFT to listOf(
      "belok kiri",
      "belok tajam kiri",
      "belok tajam ke kiri",
      "ke kiri",
      "turn left",
      "sharp left",
      "exit left",
    ),
    MapsDirection.RIGHT to listOf(
      "belok kanan",
      "belok tajam kanan",
      "belok tajam ke kanan",
      "ke kanan",
      "turn right",
      "sharp right",
      "exit right",
    ),
    MapsDirection.STRAIGHT to listOf(
      "lurus terus",
      "jalan lurus",
      "lanjutkan lurus",
      "lanjutkan ke",
      "lanjutkan di",
      "ke arah",
      "go straight",
      "continue straight",
      "continue onto",
      "continue on",
      "head north",
      "head south",
      "head east",
      "head west",
      "head toward",
    ),
  )

  fun parse(notice: MapsNoticeInput): ParsedMapsNav? {
    val title = clean(notice.title)
    val text = clean(notice.text)
    val subText = clean(notice.subText)
    val chip = clean(notice.chipText)
    if (title.isEmpty() && text.isEmpty()) return null

    val combinedLower = "$title $text".lowercase(Locale.ROOT)
    if (NON_NAV_PATTERNS.any { combinedLower.contains(it) }) return null

    val distInTitle = DISTANCE_REGEX.find(title)
    val distInText = if (distInTitle == null) LEADING_DISTANCE_REGEX.find(text) else null
    val distInChip = if (distInTitle == null && distInText == null) DISTANCE_REGEX.find(chip) else null
    val distMatch = distInTitle ?: distInText ?: distInChip
    val distanceMeters = distMatch?.let(::toMeters)
    val distanceText = distanceMeters?.let(::formatDistance)

    val titleWithoutDist = if (distInTitle != null) stripMatch(title, distInTitle) else title
    val textWithoutDist = if (distInText != null) stripMatch(text, distInText) else text

    val textDir = detectDirection(titleWithoutDist) ?: detectDirection(textWithoutDist)
    val isRoundaboutText = textDir == MapsDirection.ROUNDABOUT ||
      combinedLower.contains("bundaran") || combinedLower.contains("roundabout")
    val roundabout = notice.iconRoundabout || isRoundaboutText

    // Explicit text direction wins for ARRIVE / U_TURN / ROUNDABOUT; otherwise prefer text, then verified bitmap icon.
    val direction = when {
      textDir == MapsDirection.ARRIVE -> MapsDirection.ARRIVE
      textDir == MapsDirection.U_TURN -> MapsDirection.U_TURN
      roundabout && notice.iconDirection != null && notice.iconDirection != MapsDirection.ROUNDABOUT -> notice.iconDirection
      textDir != null -> textDir
      notice.iconDirection != null -> notice.iconDirection
      else -> return null
    }

    // Without either a distance, an arrival, or an explicit icon/direction with road context, reject ambiguous alerts.
    val road = extractRoad(titleWithoutDist, textWithoutDist, subText)
    if (distanceMeters == null && direction != MapsDirection.ARRIVE && road.isEmpty()) return null

    return ParsedMapsNav(
      direction = direction,
      distanceText = distanceText,
      distanceMeters = distanceMeters,
      road = road,
      roundabout = roundabout,
    )
  }

  private fun detectDirection(raw: String): MapsDirection? {
    if (raw.isEmpty()) return null
    val lower = raw.lowercase(Locale.ROOT)
    for ((dir, phrases) in DIRECTION_RULES) {
      if (phrases.any { lower.contains(it) }) return dir
    }
    return null
  }

  private fun extractRoad(titleRest: String, textRest: String, subText: String): String {
    // Prefer the part carrying the street name (classic puts road in text, combined puts it in titleRest).
    val candidate = when {
      textRest.isNotEmpty() && !looksLikeEtaOnly(textRest) -> textRest
      titleRest.isNotEmpty() -> titleRest
      textRest.isNotEmpty() -> textRest
      else -> subText
    }
    val cleaned = candidate
      .replace(Regex("""(?i)\s*[·•\-–—]\s*(?:tiba|eta|arriving|menit|mnt|min|jam|hr).*$"""), "")
      .trim()
    return if (cleaned.length > MAX_ROAD_CHARS) cleaned.substring(0, MAX_ROAD_CHARS - 1).trimEnd() + "…" else cleaned
  }

  private fun looksLikeEtaOnly(s: String): Boolean {
    val lower = s.lowercase(Locale.ROOT)
    return Regex("""^\d+\s*(?:mnt|menit|min|jam|hr)\b""").containsMatchIn(lower) &&
      (lower.contains("tiba") || lower.contains("eta") || lower.contains("·") || lower.contains("-"))
  }

  private fun stripMatch(source: String, match: MatchResult): String {
    val before = source.substring(0, match.range.first).trim()
    val after = source.substring(match.range.last + 1).replace(SEPARATOR_PREFIX, "").trim()
    return listOf(before, after).filter { it.isNotEmpty() }.joinToString(" ")
  }

  internal fun toMeters(match: MatchResult): Int? {
    val valueStr = match.groupValues[1].replace(',', '.')
    val unit = match.groupValues[2].lowercase(Locale.ROOT)
    val value = valueStr.toDoubleOrNull() ?: return null
    if (!value.isFinite() || value < 0.0 || value > 100_000.0) return null
    val meters = when (unit) {
      "m" -> value
      "km" -> value * 1000.0
      "ft" -> value * 0.3048
      "mi" -> value * 1609.344
      else -> return null
    }
    if (!meters.isFinite() || meters > Int.MAX_VALUE / 2) return null
    return meters.roundToInt()
  }

  internal fun formatDistance(meters: Int): String = when {
    meters < 0 -> "0 m"
    meters < 1000 -> "$meters m"
    meters < 10_000 -> String.format(Locale.US, "%.1f km", meters / 1000.0)
    else -> "${meters / 1000} km"
  }

  private fun clean(raw: String): String =
    raw.filter { !Character.isISOControl(it) || it == ' ' || it == '\n' || it == '\t' }
      .replace(WHITESPACE, " ")
      .trim()

  private const val MAX_ROAD_CHARS = 48
}
