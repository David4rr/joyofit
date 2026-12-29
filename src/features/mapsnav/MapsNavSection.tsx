import { useCallback, useMemo, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { StyleSheet, View } from 'react-native';

import { appAlert } from '@/components/AppAlert';
import { AppText } from '@/components/AppText';
import { Button } from '@/components/Button';
import { ChipRow, type ChipRowItem } from '@/components/ChipRow';
import { Details } from '@/components/Details';
import { KeyValue } from '@/components/KeyValue';
import { Section } from '@/components/Screen';
import { Segmented } from '@/components/Segmented';
import { Notice } from '@/components/States';
import { SwitchRow } from '@/components/SwitchRow';
import { NothingBandPreview } from '@/features/mapsnav/NothingBandPreview';
import { MAPS_NAV_DIRECTIONS } from '@/features/mapsnav/preview';
import { useNativeRefresh } from '@/features/settings/useNativeRefresh';
import { errorMessage } from '@/format';
import { getLocale } from '@/i18n';
import { useWatch } from '@/state/WatchProvider';
import { spacing, useColors } from '@/theme';
import { hasNative, HuaweiWear, type MapsNavCadence, type MapsNavDirection, type MapsNavStatus, type MapsNavStyle } from '@/wear';

const DEFAULT_STATUS: MapsNavStatus = {
  enabled: false,
  style: 'nothing',
  cadence: 'essential',
  connected: false,
  watchName: null,
};

const mapsNavNativeAvailable = () =>
  hasNative('getMapsNavConfig') && hasNative('setMapsNavConfig') && hasNative('testMapsNavAlert');

export function MapsNavSection() {
  const { t } = useTranslation(['settings', 'common']);
  const colors = useColors();
  const { linkState } = useWatch();
  const supported = mapsNavNativeAvailable();
  const locale = getLocale();

  const readStatus = useCallback((): MapsNavStatus => (supported ? HuaweiWear.getMapsNavConfig() : DEFAULT_STATUS), [supported]);
  const [access, setAccess] = useState(() => HuaweiWear.getNotificationAccess());
  const [status, setStatus] = useState<MapsNavStatus>(readStatus);
  const [previewDir, setPreviewDir] = useState<MapsNavDirection>('left');
  const [busy, setBusy] = useState(false);
  const [note, setNote] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const refresh = useCallback(() => {
    setAccess(HuaweiWear.getNotificationAccess());
    setStatus(readStatus());
  }, [readStatus]);
  useNativeRefresh(refresh);

  const save = async (next: Pick<MapsNavStatus, 'enabled' | 'style' | 'cadence'>) => {
    if (!supported) return;
    setError(null);
    setNote(null);
    try {
      await HuaweiWear.setMapsNavConfig(next);
      setStatus((prev) => ({ ...prev, ...next }));
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      refresh();
    }
  };

  const sendTest = async () => {
    if (!supported) return;
    setError(null);
    setNote(null);
    setBusy(true);
    try {
      const ok = await HuaweiWear.testMapsNavAlert(previewDir);
      setNote(ok ? t('mapsNav.testSent') : t('mapsNav.testNotConnected'));
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      setBusy(false);
      refresh();
    }
  };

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
  const directionChips = useMemo<ChipRowItem[]>(
    () =>
      MAPS_NAV_DIRECTIONS.map((dir) => ({
        key: dir,
        label: t(`mapsNav.directions.${dir}`),
        selected: previewDir === dir,
        role: 'radio',
        onPress: () => setPreviewDir(dir),
      })),
    [previewDir, t],
  );

  if (!supported) {
    return (
      <Section title={t('mapsNav.title')} icon="navigate">
        <Notice>{t('mapsNav.needsNewerBuild')}</Notice>
      </Section>
    );
  }

  const connected = linkState === 'connected' || status.connected;

  return (
    <>
      <Section title={t('mapsNav.title')} icon="navigate">
        <AppText variant="body" color={colors.mutedForeground}>{t('mapsNav.intro')}</AppText>
        <KeyValue
          icon="key"
          label={t('notifications.access')}
          value={access.granted ? t('notifications.granted') : t('notifications.notGranted')}
        />
        {!access.granted ? (
          <Button
            label={t('notifications.openAccess')}
            variant="secondary"
            icon="open-outline"
            onPress={() =>
              appAlert(t('notifications.readTitle'), t('notifications.disclosure'), [
                { text: t('common:actions.cancel'), style: 'cancel' },
                { text: t('common:actions.next'), onPress: () => void HuaweiWear.openNotificationAccess().then(refresh) },
              ])
            }
          />
        ) : null}
        <SwitchRow
          icon="navigate"
          label={t('mapsNav.enable')}
          hint={access.granted ? t('mapsNav.enableHint') : t('notifications.grantFirst')}
          value={status.enabled}
          disabled={!access.granted}
          onValueChange={(enabled) => void save({ enabled, style: status.style, cadence: status.cadence })}
        />
      </Section>

      <Section title={t('mapsNav.previewTitle')} icon="watch">
        <NothingBandPreview
          direction={previewDir}
          style={status.style}
          locale={locale}
          deviceLabel={status.watchName ?? 'BAND 10'}
          active={status.enabled && access.granted}
        />
        <ChipRow items={directionChips} />
        <View style={styles.field}>
          <AppText variant="label" color={colors.mutedForeground}>{t('mapsNav.styleLabel')}</AppText>
          <Segmented options={styleOptions} value={status.style} onChange={(style) => void save({ enabled: status.enabled, style, cadence: status.cadence })} />
        </View>
        <View style={styles.field}>
          <AppText variant="label" color={colors.mutedForeground}>{t('mapsNav.cadenceLabel')}</AppText>
          <Segmented options={cadenceOptions} value={status.cadence} onChange={(cadence) => void save({ enabled: status.enabled, style: status.style, cadence })} />
          <AppText variant="caption" color={colors.mutedForeground}>
            {t(status.cadence === 'essential' ? 'mapsNav.cadence.essentialHint' : 'mapsNav.cadence.frequentHint')}
          </AppText>
        </View>
        <Button label={t('mapsNav.testButton')} icon="send" loading={busy} disabled={!connected} onPress={() => void sendTest()} />
        {!connected ? <Notice>{t('mapsNav.connectFirst')}</Notice> : null}
        {note ? <Notice>{note}</Notice> : null}
        {error ? <Notice tone="danger">{error}</Notice> : null}
        <Details>{t('mapsNav.details')}</Details>
      </Section>
    </>
  );
}

const styles = StyleSheet.create({
  field: { gap: spacing.xs },
});
