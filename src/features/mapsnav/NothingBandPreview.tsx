import { StyleSheet, Text, View } from 'react-native';

import { buildMapsNavPreview } from '@/features/mapsnav/preview';
import { monoFont, spacing } from '@/theme';
import type { MapsNavDirection, MapsNavDisplayMode, MapsNavStyle } from '@/wear';

interface NothingBandPreviewProps {
  direction: MapsNavDirection;
  displayMode: MapsNavDisplayMode;
  style: MapsNavStyle;
  locale: string;
  deviceLabel: string;
  active: boolean;
}

const OLED = {
  bg: '#000000',
  stage: '#0D0D10',
  chassis: '#28282E',
  bezel: '#303038',
  lit: '#FFFFFF',
  dim: '#222228',
  red: '#D71921',
  redOff: '#50505A',
  muted: '#8A8A94',
  action: '#C8C8D4',
  road: '#F2F2F7',
  divider: '#34343E',
} as const;

/** Nothing-OS inspired Band 10 OLED HUD preview (194x368 vertical proportion). */
export function NothingBandPreview({
  direction,
  displayMode,
  style,
  locale,
  deviceLabel,
  active,
}: NothingBandPreviewProps) {
  const data = buildMapsNavPreview(direction, displayMode, style, locale);
  const badge = deviceLabel.trim().toUpperCase() || 'BAND 10';
  const modeTag = data.fullscreen ? 'FULLSCREEN HUD' : `NOTIF · ${style.toUpperCase()}`;
  const isArrive = direction === 'arrive';

  return (
    <View style={styles.stage} accessible accessibilityLabel={`${data.distance ?? ''} ${data.action} ${data.road}`.trim()}>
      <View style={styles.stageHeader}>
        <View style={styles.liveRow}>
          <View style={[styles.redDot, !active && styles.redDotOff]} />
          <Text style={styles.stageTag} numberOfLines={1}>{`GMAPS · ${badge}`}</Text>
        </View>
        <Text style={styles.stageTag}>{modeTag}</Text>
      </View>

      <View style={styles.bezel}>
        {data.fullscreen ? (
          <View style={styles.clockZone}>
            <Text style={styles.bandClockBig}>22:45</Text>
            <View style={styles.gmapsBadge}>
              <View style={styles.miniRedDot} />
              <Text style={styles.bandSourceMuted}>GMAPS</Text>
            </View>
          </View>
        ) : (
          <View style={styles.notifTopBar}>
            <Text style={styles.bandSource}>MAPS</Text>
            <Text style={styles.bandClock}>22:45</Text>
          </View>
        )}

        <View style={styles.visualArea}>
          {data.matrix ? (
            <View style={data.fullscreen ? styles.grid9 : styles.grid5}>
              {data.matrix.map((row, r) => (
                <View key={r} style={data.fullscreen ? styles.row9 : styles.row5}>
                  {row.split('').map((cell, c) => (
                    <View
                      key={c}
                      style={[
                        data.fullscreen ? styles.dot9 : styles.dot5,
                        cell === '#' ? styles.dotLit : cell === '!' ? styles.dotRed : styles.dotDim,
                      ]}
                    />
                  ))}
                </View>
              ))}
            </View>
          ) : (
            <View style={styles.textVisual}>
              {data.textLines?.map((line, idx) => (
                <Text key={idx} style={style === 'block' ? styles.blockLine : styles.compactLine} numberOfLines={1}>
                  {line}
                </Text>
              ))}
            </View>
          )}
        </View>

        <View style={styles.bandHeader}>
          {data.distance ? <Text style={styles.bandDistance}>{data.distance}</Text> : null}
          <Text
            style={[styles.bandAction, isArrive && styles.bandActionArrive]}
            numberOfLines={1}
            adjustsFontSizeToFit
            minimumFontScale={0.75}>
            {data.action}
          </Text>
        </View>

        <View style={styles.divider} />
        <Text style={styles.bandRoad} numberOfLines={2}>{data.road}</Text>
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  stage: {
    backgroundColor: OLED.stage,
    borderRadius: 20,
    borderWidth: 1,
    borderColor: OLED.chassis,
    padding: spacing.md,
    alignItems: 'center',
    gap: spacing.sm,
  },
  stageHeader: { width: '100%', flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center', paddingHorizontal: spacing.xs },
  liveRow: { flexDirection: 'row', alignItems: 'center', gap: 6, flexShrink: 1 },
  redDot: { width: 7, height: 7, borderRadius: 999, backgroundColor: OLED.red },
  redDotOff: { backgroundColor: OLED.redOff },
  miniRedDot: { width: 5, height: 5, borderRadius: 999, backgroundColor: OLED.red },
  stageTag: { color: OLED.muted, fontFamily: monoFont, fontSize: 10, letterSpacing: 1.3 },
  bezel: {
    width: 174,
    minHeight: 318,
    backgroundColor: OLED.bg,
    borderRadius: 34,
    borderWidth: 2,
    borderColor: OLED.bezel,
    paddingHorizontal: 14,
    paddingVertical: 14,
    justifyContent: 'space-between',
    gap: 6,
  },
  clockZone: { alignItems: 'center', gap: 4 },
  bandClockBig: { color: OLED.muted, fontFamily: monoFont, fontSize: 22, fontWeight: '700', letterSpacing: 2 },
  gmapsBadge: { flexDirection: 'row', alignItems: 'center', gap: 5, alignSelf: 'flex-start' },
  bandSourceMuted: { color: OLED.muted, fontFamily: monoFont, fontSize: 9, letterSpacing: 1.5, fontWeight: '700' },
  notifTopBar: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center' },
  bandSource: { color: OLED.red, fontFamily: monoFont, fontSize: 10, letterSpacing: 1.6, fontWeight: '700' },
  bandClock: { color: OLED.muted, fontFamily: monoFont, fontSize: 10, letterSpacing: 1 },
  visualArea: { minHeight: 126, alignItems: 'center', justifyContent: 'center' },
  grid9: { gap: 4 },
  row9: { flexDirection: 'row', gap: 4 },
  dot9: { width: 10, height: 10, borderRadius: 999 },
  grid5: { gap: 6 },
  row5: { flexDirection: 'row', gap: 6 },
  dot5: { width: 16, height: 16, borderRadius: 999 },
  dotLit: { backgroundColor: OLED.lit },
  dotRed: { backgroundColor: OLED.red },
  dotDim: { backgroundColor: OLED.dim },
  textVisual: { alignItems: 'center', justifyContent: 'center' },
  blockLine: { color: OLED.lit, fontFamily: monoFont, fontSize: 15, lineHeight: 18 },
  compactLine: { color: OLED.lit, fontFamily: monoFont, fontSize: 18, fontWeight: '700', letterSpacing: 1 },
  bandHeader: { alignItems: 'center', gap: 1 },
  bandDistance: { color: OLED.lit, fontFamily: monoFont, fontSize: 24, fontWeight: '700', letterSpacing: 1 },
  bandAction: { color: OLED.action, fontFamily: monoFont, fontSize: 11, letterSpacing: 1.4, fontWeight: '700' },
  bandActionArrive: { color: OLED.red },
  divider: { height: 1, width: '100%', borderTopWidth: 1, borderStyle: 'dashed', borderColor: OLED.divider },
  bandRoad: { color: OLED.road, fontFamily: monoFont, fontSize: 11, textAlign: 'center', lineHeight: 15 },
});
