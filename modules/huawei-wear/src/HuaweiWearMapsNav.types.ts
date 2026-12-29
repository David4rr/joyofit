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
 * How navigation cues are shown on Huawei Band 10 / Watch:
 * - `fullscreen`: full-screen 194x368 Nothing-OS HUD pushed to the Band's Photo Watch Face (`27/09` + `28/xx`).
 * - `both`: full-screen Photo Watch Face HUD + compact `02/01` notification for wrist vibration cues.
 * - `notification`: lightweight `02/01` notification alerts only.
 */
export type MapsNavDisplayMode = 'fullscreen' | 'both' | 'notification';

/**
 * Arrow rendering style sent in the BLE `02/01` notification body for Huawei Bands:
 * - `nothing`: 5x5 circular dot-matrix (●/○) — zero leading spaces, no wrapping on Band 10.
 * - `block`: 5x5 high-contrast Unicode block arrow (█▲▼◀▶) with left dot anchor.
 * - `compact`: single-line bold directional arrows (`←←← 200 M`).
 * - `ascii`: 7-bit ASCII chevrons (`<<<`, `>>>`, `^^^`) for legacy band fonts.
 */
export type MapsNavStyle = 'nothing' | 'block' | 'compact' | 'ascii';

/** Distance thresholds that buzz the band on the same maneuver (`essential`: 500/200/50 m; `frequent`: +100 m). */
export type MapsNavCadence = 'essential' | 'frequent';

/** Payload passed to `setMapsNavConfig`. */
export interface MapsNavConfigUpdate {
  enabled: boolean;
  displayMode: MapsNavDisplayMode;
  style: MapsNavStyle;
  cadence: MapsNavCadence;
}

/** `getMapsNavConfig` return value. */
export interface MapsNavStatus extends MapsNavConfigUpdate {
  connected: boolean;
  watchName: string | null;
  hasSavedWatchface: boolean;
}
