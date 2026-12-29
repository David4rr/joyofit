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
  displayMode: 'notification',
  style: 'nothing',
  cadence: 'essential',
  connected: false,
  watchName: null,
  hasSavedWatchface: false,
};

const mapsNavNativeAvailable = () =>
  hasNative('getMapsNavConfig') && hasNative('setMapsNavConfig') && hasNative('testMapsNavAlert');

export function MapsNavSection() {
  const { t } = useTranslation(['settings', 'common']);
  const colors = useColors();
  const { linkState } = useWatch();
  const supported = mapsNavNativeAvailable();
  const canRestore = hasNative('restoreMapsNavWatchface');
  const locale = getLocale();

  const readStatus = useCallback(
    (): MapsNavStatus => (supported ? { ...DEFAULT_STATUS, ...HuaweiWear.getMapsNavConfig() } : DEFAULT_STATUS),
    [supported],
  );
  const [access, setAccess] = useState(() => HuaweiWear.getNotificationAccess());
  const [status, setStatus] = useState<MapsNavStatus>(readStatus);
  const [previewDir, setPreviewDir] = useState<MapsNavDirection>('left');
  const [busy, setBusy] = useState<'test' | 'restore' | null>(null);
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

  const runAction = async (kind: 'test' | 'restore', fn: () => Promise<boolean>, okMsg: string, failMsg: string) => {
    setError(null);
    setNote(null);
    setBusy(kind);
    try {
      setNote((await fn()) ? okMsg : failMsg);
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      setBusy(null);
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
    displayMode: status.displayMode,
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
          displayMode={status.displayMode}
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
          loading={busy === 'test'}
          disabled={!connected || busy !== null}
          onPress={() =>
            void runAction('test', () => HuaweiWear.testMapsNavAlert(previewDir), t('mapsNav.testSent'), t('mapsNav.testNotConnected'))
          }
        />
        {canRestore && (status.displayMode !== 'notification' || status.hasSavedWatchface) ? (
          <Button
            label={t('mapsNav.restoreButton')}
            variant="secondary"
            icon="refresh"
            loading={busy === 'restore'}
            disabled={!connected || busy !== null}
            onPress={() =>
              void runAction('restore', () => HuaweiWear.restoreMapsNavWatchface(), t('mapsNav.restoreDone'), t('mapsNav.testNotConnected'))
            }
          />
        ) : null}
        {!connected ? <Notice>{t('mapsNav.connectFirst')}</Notice> : null}
        {note ? <Notice>{note}</Notice> : null}
        {error ? <Notice tone="danger">{error}</Notice> : null}
        <MapsNavControls
          displayMode={status.displayMode}
          style={status.style}
          cadence={status.cadence}
          onDisplayMode={(displayMode) => void save({ ...cfg, displayMode })}
          onStyle={(style) => void save({ ...cfg, style })}
          onCadence={(cadence) => void save({ ...cfg, cadence })}
        />
        <Details>{t('mapsNav.details')}</Details>
      </Section>
    </>
  );
}
