import { useMemo } from 'react';
import { useTranslation } from 'react-i18next';
import { StyleSheet, View } from 'react-native';

import { AppText } from '@/components/AppText';
import { Segmented } from '@/components/Segmented';
import { spacing, useColors } from '@/theme';
import type { MapsNavCadence, MapsNavDisplayMode, MapsNavStyle } from '@/wear';

interface MapsNavControlsProps {
  displayMode: MapsNavDisplayMode;
  style: MapsNavStyle;
  cadence: MapsNavCadence;
  onDisplayMode: (next: MapsNavDisplayMode) => void;
  onStyle: (next: MapsNavStyle) => void;
  onCadence: (next: MapsNavCadence) => void;
}

/** Display mode, notification arrow style, and vibration cadence pickers for Google Maps relay. */
export function MapsNavControls({
  displayMode,
  style,
  cadence,
  onDisplayMode,
  onStyle,
  onCadence,
}: MapsNavControlsProps) {
  const { t } = useTranslation('settings');
  const colors = useColors();

  const displayModeOptions = useMemo<{ value: MapsNavDisplayMode; label: string }[]>(
    () => [
      { value: 'notification', label: t('mapsNav.displayModes.notification') },
      { value: 'both', label: t('mapsNav.displayModes.both') },
      { value: 'fullscreen', label: t('mapsNav.displayModes.fullscreen') },
    ],
    [t],
  );
  const styleOptions = useMemo<{ value: MapsNavStyle; label: string }[]>(
    () => [
      { value: 'nothing', label: t('mapsNav.styles.nothing') },
      { value: 'block', label: t('mapsNav.styles.block') },
      { value: 'compact', label: t('mapsNav.styles.compact') },
      { value: 'ascii', label: t('mapsNav.styles.ascii') },
    ],
    [t],
  );
  const cadenceOptions = useMemo<{ value: MapsNavCadence; label: string }[]>(
    () => [
      { value: 'essential', label: t('mapsNav.cadence.essential') },
      { value: 'frequent', label: t('mapsNav.cadence.frequent') },
    ],
    [t],
  );

  return (
    <>
      <View style={styles.field}>
        <AppText variant="label" color={colors.mutedForeground}>{t('mapsNav.displayModeLabel')}</AppText>
        <Segmented options={displayModeOptions} value={displayMode} onChange={onDisplayMode} />
        <AppText variant="caption" color={colors.mutedForeground}>{t(`mapsNav.displayModes.${displayMode}Hint`)}</AppText>
      </View>
      {displayMode !== 'fullscreen' ? (
        <View style={styles.field}>
          <AppText variant="label" color={colors.mutedForeground}>{t('mapsNav.styleLabel')}</AppText>
          <Segmented options={styleOptions} value={style} onChange={onStyle} />
        </View>
      ) : null}
      <View style={styles.field}>
        <AppText variant="label" color={colors.mutedForeground}>{t('mapsNav.cadenceLabel')}</AppText>
        <Segmented options={cadenceOptions} value={cadence} onChange={onCadence} />
        <AppText variant="caption" color={colors.mutedForeground}>
          {t(cadence === 'essential' ? 'mapsNav.cadence.essentialHint' : 'mapsNav.cadence.frequentHint')}
        </AppText>
      </View>
    </>
  );
}

const styles = StyleSheet.create({
  field: { gap: spacing.xs },
});
