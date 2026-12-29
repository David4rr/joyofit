import { StyleSheet, Text, View } from 'react-native';

import { buildMapsNavPreview } from '@/features/mapsnav/preview';
import { monoFont, spacing } from '@/theme';
import type { MapsNavDirection, MapsNavStyle } from '@/wear';

interface NothingBandPreviewProps {
  direction: MapsNavDirection;
  style: MapsNavStyle;
  locale: string;
  deviceLabel: string;
  active: boolean;
}

const OLED = {
  bg: '#060608',
  stage: '#0D0D10',
  chassis: '#28282E',
  bezel: '#303038',
  lit: '#FFFFFF',
  dim: '#26262C',
  red: '#D71921',
  redOff: '#50505A',
  muted: '#8A8A94',
  action: '#CFCFD8',
  road: '#E6E6EE',
  divider: '#2E2E36',
} as const;

/** Nothing-OS inspired Band 10 OLED HUD preview (194x368 vertical proportion). */
export function NothingBandPreview({ direction, style, locale, deviceLabel, active }: NothingBandPreviewProps) {
  const data = buildMapsNavPreview(direction, style, locale);
  const badge = deviceLabel.trim().toUpperCase() || 'BAND 10';

  return (
    <View style={styles.stage} accessible accessibilityLabel={`${data.distance ?? ''} ${data.action} ${data.road}`.trim()}>
      <View style={styles.stageHeader}>
        <View style={styles.liveRow}>
          <View style={[styles.redDot, !active && styles.redDotOff]} />
          <Text style={styles.stageTag} numberOfLines={1}>{`GMAPS · ${badge}`}</Text>
        </View>
        <Text style={styles.stageTag}>{style.toUpperCase()}</Text>
      </View>

      <View style={styles.bezel}>
        <View style={styles.bandTopBar}>
          <Text style={styles.bandSource}>MAPS</Text>
          <Text style={styles.bandClock}>22:45</Text>
        </View>

        <View style={styles.bandHeader}>
          {data.distance ? <Text style={styles.bandDistance}>{data.distance}</Text> : null}
          <Text style={styles.bandAction} numberOfLines={1} adjustsFontSizeToFit minimumFontScale={0.75}>
            {data.action}
          </Text>
        </View>

        <View style={styles.visualArea}>
          {data.matrix ? (
            <View style={styles.matrixGrid}>
              {data.matrix.map((row, r) => (
                <View key={r} style={styles.matrixRow}>
                  {row.split('').map((cell, c) => (
                    <View key={c} style={[styles.matrixDot, cell === '#' ? styles.dotLit : styles.dotDim]} />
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
    gap: spacing.md,
  },
  stageHeader: { width: '100%', flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center', paddingHorizontal: spacing.xs },
  liveRow: { flexDirection: 'row', alignItems: 'center', gap: 6, flexShrink: 1 },
  redDot: { width: 7, height: 7, borderRadius: 999, backgroundColor: OLED.red },
  redDotOff: { backgroundColor: OLED.redOff },
  stageTag: { color: OLED.muted, fontFamily: monoFont, fontSize: 11, letterSpacing: 1.4 },
  bezel: {
    width: 184,
    minHeight: 286,
    backgroundColor: OLED.bg,
    borderRadius: 34,
    borderWidth: 2,
    borderColor: OLED.bezel,
    paddingHorizontal: 14,
    paddingVertical: 16,
    justifyContent: 'space-between',
    gap: 10,
  },
  bandTopBar: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center' },
  bandSource: { color: OLED.red, fontFamily: monoFont, fontSize: 10, letterSpacing: 1.6, fontWeight: '700' },
  bandClock: { color: OLED.muted, fontFamily: monoFont, fontSize: 10, letterSpacing: 1 },
  bandHeader: { alignItems: 'center', gap: 2 },
  bandDistance: { color: OLED.lit, fontFamily: monoFont, fontSize: 22, fontWeight: '700', letterSpacing: 1.2 },
  bandAction: { color: OLED.action, fontFamily: monoFont, fontSize: 11, letterSpacing: 1.5 },
  visualArea: { minHeight: 116, alignItems: 'center', justifyContent: 'center' },
  matrixGrid: { gap: 5 },
  matrixRow: { flexDirection: 'row', gap: 5 },
  matrixDot: { width: 13, height: 13, borderRadius: 999 },
  dotLit: { backgroundColor: OLED.lit },
  dotDim: { backgroundColor: OLED.dim },
  textVisual: { alignItems: 'center', justifyContent: 'center' },
  blockLine: { color: OLED.lit, fontFamily: monoFont, fontSize: 14, lineHeight: 16 },
  compactLine: { color: OLED.lit, fontFamily: monoFont, fontSize: 18, fontWeight: '700', letterSpacing: 1 },
  divider: { height: 1, width: '100%', borderTopWidth: 1, borderStyle: 'dashed', borderColor: OLED.divider },
  bandRoad: { color: OLED.road, fontFamily: monoFont, fontSize: 11, textAlign: 'center', lineHeight: 15 },
});
