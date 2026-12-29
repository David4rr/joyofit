import { useCallback, useMemo, useState } from 'react';
import { useTranslation } from 'react-i18next';

import { appAlert } from '@/components/AppAlert';
import { AppText } from '@/components/AppText';
import { Button } from '@/components/Button';
import { ChipRow, type ChipRowItem } from '@/components/ChipRow';
import { Details } from '@/components/Details';
import { KeyValue } from '@/components/KeyValue';
import { Section } from '@/components/Screen';
import { Notice } from '@/components/States';
import { SwitchRow } from '@/components/SwitchRow';
import { MapsNavControls } from '@/features/mapsnav/MapsNavControls';
import { NothingBandPreview } from '@/features/mapsnav/NothingBandPreview';
import { MAPS_NAV_DIRECTIONS } from '@/features/mapsnav/preview';
import { useNativeRefresh } from '@/features/settings/useNativeRefresh';
import { errorMessage } from '@/format';
import { getLocale } from '@/i18n';
import { useWatch } from '@/state/WatchProvider';
import { useColors } from '@/theme';
import { hasNative, HuaweiWear, type MapsNavConfigUpdate, type MapsNavDirection, type MapsNavStatus } from '@/wear';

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

  const readStatus = useCallback(
    (): MapsNavStatus => (supported ? { ...DEFAULT_STATUS, ...HuaweiWear.getMapsNavConfig() } : DEFAULT_STATUS),
    [supported],
  );
  const [access, setAccess] = useState(() => HuaweiWear.getNotificationAccess());
  const [status, setStatus] = useState<MapsNavStatus>(readStatus);
  const [previewDir, setPreviewDir] = useState<MapsNavDirection>('left');
  const [testing, setTesting] = useState(false);
  const [note, setNote] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const refresh = useCallback(() => {
    setAccess(HuaweiWear.getNotificationAccess());
    setStatus(readStatus());
  }, [readStatus]);
  useNativeRefresh(refresh);

  const save = async (next: MapsNavConfigUpdate) => {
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
    setError(null);
    setNote(null);
    setTesting(true);
    try {
      const ok = await HuaweiWear.testMapsNavAlert(previewDir);
      setNote(ok ? t('mapsNav.testSent') : t('mapsNav.testNotConnected'));
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      setTesting(false);
      refresh();
    }
  };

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
  const cfg: MapsNavConfigUpdate = {
    enabled: status.enabled,
    style: status.style,
    cadence: status.cadence,
  };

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
          onValueChange={(enabled) => void save({ ...cfg, enabled })}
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
        <Button
          label={t('mapsNav.testButton')}
          variant="primary"
          icon="send"
          loading={testing}
          disabled={!connected || testing}
          onPress={() => void sendTest()}
        />
        {!connected ? <Notice>{t('mapsNav.connectFirst')}</Notice> : null}
        {note ? <Notice>{note}</Notice> : null}
        {error ? <Notice tone="danger">{error}</Notice> : null}
        <MapsNavControls
          style={status.style}
          cadence={status.cadence}
          onStyle={(style) => void save({ ...cfg, style })}
          onCadence={(cadence) => void save({ ...cfg, cadence })}
        />
        <Details>{t('mapsNav.details')}</Details>
      </Section>
    </>
  );
}
