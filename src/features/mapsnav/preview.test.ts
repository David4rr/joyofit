import { describe, expect, it } from 'bun:test';

import {
  buildMapsNavPreview,
  MAPS_NAV_DIRECTIONS,
  NOTHING_MATRIX,
} from './preview';
import type { MapsNavStyle } from '@/wear';

describe('mapsnav preview', () => {
  it('defines a uniform 6x7 space-free Nothing dot-matrix for every maneuver', () => {
    for (const dir of MAPS_NAV_DIRECTIONS) {
      const rows = NOTHING_MATRIX[dir];
      expect(rows.length).toBe(6);
      for (const row of rows) {
        expect(row.length).toBe(7);
        expect(/^[#.]+$/.test(row)).toBe(true);
      }
    }
  });

  it('builds localized Band 10 previews for every style and direction', () => {
    const styles: MapsNavStyle[] = ['nothing', 'block', 'compact', 'ascii'];
    for (const style of styles) {
      for (const dir of MAPS_NAV_DIRECTIONS) {
        const idPreview = buildMapsNavPreview(dir, style, 'id');
        const enPreview = buildMapsNavPreview(dir, style, 'en');
        expect(idPreview.action.length).toBeGreaterThan(0);
        expect(enPreview.action.length).toBeGreaterThan(0);
        expect(idPreview.road).toBe('Jl. Jend. Sudirman');
        expect(enPreview.road).toBe('Sudirman St');

        if (style === 'nothing') {
          expect(idPreview.matrix?.length).toBe(6);
          expect(idPreview.textLines).toBeNull();
        } else {
          expect(idPreview.matrix).toBeNull();
          expect((idPreview.textLines?.length ?? 0)).toBeGreaterThan(0);
        }

        if (style === 'ascii') {
          const line = enPreview.textLines![0];
          expect(/^[\x20-\x7E]+$/.test(line)).toBe(true);
        }
      }
    }
  });

  it('omits distance for arrive maneuver', () => {
    const arrive = buildMapsNavPreview('arrive', 'nothing', 'id');
    expect(arrive.distance).toBeNull();
    expect(arrive.action).toBe('TIBA · TUJUAN');
  });
});
