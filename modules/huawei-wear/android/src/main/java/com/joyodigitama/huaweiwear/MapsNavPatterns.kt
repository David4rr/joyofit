package com.joyodigitama.huaweiwear

/**
 * Arrow glyphs, Nothing-style 7-dot proximity bar, and full-screen 9x9 LED patterns for Huawei Band 10.
 */
internal object MapsNavPatterns {
  /** Single crisp directional glyph for Opsi A (Nothing Minimalis): zero multi-row font drift on Band 10. */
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

  /** Ultra-bold directional banner glyphs (Opsi B / Compact). */
  val COMPACT: Map<MapsDirection, String> = mapOf(
    MapsDirection.STRAIGHT to "↑↑↑",
    MapsDirection.LEFT to "←←←",
    MapsDirection.RIGHT to "→→→",
    MapsDirection.SLIGHT_LEFT to "↖↖",
    MapsDirection.SLIGHT_RIGHT to "↗↗",
    MapsDirection.U_TURN to "↷↷",
    MapsDirection.ROUNDABOUT to "◎",
    MapsDirection.ARRIVE to "★",
  )

  /** 5x5 solid block arrows (`#`=█, `a`=▲, `b`=▼, `l`=◀, `r`=▶, `.`=space), anchored with `·`. */
  val BLOCK: Map<MapsDirection, List<String>> = mapOf(
    MapsDirection.STRAIGHT to listOf("..a..", ".###.", "#####", "..#..", "..#.."),
    MapsDirection.LEFT to listOf("..#..", ".##..", "l####", ".##.#", "..#.#"),
    MapsDirection.RIGHT to listOf("..#..", "..##.", "####r", "#.##.", "#.#.."),
    MapsDirection.SLIGHT_LEFT to listOf("####.", "###..", "##.#.", "#...#", "....#"),
    MapsDirection.SLIGHT_RIGHT to listOf(".####", "..###", ".#.##", "#...#", "#...."),
    MapsDirection.U_TURN to listOf(".###.", "#...#", "#.#b#", "#..b.", "#...."),
    MapsDirection.ROUNDABOUT to listOf(".###.", "#...#", "#.#.#", "#...#", "..#.."),
    MapsDirection.ARRIVE to listOf(".####", ".####", ".#...", ".#...", "###.."),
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

  /**
   * 9x9 high-precision Nothing Glyph Matrix drawn pixel-accurately onto the optional full-screen
   * Photo Watch Face HUD (`#` = pure white LED, `!` = Nothing signature red LED, `.` = dim matrix LED).
   */
  val FULLSCREEN_GLYPH: Map<MapsDirection, List<String>> = mapOf(
    MapsDirection.STRAIGHT to listOf(
      "....!....",
      "...###...",
      "..#####..",
      ".#######.",
      "##.###.##",
      "...###...",
      "...###...",
      "...###...",
      "...###...",
    ),
    MapsDirection.LEFT to listOf(
      "...#.....",
      "..##.....",
      ".###.....",
      "!########",
      ".########",
      "..###..##",
      "...#...##",
      ".......##",
      ".......##",
    ),
    MapsDirection.RIGHT to listOf(
      ".....#...",
      ".....##..",
      ".....###.",
      "########!",
      "########.",
      "##..###..",
      "##...#...",
      "##.......",
      "##.......",
    ),
    MapsDirection.SLIGHT_LEFT to listOf(
      "!#####...",
      "######...",
      "#####....",
      "####.#...",
      "###...#..",
      "##.....#.",
      ".......##",
      ".......##",
      ".......##",
    ),
    MapsDirection.SLIGHT_RIGHT to listOf(
      "...#####!",
      "...######",
      "....#####",
      "...#.####",
      "..#...###",
      ".#.....##",
      "##.......",
      "##.......",
      "##.......",
    ),
    MapsDirection.U_TURN to listOf(
      ".######..",
      "########.",
      "##....##.",
      "##....##.",
      "##..#####",
      "##...###.",
      "##....!..",
      "##.......",
      "##.......",
    ),
    MapsDirection.ROUNDABOUT to listOf(
      "..#####..",
      ".##...##.",
      "##.....##",
      "##..!..##",
      "##.....##",
      ".##...##.",
      "..#####..",
      "....#....",
      "....#....",
    ),
    MapsDirection.ARRIVE to listOf(
      "..#!!!!!!",
      "..#!!!!!!",
      "..#!!!!!!",
      "..#!!!!!!",
      "..#......",
      "..#......",
      "..#......",
      ".###.....",
      "#####....",
    ),
  )

  private const val BAR_DOTS = 7
}
