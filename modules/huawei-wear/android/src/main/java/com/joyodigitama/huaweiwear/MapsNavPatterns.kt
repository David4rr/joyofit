package com.joyodigitama.huaweiwear

/**
 * Proportional 7x7 Nothing dot-matrix notification arrows, 5x5 block arrows, and 7-dot proximity bar
 * for Huawei Band 10 (`02/01` BLE notifications only).
 */
internal object MapsNavPatterns {
  /**
   * 7x7 sleek Nothing dot-matrix arrows (`#` and `!` -> `●`, `.` -> `○`, zero spaces).
   * Fits Band 10's 194x368 notification card without horizontal wrap or scrolling:
   * - LEFT/RIGHT: exact 90-degree rotations of STRAIGHT (zero bulky bottom stems)
   * - SLIGHT_LEFT/SLIGHT_RIGHT: diagonal-symmetric 45-degree arrows with uniform stroke weight
   */
  val NOTHING: Map<MapsDirection, List<String>> = mapOf(
    MapsDirection.STRAIGHT to listOf(
      "...!...",
      "..###..",
      ".##.##.",
      "##.#.##",
      "...#...",
      "...#...",
      "...#...",
    ),
    MapsDirection.LEFT to listOf(
      "...#...",
      "..##...",
      ".##....",
      "!######",
      ".##....",
      "..##...",
      "...#...",
    ),
    MapsDirection.RIGHT to listOf(
      "...#...",
      "...##..",
      "....##.",
      "######!",
      "....##.",
      "...##..",
      "...#...",
    ),
    MapsDirection.SLIGHT_LEFT to listOf(
      "!###...",
      "##.....",
      "#.#....",
      "#..#...",
      "....#..",
      ".....#.",
      "......#",
    ),
    MapsDirection.SLIGHT_RIGHT to listOf(
      "...###!",
      ".....##",
      "....#.#",
      "...#..#",
      "..#....",
      ".#.....",
      "#......",
    ),
    MapsDirection.U_TURN to listOf(
      ".####..",
      "#....#.",
      "#....#.",
      "#....#.",
      "#...###",
      "#....!.",
      "#......",
    ),
    MapsDirection.ROUNDABOUT to listOf(
      "..###..",
      ".#...#.",
      "#..!..#",
      ".#...#.",
      "..###..",
      "...#...",
      "...#...",
    ),
    MapsDirection.ARRIVE to listOf(
      "..###..",
      ".#####.",
      "##.!.##",
      ".#####.",
      "..###..",
      "...#...",
      "..###..",
    ),
  )

  /** Single crisp directional glyph for Minimal (`compact`) style. */
  val SINGLE_GLYPH: Map<MapsDirection, String> = mapOf(
    MapsDirection.STRAIGHT to "↑",
    MapsDirection.LEFT to "←",
    MapsDirection.RIGHT to "→",
    MapsDirection.SLIGHT_LEFT to "↖",
    MapsDirection.SLIGHT_RIGHT to "↗",
    MapsDirection.U_TURN to "↷",
    MapsDirection.ROUNDABOUT to "◎",
    MapsDirection.ARRIVE to "★",
  )

  /**
   * Proportional 5x5 solid block arrows (`#`=█, `a`=▲, `b`=▼, `l`=◀, `r`=▶, `.`=space), anchored with `·`.
   * Pure symmetric LEFT/RIGHT (zero bulky bottom stem) and balanced 3x3 head + 2-wide diagonal shaft on SLIGHT turns.
   */
  val BLOCK: Map<MapsDirection, List<String>> = mapOf(
    MapsDirection.STRAIGHT to listOf("..a..", ".###.", "#####", "..#..", "..#.."),
    MapsDirection.LEFT to listOf("..#..", ".##..", "l####", ".##..", "..#.."),
    MapsDirection.RIGHT to listOf("..#..", "..##.", "####r", "..##.", "..#.."),
    MapsDirection.SLIGHT_LEFT to listOf("###..", "###..", "#.##.", "..##.", "...##"),
    MapsDirection.SLIGHT_RIGHT to listOf("..###", "..###", ".##.#", ".##..", "##..."),
    MapsDirection.U_TURN to listOf(".###.", "#...#", "#.###", "#..b.", "#...."),
    MapsDirection.ROUNDABOUT to listOf(".###.", "#...#", "#.#.#", ".###.", "..#.."),
    MapsDirection.ARRIVE to listOf(".###.", ".###.", ".#...", ".#...", "###.."),
  )

  val ASCII: Map<MapsDirection, String> = mapOf(
    MapsDirection.STRAIGHT to "^^^",
    MapsDirection.LEFT to "<<<",
    MapsDirection.RIGHT to ">>>",
    MapsDirection.SLIGHT_LEFT to "<<^",
    MapsDirection.SLIGHT_RIGHT to "^>>",
    MapsDirection.U_TURN to "UUU",
    MapsDirection.ROUNDABOUT to "(O)",
    MapsDirection.ARRIVE to "[*]",
  )

  /**
   * Single-row 7-dot Nothing proximity bar (`●` filled as you approach the turn, `○` remaining).
   * Returns `null` when distance is unknown (zero fake defaults).
   */
  fun proximityBar(distanceMeters: Int?, direction: MapsDirection): String? {
    val filled = when {
      direction == MapsDirection.ARRIVE -> BAR_DOTS
      distanceMeters == null || distanceMeters < 0 -> return null
      distanceMeters <= 50 -> 7
      distanceMeters <= 100 -> 6
      distanceMeters <= 150 -> 5
      distanceMeters <= 250 -> 4
      distanceMeters <= 400 -> 3
      distanceMeters <= 600 -> 2
      else -> 1
    }
    return buildString(BAR_DOTS) {
      repeat(filled) { append('●') }
      repeat(BAR_DOTS - filled) { append('○') }
    }
  }

  private const val BAR_DOTS = 7
}
