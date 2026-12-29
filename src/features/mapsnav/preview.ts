import type { MapsNavDirection, MapsNavDisplayMode, MapsNavStyle } from '@/wear';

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

/** 9x9 high-precision Nothing Glyph Matrix rendered full-screen via Photo Watch Face (`MapsNavPatterns.FULLSCREEN_GLYPH`). */
export const FULLSCREEN_NOTHING_MATRIX: Record<MapsNavDirection, readonly string[]> = {
  straight: [
    '....!....',
    '...###...',
    '..#####..',
    '.#######.',
    '##.###.##',
    '...###...',
    '...###...',
    '...###...',
    '...###...',
  ],
  left: [
    '...#.....',
    '..##.....',
    '.###.....',
    '!########',
    '.########',
    '..###..##',
    '...#...##',
    '.......##',
    '.......##',
  ],
  right: [
    '.....#...',
    '.....##..',
    '.....###.',
    '########!',
    '########.',
    '##..###..',
    '##...#...',
    '##.......',
    '##.......',
  ],
  slight_left: [
    '!#####...',
    '######...',
    '#####....',
    '####.#...',
    '###...#..',
    '##.....#.',
    '.......##',
    '.......##',
    '.......##',
  ],
  slight_right: [
    '...#####!',
    '...######',
    '....#####',
    '...#.####',
    '..#...###',
    '.#.....##',
    '##.......',
    '##.......',
    '##.......',
  ],
  u_turn: [
    '..#####..',
    '.#######.',
    '##.....##',
    '##.....##',
    '##...####',
    '##..####!',
    '##...###.',
    '##....!..',
    '##.......',
  ],
  roundabout: [
    '..#####..',
    '.##...##.',
    '##.....##',
    '##..!..##',
    '##.....##',
    '.##...##.',
    '..#####..',
    '....#....',
    '....#....',
  ],
  arrive: [
    '..#!!!!!!',
    '..#!!!!!!',
    '..#!!!!!!',
    '..#!!!!!!',
    '..#......',
    '..#......',
    '..#......',
    '.###.....',
    '#####....',
  ],
};

/** Compact 5x5 Nothing notification matrix (`#` = ●, `.` = ○). Mirrors `MapsNavPatterns.NOTHING`. */
export const NOTHING_MATRIX: Record<MapsNavDirection, readonly string[]> = {
  straight: ['..#..', '.###.', '#.#.#', '..#..', '..#..'],
  left: ['..#..', '.##..', '#####', '.##.#', '..#.#'],
  right: ['..#..', '..##.', '#####', '#.##.', '#.#..'],
  slight_left: ['####.', '###..', '##.#.', '#...#', '....#'],
  slight_right: ['.####', '..###', '.#.##', '#...#', '#....'],
  u_turn: ['.###.', '#...#', '#.#.#', '#..#.', '#....'],
  roundabout: ['.###.', '#...#', '#.#.#', '#...#', '..#..'],
  arrive: ['.####', '.####', '.#...', '.#...', '###..'],
};

const BLOCK_MATRIX: Record<MapsNavDirection, readonly string[]> = {
  straight: ['·  ▲  ', '· ███ ', '·█████', '·  █  ', '·  █  '],
  left: ['·  █  ', '· ██  ', '·◀████', '· ██ █', '·  █ █'],
  right: ['·  █  ', '·  ██ ', '·████▶', '·█ ██ ', '·█ █  '],
  slight_left: ['·████ ', '·███  ', '·██ █ ', '·█   █', '·    █'],
  slight_right: ['· ████', '·  ███', '· █ ██', '·█   █', '·█    '],
  u_turn: ['· ███ ', '·█   █', '·█ █▼█', '·█  ▼ ', '·█    '],
  roundabout: ['· ███ ', '·█   █', '·█ █ █', '·█   █', '·  █  '],
  arrive: ['· ████', '· ████', '· █   ', '· █   ', '·███  '],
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
  fullscreen: boolean;
  distance: string | null;
  action: string;
  road: string;
  matrix: readonly string[] | null;
  textLines: readonly string[] | null;
}

/** Builds the Band 10 HUD preview matching the full-screen Photo Face bitmap or `02/01` notification. */
export function buildMapsNavPreview(
  direction: MapsNavDirection,
  displayMode: MapsNavDisplayMode,
  style: MapsNavStyle,
  locale: string,
): MapsNavPreviewData {
  const isId = locale.toLowerCase().startsWith('id');
  const distance = direction === 'arrive' ? null : '200 M';
  const action = (isId ? LABELS_ID : LABELS_EN)[direction];
  const road = isId ? 'Jl. Jend. Sudirman' : 'Sudirman St';
  const fullscreen = displayMode !== 'notification';

  if (fullscreen) {
    return { fullscreen: true, distance, action, road, matrix: FULLSCREEN_NOTHING_MATRIX[direction], textLines: null };
  }
  if (style === 'nothing') {
    return { fullscreen: false, distance, action, road, matrix: NOTHING_MATRIX[direction], textLines: null };
  }
  if (style === 'block') {
    return { fullscreen: false, distance, action, road, matrix: null, textLines: BLOCK_MATRIX[direction] };
  }
  const glyph = style === 'compact' ? COMPACT_GLYPH[direction] : ASCII_GLYPH[direction];
  return { fullscreen: false, distance, action, road, matrix: null, textLines: [`${glyph} ${distance ?? action}`] };
}
