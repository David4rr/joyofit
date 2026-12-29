package com.joyodigitama.huaweiwear

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Pure-JVM geometric classifier for Google Maps navigation `largeIcon` bitmaps (48x48 ARGB).
 *
 * Scores candidate compass headings by verifying a true arrowhead wedge: open space in front of
 * the tip, symmetric triangular expansion on both wings, sharp barb drop on BOTH sides, and a
 * continuous central shaft behind the barbs (rejecting L-elbows and flat shaft ends).
 */
internal object MapsArrowClassifier {
  const val GRID_SIZE = MapsArrowMask.GRID_SIZE

  private const val SQRT2_INV = 0.7071067811865475

  data class Classification(
    val direction: MapsDirection,
    val roundabout: Boolean = false,
  )

  private data class Heading(
    val direction: MapsDirection,
    val dx: Double,
    val dy: Double,
  )

  private val HEADINGS = listOf(
    Heading(MapsDirection.STRAIGHT, 0.0, -1.0),
    Heading(MapsDirection.SLIGHT_LEFT, -SQRT2_INV, -SQRT2_INV),
    Heading(MapsDirection.SLIGHT_RIGHT, SQRT2_INV, -SQRT2_INV),
    Heading(MapsDirection.LEFT, -1.0, 0.0),
    Heading(MapsDirection.RIGHT, 1.0, 0.0),
    Heading(MapsDirection.U_TURN, 0.0, 1.0),
  )

  fun classify(argb: IntArray): Classification? {
    val fg = MapsArrowMask.extractForeground(argb) ?: return null
    val roundabout = MapsArrowMask.hasRoundaboutRing(fg)

    var bestHeading: Heading? = null
    var bestScore = 0.0
    var secondScore = 0.0

    for (heading in HEADINGS) {
      val score = scoreHeading(fg, heading)
      if (score > bestScore) {
        secondScore = bestScore
        bestScore = score
        bestHeading = heading
      } else if (score > secondScore) {
        secondScore = score
      }
    }

    if (bestHeading == null || bestScore < MIN_WEDGE_SCORE) {
      return if (roundabout) Classification(MapsDirection.ROUNDABOUT, roundabout = true) else null
    }
    if (secondScore > 0.0 && bestScore < secondScore * 1.12) {
      return if (roundabout) Classification(MapsDirection.ROUNDABOUT, roundabout = true) else null
    }
    if (bestHeading.direction == MapsDirection.U_TURN && !MapsArrowMask.hasTopArch(fg)) {
      return if (roundabout) Classification(MapsDirection.ROUNDABOUT, roundabout = true) else null
    }

    return Classification(bestHeading.direction, roundabout = roundabout)
  }

  private fun scoreHeading(fg: BooleanArray, heading: Heading): Double {
    val px = -heading.dy
    val py = heading.dx
    if (heading.direction == MapsDirection.U_TURN) {
      // Check left and right halves separately so a shorter arrowhead leg still beats a longer entry shaft.
      val leftScore = findTip(fg, heading, 0, GRID_SIZE / 2)?.let { evaluateWedge(fg, it.first, it.second, heading, px, py) } ?: 0.0
      val rightScore = findTip(fg, heading, GRID_SIZE / 2, GRID_SIZE)?.let { evaluateWedge(fg, it.first, it.second, heading, px, py) } ?: 0.0
      return max(leftScore, rightScore)
    }
    val tip = findTip(fg, heading, 0, GRID_SIZE) ?: return 0.0
    return evaluateWedge(fg, tip.first, tip.second, heading, px, py)
  }

  private fun findTip(fg: BooleanArray, h: Heading, xMin: Int, xMax: Int): Pair<Double, Double>? {
    var maxProj = Double.NEGATIVE_INFINITY
    for (y in 0 until GRID_SIZE) {
      for (x in xMin until xMax) {
        if (!fg[y * GRID_SIZE + x]) continue
        val proj = x * h.dx + y * h.dy
        if (proj > maxProj) maxProj = proj
      }
    }
    if (maxProj == Double.NEGATIVE_INFINITY) return null

    var sumX = 0.0
    var sumY = 0.0
    var count = 0
    for (y in 0 until GRID_SIZE) {
      for (x in xMin until xMax) {
        if (!fg[y * GRID_SIZE + x]) continue
        val proj = x * h.dx + y * h.dy
        if (proj >= maxProj - 1.5) {
          sumX += x
          sumY += y
          count++
        }
      }
    }
    if (count == 0 || count > 18) return null
    return (sumX / count) to (sumY / count)
  }

  /** Scores how cleanly pixels behind `(tipX, tipY)` form a symmetric arrowhead + central shaft. */
  private fun evaluateWedge(
    fg: BooleanArray,
    tipX: Double,
    tipY: Double,
    h: Heading,
    px: Double,
    py: Double,
  ): Double {
    // Open clearance directly in front of the tip.
    if (sample(fg, tipX + h.dx * 2.5, tipY + h.dy * 2.5)) return 0.0

    val widths = DoubleArray(MAX_DEPTH + 1)
    val leftExtents = DoubleArray(MAX_DEPTH + 1)
    val rightExtents = DoubleArray(MAX_DEPTH + 1)
    val spineFilled = BooleanArray(MAX_DEPTH + 1)

    for (d in 1..MAX_DEPTH) {
      val cx = tipX - h.dx * d
      val cy = tipY - h.dy * d
      val center = sample(fg, cx, cy) || sample(fg, cx + px * 0.6, cy + py * 0.6) || sample(fg, cx - px * 0.6, cy - py * 0.6)
      spineFilled[d] = center
      val maxWing = min(14, (d * 1.4 + 2.5).toInt())
      val left = if (center) scanSide(fg, cx, cy, -px, -py, maxWing) else 0.0
      val right = if (center) scanSide(fg, cx, cy, px, py, maxWing) else 0.0
      leftExtents[d] = left
      rightExtents[d] = right
      widths[d] = if (center) left + right + 1.0 else 0.0
    }

    val headSpineHits = (2..8).count { spineFilled[it] }
    if (headSpineHits < 5) return 0.0

    // Early bilateral symmetry immediately behind the tip rejects one-sided barb corners.
    var earlyBothSides = 0
    var earlySumL = 0.0
    var earlySumR = 0.0
    for (d in 3..6) {
      if (leftExtents[d] >= 1.0 && rightExtents[d] >= 1.0) earlyBothSides++
      earlySumL += leftExtents[d]
      earlySumR += rightExtents[d]
    }
    if (earlyBothSides < 3 || earlySumL < 4.0 || earlySumR < 4.0) return 0.0
    if (min(earlySumL, earlySumR) / max(earlySumL, earlySumR) < 0.45) return 0.0

    val tipWidth = (widths[1] + widths[2]) * 0.5
    var peakDepth = 4
    var peakWidth = 0.0
    for (d in 4..12) {
      if (widths[d] > peakWidth) {
        peakWidth = widths[d]
        peakDepth = d
      }
    }

    val expansion = peakWidth - tipWidth
    if (expansion < 4.5 || peakWidth < 8.0) return 0.0

    val wingL = leftExtents[peakDepth]
    val wingR = rightExtents[peakDepth]
    if (wingL < 2.5 || wingR < 2.5) return 0.0
    val symmetry = min(wingL, wingR) / max(wingL, wingR)
    if (symmetry < 0.55) return 0.0

    // Behind the barbs, a real navigation arrow has a continuous central shaft AND both wings narrow.
    val behindStart = peakDepth + 2
    val behindEnd = min(MAX_DEPTH, peakDepth + 5)
    if (behindStart > behindEnd) return 0.0

    val shaftHits = (behindStart..behindEnd).count { spineFilled[it] }
    if (shaftHits < 2) return 0.0

    var minBehind = peakWidth
    var minBehindL = wingL
    var minBehindR = wingR
    for (d in behindStart..behindEnd) {
      if (spineFilled[d]) {
        if (widths[d] < minBehind) minBehind = widths[d]
        if (leftExtents[d] < minBehindL) minBehindL = leftExtents[d]
        if (rightExtents[d] < minBehindR) minBehindR = rightExtents[d]
      }
    }

    val barbDrop = peakWidth - minBehind
    val dropL = wingL - minBehindL
    val dropR = wingR - minBehindR
    if (barbDrop < 3.5 || dropL < 1.5 || dropR < 1.5) return 0.0

    val midWidth = widths[max(2, peakDepth / 2)]
    val monoBonus = if (midWidth > tipWidth && midWidth <= peakWidth) 1.2 else 0.85
    return (expansion * 0.5 + barbDrop * 0.9) * symmetry * monoBonus
  }

  private fun scanSide(fg: BooleanArray, cx: Double, cy: Double, sx: Double, sy: Double, maxStep: Int): Double {
    var extent = 0.0
    var gaps = 0
    for (step in 1..maxStep) {
      if (sample(fg, cx + sx * step, cy + sy * step)) {
        extent = step.toDouble()
        gaps = 0
      } else {
        gaps++
        if (gaps >= 2) break
      }
    }
    return extent
  }

  private fun sample(fg: BooleanArray, x: Double, y: Double): Boolean {
    val ix = x.roundToInt()
    val iy = y.roundToInt()
    if (ix < 0 || ix >= GRID_SIZE || iy < 0 || iy >= GRID_SIZE) return false
    return fg[iy * GRID_SIZE + ix]
  }

  private const val MAX_DEPTH = 18
  private const val MIN_WEDGE_SCORE = 5.5
}
