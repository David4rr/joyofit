import type { MapsNavDirection, MapsNavStyle } from '@/wear';

/** Ordered maneuvers offered in the Band 10 live notification preview and test sender. */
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

const SINGLE_GLYPH: Record<MapsNavDirection, string> = {
  straight: '↑',
  left: '←',
  right: '→',
  slight_left: '↖',
  slight_right: '↗',
  u_turn: '↷',
  roundabout: '◎',
  arrive: '★',
};

const COMPACT_GLYPH: Record<MapsNavDirection, string> = {
  straight: '↑↑↑',
  left: '←←←',
  right: '→→→',
  slight_left: '↖↖',
  slight_right: '↗↗',
  u_turn: '↷↷',
  roundabout: '◎',
  arrive: '★',
};

/** Proportional 5x5 block arrows mirrored from `MapsNavPatterns.BLOCK` (zero bulky bottom stems). */
export const BLOCK_MATRIX: Record<MapsNavDirection, readonly string[]> = {
  straight: ['·  ▲  ', '· ███ ', '·█████', '·  █  ', '·  █  '],
  left: ['·  █  ', '· ██  ', '·◀████', '· ██  ', '·  █  '],
  right: ['·  █  ', '·  ██ ', '·████▶', '·  ██ ', '·  █  '],
  slight_left: ['·███  ', '·███  ', '·█ ██ ', '·  ██ ', '·   ██'],
  slight_right: ['·  ███', '·  ███', '· ██ █', '· ██  ', '·██   '],
  u_turn: ['· ███ ', '·█   █', '·█ ███', '·█  ▼ ', '·█    '],
  roundabout: ['· ███ ', '·█   █', '·█ █ █', '· ███ ', '·  █  '],
  arrive: ['· ███ ', '· ███ ', '· █   ', '· █   ', '·███  '],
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
  straight: 'LURUS TERUS',
  left: 'BELOK KIRI',
  right: 'BELOK KANAN',
  slight_left: 'SERONG KIRI',
  slight_right: 'SERONG KANAN',
  u_turn: 'PUTAR BALIK',
  roundabout: 'BUNDARAN',
  arrive: 'TIBA · TUJUAN',
};

const LABELS_EN: Record<MapsNavDirection, string> = {
  straight: 'GO STRAIGHT',
  left: 'TURN LEFT',
  right: 'TURN RIGHT',
  slight_left: 'SLIGHT LEFT',
  slight_right: 'SLIGHT RIGHT',
  u_turn: 'U-TURN',
  roundabout: 'ROUNDABOUT',
  arrive: 'ARRIVED',
};

/** Single-row 7-dot Nothing proximity bar (`●` filled as you near the turn, `○` remaining). Mirrors Kotlin. */
export function proximityBar(distanceMeters: number | null, direction: MapsNavDirection): string | null {
  let filled: number;
  if (direction === 'arrive') {
    filled = 7;
  } else if (distanceMeters === null || distanceMeters < 0) {
    return null;
  } else if (distanceMeters <= 50) {
    filled = 7;
  } else if (distanceMeters <= 100) {
    filled = 6;
  } else if (distanceMeters <= 150) {
    filled = 5;
  } else if (distanceMeters <= 250) {
    filled = 4;
  } else if (distanceMeters <= 400) {
    filled = 3;
  } else if (distanceMeters <= 600) {
    filled = 2;
  } else {
    filled = 1;
  }
  return '●'.repeat(filled) + '○'.repeat(7 - filled);
}

export interface MapsNavPreviewData {
  /** Large single-line header for Nothing Minimalis / Compact / ASCII (e.g. `← 200 M`, `★ TIBA`). */
  heroTitle: string;
  distance: string | null;
  action: string;
  /** 7-dot Nothing proximity progress bar (`●●●●○○○`) for Nothing Minimalis style. */
  progressBar: string | null;
  road: string;
  /** 5x5 proportional Unicode block arrow lines for `block` style. */
  textLines: readonly string[] | null;
}

/** Builds the Band 10 notification preview matching Nothing Minimalis, Block, Compact, or ASCII style. */
export function buildMapsNavPreview(
  direction: MapsNavDirection,
  style: MapsNavStyle,
  locale: string,
): MapsNavPreviewData {
  const isId = locale.toLowerCase().startsWith('id');
  const isArrive = direction === 'arrive';
  const distanceMeters = isArrive ? 0 : 200;
  const distance = isArrive ? null : '200 M';
  const action = (isId ? LABELS_ID : LABELS_EN)[direction];
  const road = isId ? 'Jl. Jend. Sudirman' : 'Sudirman St';

  if (style === 'nothing') {
    const glyph = SINGLE_GLYPH[direction];
    const heroTitle = isArrive ? `${glyph} ${isId ? 'TIBA' : 'ARRIVED'}` : `${glyph} ${distance}`;
    return {
      heroTitle,
      distance,
      action,
      progressBar: proximityBar(distanceMeters, direction),
      road,
      textLines: null,
    };
  }

  if (style === 'block') {
    return {
      heroTitle: distance ? `${distance} · ${action}` : action,
      distance,
      action,
      progressBar: null,
      road,
      textLines: BLOCK_MATRIX[direction],
    };
  }

  const banner = style === 'compact' ? COMPACT_GLYPH[direction] : ASCII_GLYPH[direction];
  const bannerAction = style === 'ascii' ? action.replace(/·/g, '-') : action;
  const heroTitle = isArrive ? `${banner} ${bannerAction}` : `${banner} ${distance}`;
  return {
    heroTitle,
    distance,
    action: bannerAction,
    progressBar: null,
    road,
    textLines: null,
  };
}
