import { useMemo } from 'react';
import { useTranslation } from 'react-i18next';
import { StyleSheet, View } from 'react-native';

import { AppText } from '@/components/AppText';
import { Segmented } from '@/components/Segmented';
import { spacing, useColors } from '@/theme';
import type { MapsNavCadence, MapsNavStyle } from '@/wear';

interface MapsNavControlsProps {
  style: MapsNavStyle;
  cadence: MapsNavCadence;
  onStyle: (next: MapsNavStyle) => void;
  onCadence: (next: MapsNavCadence) => void;
}

/** Notification style and vibration cadence pickers for Google Maps relay. */
export function MapsNavControls({
  style,
  cadence,
  onStyle,
  onCadence,
}: MapsNavControlsProps) {
  const { t } = useTranslation('settings');
  const colors = useColors();

  const styleOptions = useMemo<{ value: MapsNavStyle; label: string }[]>(
    () => [
      { value: 'nothing', label: t('mapsNav.styles.nothing') },
      { value: 'compact', label: t('mapsNav.styles.compact') },
      { value: 'block', label: t('mapsNav.styles.block') },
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
        <AppText variant="label" color={colors.mutedForeground}>{t('mapsNav.styleLabel')}</AppText>
        <Segmented options={styleOptions} value={style} onChange={onStyle} />
      </View>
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
