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
 * Presentation style sent in the BLE `02/01` notification payload for Huawei Bands:
 * - `nothing`: compact proportional 5x5 solid Nothing dot-matrix arrow (`●`/`○`) + distance header + road name.
 * - `block`: proportional 5x5 Unicode block arrow (`█▲▼◀▶`) anchored on the left with `·`.
 * - `compact`: minimal single-line arrow (`← 200 M`) + maneuver label + 7-dot proximity bar (`●●●●○○○`).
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
