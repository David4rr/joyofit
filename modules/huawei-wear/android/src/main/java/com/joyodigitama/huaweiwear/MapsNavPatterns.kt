package com.joyodigitama.huaweiwear

/**
 * Compact 5x5 notification arrow templates for Huawei Band 10 (`02/01` text alerts).
 * Kept strictly 5 columns x 5 rows so proportional Band fonts never wrap lines or scroll off-screen.
 */
internal object MapsNavPatterns {
  /** 5x5 Nothing-style circular dot-matrix (`#` = ●, `.` = ○); crisp 90-degree turn stems, zero spaces. */
  val NOTHING: Map<MapsDirection, List<String>> = mapOf(
    MapsDirection.STRAIGHT to listOf("..#..", ".###.", "#.#.#", "..#..", "..#.."),
    MapsDirection.LEFT to listOf("..#..", ".##..", "#####", ".##.#", "..#.#"),
    MapsDirection.RIGHT to listOf("..#..", "..##.", "#####", "#.##.", "#.#.."),
    MapsDirection.SLIGHT_LEFT to listOf("####.", "###..", "##.#.", "#...#", "....#"),
    MapsDirection.SLIGHT_RIGHT to listOf(".####", "..###", ".#.##", "#...#", "#...."),
    MapsDirection.U_TURN to listOf(".###.", "#...#", "#.#.#", "#..#.", "#...."),
    MapsDirection.ROUNDABOUT to listOf(".###.", "#...#", "#.#.#", "#...#", "..#.."),
    MapsDirection.ARRIVE to listOf(".####", ".####", ".#...", ".#...", "###.."),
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

  val COMPACT: Map<MapsDirection, String> = mapOf(
    MapsDirection.STRAIGHT to "↑↑↑",
    MapsDirection.LEFT to "←←←",
    MapsDirection.RIGHT to "→→→",
    MapsDirection.SLIGHT_LEFT to "↖↖",
    MapsDirection.SLIGHT_RIGHT to "↗↗",
    MapsDirection.U_TURN to "↷",
    MapsDirection.ROUNDABOUT to "◎",
    MapsDirection.ARRIVE to "★",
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
   * 9x9 high-precision Nothing Glyph Matrix drawn pixel-accurately onto the full-screen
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
      "..#####..",
      ".#######.",
      "##.....##",
      "##.....##",
      "##...####",
      "##..####!",
      "##...###.",
      "##....!..",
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
}
