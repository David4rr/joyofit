import { describe, expect, it } from 'bun:test';

import {
  BLOCK_MATRIX,
  buildMapsNavPreview,
  MAPS_NAV_DIRECTIONS,
  proximityBar,
} from './preview';
import type { MapsNavStyle } from '@/wear';

describe('mapsnav preview', () => {
  it('defines proportional 5x5 block arrows with vertical symmetry on left/right (no bulky bottom)', () => {
    for (const dir of MAPS_NAV_DIRECTIONS) {
      const rows = BLOCK_MATRIX[dir];
      expect(rows.length).toBe(5);
      for (const row of rows) {
        expect(row.startsWith('·')).toBe(true);
        expect(row.length).toBe(6);
      }
    }
    // Left and right arrows are vertically symmetric (row 0 == row 4, row 1 == row 3).
    expect(BLOCK_MATRIX.left[0]).toBe(BLOCK_MATRIX.left[4]);
    expect(BLOCK_MATRIX.left[1]).toBe(BLOCK_MATRIX.left[3]);
    expect(BLOCK_MATRIX.right[0]).toBe(BLOCK_MATRIX.right[4]);
    expect(BLOCK_MATRIX.right[1]).toBe(BLOCK_MATRIX.right[3]);
  });

  it('computes 7-dot Nothing proximity bars accurately across distances', () => {
    expect(proximityBar(0, 'arrive')).toBe('●●●●●●●');
    expect(proximityBar(50, 'left')).toBe('●●●●●●●');
    expect(proximityBar(100, 'left')).toBe('●●●●●●○');
    expect(proximityBar(150, 'left')).toBe('●●●●●○○');
    expect(proximityBar(200, 'left')).toBe('●●●●○○○');
    expect(proximityBar(350, 'left')).toBe('●●●○○○○');
    expect(proximityBar(500, 'left')).toBe('●●○○○○○');
    expect(proximityBar(900, 'left')).toBe('●○○○○○○');
    expect(proximityBar(null, 'left')).toBeNull();
    expect(proximityBar(-5, 'left')).toBeNull();
  });

  it('builds localized Nothing Minimalis, Block, Banner, and ASCII previews for every maneuver', () => {
    const styles: MapsNavStyle[] = ['nothing', 'block', 'compact', 'ascii'];
    for (const style of styles) {
      for (const dir of MAPS_NAV_DIRECTIONS) {
        const idPreview = buildMapsNavPreview(dir, style, 'id');
        const enPreview = buildMapsNavPreview(dir, style, 'en');
        expect(idPreview.road).toBe('Jl. Jend. Sudirman');
        expect(enPreview.road).toBe('Sudirman St');

        if (style === 'nothing') {
          expect(idPreview.progressBar?.length).toBe(7);
          expect(idPreview.textLines).toBeNull();
        } else if (style === 'block') {
          expect(idPreview.textLines?.length).toBe(5);
        } else if (style === 'ascii') {
          expect(/^[\x20-\x7E]+$/.test(idPreview.heroTitle)).toBe(true);
          expect(/^[\x20-\x7E]+$/.test(idPreview.action)).toBe(true);
          expect(/^[\x20-\x7E]+$/.test(enPreview.heroTitle)).toBe(true);
        }
      }
    }
  });

  it('formats arrive maneuver cleanly for Nothing Minimalis', () => {
    const arrive = buildMapsNavPreview('arrive', 'nothing', 'id');
    expect(arrive.heroTitle).toBe('★ TIBA');
    expect(arrive.action).toBe('TIBA · TUJUAN');
    expect(arrive.progressBar).toBe('●●●●●●●');
  });
});
