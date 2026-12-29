import { describe, expect, it } from 'bun:test';

import {
  buildMapsNavPreview,
  FULLSCREEN_NOTHING_MATRIX,
  MAPS_NAV_DIRECTIONS,
  NOTHING_MATRIX,
} from './preview';
import type { MapsNavDisplayMode, MapsNavStyle } from '@/wear';

describe('mapsnav preview', () => {
  it('defines a strict 9x9 Nothing full-screen glyph matrix for every maneuver', () => {
    for (const dir of MAPS_NAV_DIRECTIONS) {
      const rows = FULLSCREEN_NOTHING_MATRIX[dir];
      expect(rows.length).toBe(9);
      for (const row of rows) {
        expect(row.length).toBe(9);
        expect(/^[#!.]+$/.test(row)).toBe(true);
      }
    }
  });

  it('defines a compact 5x5 space-free Nothing notification matrix for every maneuver', () => {
    for (const dir of MAPS_NAV_DIRECTIONS) {
      const rows = NOTHING_MATRIX[dir];
      expect(rows.length).toBe(5);
      for (const row of rows) {
        expect(row.length).toBe(5);
        expect(/^[#.]+$/.test(row)).toBe(true);
      }
    }
  });

  it('builds localized Band 10 previews for every display mode, style, and direction', () => {
    const modes: MapsNavDisplayMode[] = ['fullscreen', 'both', 'notification'];
    const styles: MapsNavStyle[] = ['nothing', 'block', 'compact', 'ascii'];
    for (const mode of modes) {
      for (const style of styles) {
        for (const dir of MAPS_NAV_DIRECTIONS) {
          const idPreview = buildMapsNavPreview(dir, mode, style, 'id');
          const enPreview = buildMapsNavPreview(dir, mode, style, 'en');
          expect(idPreview.road).toBe('Jl. Jend. Sudirman');
          expect(enPreview.road).toBe('Sudirman St');

          if (mode !== 'notification') {
            expect(idPreview.fullscreen).toBe(true);
            expect(idPreview.matrix?.length).toBe(9);
            expect(idPreview.textLines).toBeNull();
          } else if (style === 'nothing') {
            expect(idPreview.fullscreen).toBe(false);
            expect(idPreview.matrix?.length).toBe(5);
          } else {
            expect(idPreview.matrix).toBeNull();
            expect((idPreview.textLines?.length ?? 0)).toBeGreaterThan(0);
          }

          if (mode === 'notification' && style === 'ascii') {
            expect(/^[\x20-\x7E]+$/.test(enPreview.textLines![0])).toBe(true);
          }
        }
      }
    }
  });

  it('omits distance for arrive maneuver', () => {
    const arrive = buildMapsNavPreview('arrive', 'fullscreen', 'nothing', 'id');
    expect(arrive.distance).toBeNull();
    expect(arrive.action).toBe('TIBA · TUJUAN');
  });
});
