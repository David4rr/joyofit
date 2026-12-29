import { describe, expect, it } from 'bun:test';

import {
  buildMapsNavPreview,
  FULLSCREEN_NOTHING_MATRIX,
  MAPS_NAV_DIRECTIONS,
  proximityBar,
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

  it('builds localized Opsi A, banner, block, ASCII, and full-screen previews for every maneuver', () => {
    const modes: MapsNavDisplayMode[] = ['notification', 'both', 'fullscreen'];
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
          } else if (style === 'nothing') {
            expect(idPreview.fullscreen).toBe(false);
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
    }
  });

  it('formats arrive maneuver cleanly for Opsi A', () => {
    const arrive = buildMapsNavPreview('arrive', 'notification', 'nothing', 'id');
    expect(arrive.heroTitle).toBe('★ TIBA');
    expect(arrive.action).toBe('TIBA · TUJUAN');
    expect(arrive.progressBar).toBe('●●●●●●●');
  });
});
