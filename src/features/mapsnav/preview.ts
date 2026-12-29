import type { MapsNavDirection, MapsNavStyle } from '@/wear';

/** Ordered maneuvers offered in the Band 10 live HUD preview and test sender. */
export const MAPS_NAV_DIRECTIONS: readonly MapsNavDirection[] = [
  'left',
  'right',
  'straight',
  'slight_left',
  'slight_right',
  'u_turn',
  'roundabout',
  'arrive',
] as const;

/** 6x7 Nothing-style dot-matrix templates (`#` = ● lit, `.` = ○ unlit). Mirrors `MapsNavFormatter.kt`. */
export const NOTHING_MATRIX: Record<MapsNavDirection, readonly string[]> = {
  straight: [
    '...#...',
    '..###..',
    '.#####.',
    '...#...',
    '...#...',
    '...#...',
  ],
  left: [
    '..#....',
    '.##....',
    '#######',
    '#######',
    '.##....',
    '..#....',
  ],
  right: [
    '....#..',
    '....##.',
    '#######',
    '#######',
    '....##.',
    '....#..',
  ],
  slight_left: [
    '#####..',
    '####...',
    '###....',
    '##.#...',
    '#...#..',
    '.....#.',
  ],
  slight_right: [
    '..#####',
    '...####',
    '....###',
    '...#.##',
    '..#...#',
    '.#.....',
  ],
  u_turn: [
    '.#####.',
    '#.....#',
    '#...#.#',
    '#...###',
    '#....#.',
    '#......',
  ],
  roundabout: [
    '..###..',
    '.#...#.',
    '#..#..#',
    '.#...#.',
    '..###..',
    '...#...',
  ],
  arrive: [
    '.#.....',
    '.#####.',
    '.#####.',
    '.#.....',
    '.#.....',
    '###....',
  ],
};

const BLOCK_MATRIX: Record<MapsNavDirection, readonly string[]> = {
  straight: ['·  ▲▲  ', '· ████ ', '·██████', '·  ██  ', '·  ██  ', '·  ██  '],
  left: ['·  █   ', '· ██   ', '·◀█████', '·◀█████', '· ██   ', '·  █   '],
  right: ['·   █  ', '·   ██ ', '·█████▶', '·█████▶', '·   ██ ', '·   █  '],
  slight_left: ['·████  ', '·███   ', '·████  ', '·█  ██ ', '·    ██', '·     █'],
  slight_right: ['·  ████', '·   ███', '·  ████', '· ██  █', '·██    ', '·█     '],
  u_turn: ['· ████ ', '·██  ██', '·██  ██', '·██ ▼██', '·██  ▼ ', '·██    '],
  roundabout: ['· ████ ', '·██  ██', '·██  ██', '· ████ ', '·  ██  ', '·  ██  '],
  arrive: ['· █████', '· █████', '· █████', '· █    ', '· █    ', '·███   '],
};

const COMPACT_GLYPH: Record<MapsNavDirection, string> = {
  straight: '↑↑↑',
  left: '←←←',
  right: '→→→',
  slight_left: '↖↖',
  slight_right: '↗↗',
  u_turn: '↷',
  roundabout: '◎',
  arrive: '★',
};

const ASCII_GLYPH: Record<MapsNavDirection, string> = {
  straight: '^^^',
  left: '<<<',
  right: '>>>',
  slight_left: '<<^',
  slight_right: '^>>',
  u_turn: 'UUU',
  roundabout: '(O)',
  arrive: '[*]',
};

const LABELS_ID: Record<MapsNavDirection, string> = {
  straight: 'LURUS',
  left: 'BELOK KIRI',
  right: 'BELOK KANAN',
  slight_left: 'SERONG KIRI',
  slight_right: 'SERONG KANAN',
  u_turn: 'PUTAR BALIK',
  roundabout: 'BUNDARAN',
  arrive: 'TIBA · TUJUAN',
};

const LABELS_EN: Record<MapsNavDirection, string> = {
  straight: 'STRAIGHT',
  left: 'TURN LEFT',
  right: 'TURN RIGHT',
  slight_left: 'SLIGHT LEFT',
  slight_right: 'SLIGHT RIGHT',
  u_turn: 'U-TURN',
  roundabout: 'ROUNDABOUT',
  arrive: 'ARRIVED',
};

export interface MapsNavPreviewData {
  distance: string | null;
  action: string;
  road: string;
  matrix: readonly string[] | null;
  textLines: readonly string[] | null;
}

/** Builds the Band 10 HUD preview matching the BLE `02/01` payload sent by Kotlin. */
export function buildMapsNavPreview(
  direction: MapsNavDirection,
  style: MapsNavStyle,
  locale: string,
): MapsNavPreviewData {
  const isId = locale.toLowerCase().startsWith('id');
  const distance = direction === 'arrive' ? null : '200 M';
  const action = (isId ? LABELS_ID : LABELS_EN)[direction];
  const road = isId ? 'Jl. Jend. Sudirman' : 'Sudirman St';

  if (style === 'nothing') {
    return { distance, action, road, matrix: NOTHING_MATRIX[direction], textLines: null };
  }
  if (style === 'block') {
    return { distance, action, road, matrix: null, textLines: BLOCK_MATRIX[direction] };
  }
  const glyph = style === 'compact' ? COMPACT_GLYPH[direction] : ASCII_GLYPH[direction];
  return { distance, action, road, matrix: null, textLines: [`${glyph} ${distance ?? action}`] };
}
