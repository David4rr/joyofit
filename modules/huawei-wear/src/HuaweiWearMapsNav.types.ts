/** Turn-by-turn maneuver direction recognized from Google Maps notifications (`MapsDirection` in Kotlin). */
export type MapsNavDirection =
  | 'straight'
  | 'left'
  | 'right'
  | 'slight_left'
  | 'slight_right'
  | 'u_turn'
  | 'roundabout'
  | 'arrive';

/**
 * Arrow rendering style sent in the BLE `02/01` notification body for Huawei Bands:
 * - `nothing`: 6x7 circular dot-matrix (●/○) inspired by Nothing OS — zero leading spaces, aligned on Band 10.
 * - `block`: 6x6 high-contrast Unicode block arrow (█▲▼◀▶) with left dot anchor.
 * - `compact`: single-line bold directional arrows (`←←← 200 M`).
 * - `ascii`: 7-bit ASCII chevrons (`<<<`, `>>>`, `^^^`) for legacy band fonts.
 */
export type MapsNavStyle = 'nothing' | 'block' | 'compact' | 'ascii';

/** Distance thresholds that buzz the band on the same maneuver (`essential`: 500/200/50 m; `frequent`: +100 m). */
export type MapsNavCadence = 'essential' | 'frequent';

/** Payload passed to `setMapsNavConfig`. */
export interface MapsNavConfigUpdate {
  enabled: boolean;
  style: MapsNavStyle;
  cadence: MapsNavCadence;
}

/** `getMapsNavConfig` return value. */
export interface MapsNavStatus extends MapsNavConfigUpdate {
  connected: boolean;
  watchName: string | null;
}
