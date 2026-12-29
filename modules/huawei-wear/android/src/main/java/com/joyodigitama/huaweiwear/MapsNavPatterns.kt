package com.joyodigitama.huaweiwear

/** Visual arrow templates for Band 10 and legacy Huawei Band displays (`MapsNavFormatter`). */
internal object MapsNavPatterns {
  /** 6x7 Nothing-style dot-matrix templates (`#` = ●, `.` = ○); zero leading spaces. */
  val NOTHING: Map<MapsDirection, List<String>> = mapOf(
    MapsDirection.STRAIGHT to listOf("...#...", "..###..", ".#####.", "...#...", "...#...", "...#..."),
    MapsDirection.LEFT to listOf("..#....", ".##....", "#######", "#######", ".##....", "..#...."),
    MapsDirection.RIGHT to listOf("....#..", "....##.", "#######", "#######", "....##.", "....#.."),
    MapsDirection.SLIGHT_LEFT to listOf("#####..", "####...", "###....", "##.#...", "#...#..", ".....#."),
    MapsDirection.SLIGHT_RIGHT to listOf("..#####", "...####", "....###", "...#.##", "..#...#", ".#....."),
    MapsDirection.U_TURN to listOf(".#####.", "#.....#", "#...#.#", "#...###", "#....#.", "#......"),
    MapsDirection.ROUNDABOUT to listOf("..###..", ".#...#.", "#..#..#", ".#...#.", "..###..", "...#..."),
    MapsDirection.ARRIVE to listOf(".#.....", ".#####.", ".#####.", ".#.....", ".#.....", "###...."),
  )

  /** 6x6 solid block arrows (`#`=█, `a`=▲, `b`=▼, `l`=◀, `r`=▶, `.`=space), anchored with `·`. */
  val BLOCK: Map<MapsDirection, List<String>> = mapOf(
    MapsDirection.STRAIGHT to listOf("..aa..", ".####.", "######", "..##..", "..##..", "..##.."),
    MapsDirection.LEFT to listOf("..#...", ".##...", "l#####", "l#####", ".##...", "..#..."),
    MapsDirection.RIGHT to listOf("...#..", "...##.", "#####r", "#####r", "...##.", "...#.."),
    MapsDirection.SLIGHT_LEFT to listOf("####..", "###...", "####..", "#..##.", "....##", ".....#"),
    MapsDirection.SLIGHT_RIGHT to listOf("..####", "...###", "..####", ".##..#", "##....", "#....."),
    MapsDirection.U_TURN to listOf(".####.", "##..##", "##..##", "##.b##", "##..b.", "##...."),
    MapsDirection.ROUNDABOUT to listOf(".####.", "##..##", "##..##", ".####.", "..##..", "..##.."),
    MapsDirection.ARRIVE to listOf(".#####", ".#####", ".#####", ".#....", ".#....", "###..."),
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
}
