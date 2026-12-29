import { describe, expect, it } from 'bun:test';

import {
  BLOCK_MATRIX,
  buildMapsNavPreview,
  MAPS_NAV_DIRECTIONS,
  NOTHING_MATRIX,
  proximityBar,
} from './preview';
import type { MapsNavStyle } from '@/wear';

describe('mapsnav preview', () => {
  it('defines strict 5x5 solid proportional Nothing dot-matrix arrows without bulky bottoms', () => {
    for (const dir of MAPS_NAV_DIRECTIONS) {
      const rows = NOTHING_MATRIX[dir];
      expect(rows.length).toBe(5);
      for (const row of rows) {
        expect(row.length).toBe(5);
        expect(/^[#!.]+$/.test(row)).toBe(true);
      }
    }
    // Left and right are vertically symmetric and horizontal mirrors.
    for (let r = 0; r < 5; r += 1) {
      expect(NOTHING_MATRIX.left[r]).toBe(NOTHING_MATRIX.left[4 - r]);
      expect(NOTHING_MATRIX.left[r].split('').reverse().join('')).toBe(NOTHING_MATRIX.right[r]);
    }
    // Slight left and slight right are diagonal-symmetric and horizontal mirrors.
    for (let r = 0; r < 5; r += 1) {
      expect(NOTHING_MATRIX.slight_left[r].split('').reverse().join('')).toBe(NOTHING_MATRIX.slight_right[r]);
      for (let c = 0; c < 5; c += 1) {
        expect(NOTHING_MATRIX.slight_left[r][c]).toBe(NOTHING_MATRIX.slight_left[c][r]);
      }
    }
  });

  it('defines proportional 5x5 block arrows with vertical symmetry on left/right', () => {
    for (const dir of MAPS_NAV_DIRECTIONS) {
      const rows = BLOCK_MATRIX[dir];
      expect(rows.length).toBe(5);
      for (const row of rows) {
        expect(row.startsWith('·')).toBe(true);
        expect(row.length).toBe(6);
      }
    }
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

  it('builds localized Nothing 5x5, Minimal, Block, and ASCII notification previews for every maneuver', () => {
    const styles: MapsNavStyle[] = ['nothing', 'compact', 'block', 'ascii'];
    for (const style of styles) {
      for (const dir of MAPS_NAV_DIRECTIONS) {
        const idPreview = buildMapsNavPreview(dir, style, 'id');
        const enPreview = buildMapsNavPreview(dir, style, 'en');
        expect(idPreview.road).toBe('Jl. Jend. Sudirman');
        expect(enPreview.road).toBe('Sudirman St');

        if (style === 'nothing') {
          expect(idPreview.matrix?.length).toBe(5);
          expect(idPreview.progressBar).toBeNull();
        } else if (style === 'compact') {
          expect(idPreview.progressBar?.length).toBe(7);
          expect(idPreview.matrix).toBeNull();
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
});
