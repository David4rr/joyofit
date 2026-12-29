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
  action: '#E4E4EC',
  road: '#F2F2F7',
  divider: '#34343E',
  badgeBlue: '#1E88E5',
} as const;

/** Band 10 OLED preview matching Opsi A (Nothing Minimalis), Compact, Block, ASCII, or Full-Screen HUD. */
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
  const isAccent = direction === 'arrive' || direction === 'u_turn';

  return (
    <View style={styles.stage} accessible accessibilityLabel={`${data.heroTitle} ${data.action} ${data.road}`.trim()}>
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
            <View style={styles.notifAppRow}>
              <View style={[styles.appIconDot, isAccent && styles.appIconRed]}>
                <Text style={styles.appIconText}>M</Text>
              </View>
              <Text style={styles.bandSource}>MAPS</Text>
            </View>
            <Text style={styles.bandClock}>22:45</Text>
          </View>
        )}

        {data.matrix ? (
          <View style={styles.visualArea}>
            <View style={styles.grid9}>
              {data.matrix.map((row, r) => (
                <View key={r} style={styles.row9}>
                  {row.split('').map((cell, c) => (
                    <View
                      key={c}
                      style={[styles.dot9, cell === '#' ? styles.dotLit : cell === '!' ? styles.dotRed : styles.dotDim]}
                    />
                  ))}
                </View>
              ))}
            </View>
          </View>
        ) : data.textLines ? (
          <View style={styles.visualArea}>
            {data.textLines.map((line, idx) => (
              <Text key={idx} style={styles.blockLine} numberOfLines={1}>{line}</Text>
            ))}
          </View>
        ) : (
          <View style={styles.minimalHero}>
            <Text
              style={[styles.heroTitle, isAccent && styles.accentText]}
              numberOfLines={1}
              adjustsFontSizeToFit
              minimumFontScale={0.7}>
              {data.heroTitle}
            </Text>
            <Text style={styles.minimalAction} numberOfLines={1} adjustsFontSizeToFit minimumFontScale={0.75}>
              {data.action}
            </Text>
            {data.progressBar ? (
              <View style={styles.barRow}>
                {data.progressBar.split('').map((dot, idx) => (
                  <View
                    key={idx}
                    style={[styles.barDot, dot === '●' ? (isAccent ? styles.dotRed : styles.dotLit) : styles.dotDim]}
                  />
                ))}
              </View>
            ) : null}
          </View>
        )}

        {data.fullscreen || data.textLines ? (
          <View style={styles.bandHeader}>
            {data.distance ? <Text style={styles.bandDistance}>{data.distance}</Text> : null}
            <Text style={[styles.bandAction, isAccent && styles.accentText]} numberOfLines={1} adjustsFontSizeToFit minimumFontScale={0.75}>
              {data.action}
            </Text>
          </View>
        ) : null}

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
    minHeight: 300,
    backgroundColor: OLED.bg,
    borderRadius: 34,
    borderWidth: 2,
    borderColor: OLED.bezel,
    paddingHorizontal: 14,
    paddingVertical: 16,
    justifyContent: 'space-between',
    gap: 8,
  },
  clockZone: { alignItems: 'center', gap: 4 },
  bandClockBig: { color: OLED.muted, fontFamily: monoFont, fontSize: 22, fontWeight: '700', letterSpacing: 2 },
  gmapsBadge: { flexDirection: 'row', alignItems: 'center', gap: 5, alignSelf: 'flex-start' },
  bandSourceMuted: { color: OLED.muted, fontFamily: monoFont, fontSize: 9, letterSpacing: 1.5, fontWeight: '700' },
  notifTopBar: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center', borderBottomWidth: 1, borderBottomColor: '#1E1E24', paddingBottom: 8 },
  notifAppRow: { flexDirection: 'row', alignItems: 'center', gap: 6 },
  appIconDot: { width: 18, height: 18, borderRadius: 999, backgroundColor: OLED.badgeBlue, alignItems: 'center', justifyContent: 'center' },
  appIconRed: { backgroundColor: OLED.red },
  appIconText: { color: OLED.lit, fontFamily: monoFont, fontSize: 10, fontWeight: '700' },
  bandSource: { color: OLED.muted, fontSize: 12, fontWeight: '600' },
  bandClock: { color: OLED.muted, fontFamily: monoFont, fontSize: 10 },
  minimalHero: { minHeight: 132, alignItems: 'center', justifyContent: 'center', gap: 14 },
  heroTitle: { color: OLED.lit, fontFamily: monoFont, fontSize: 25, fontWeight: '700', letterSpacing: 0.8 },
  minimalAction: { color: OLED.action, fontFamily: monoFont, fontSize: 13, fontWeight: '700', letterSpacing: 1.2 },
  barRow: { flexDirection: 'row', gap: 7, alignItems: 'center', marginTop: 2 },
  barDot: { width: 10, height: 10, borderRadius: 999 },
  visualArea: { minHeight: 124, alignItems: 'center', justifyContent: 'center' },
  grid9: { gap: 4 },
  row9: { flexDirection: 'row', gap: 4 },
  dot9: { width: 10, height: 10, borderRadius: 999 },
  dotLit: { backgroundColor: OLED.lit },
  dotRed: { backgroundColor: OLED.red },
  dotDim: { backgroundColor: OLED.dim },
  blockLine: { color: OLED.lit, fontFamily: monoFont, fontSize: 15, lineHeight: 18 },
  bandHeader: { alignItems: 'center', gap: 1 },
  bandDistance: { color: OLED.lit, fontFamily: monoFont, fontSize: 24, fontWeight: '700', letterSpacing: 1 },
  bandAction: { color: OLED.action, fontFamily: monoFont, fontSize: 11, letterSpacing: 1.4, fontWeight: '700' },
  accentText: { color: OLED.red },
  divider: { height: 1, width: '100%', borderTopWidth: 1, borderStyle: 'dashed', borderColor: OLED.divider },
  bandRoad: { color: OLED.road, fontFamily: monoFont, fontSize: 12, textAlign: 'center', lineHeight: 16 },
});
