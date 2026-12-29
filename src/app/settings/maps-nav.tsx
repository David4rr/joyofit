import { useTranslation } from 'react-i18next';

import { IosUnavailable, isIos } from '@/components/IosUnavailable';
import { Screen } from '@/components/Screen';
import { MapsNavSection } from '@/features/mapsnav/MapsNavSection';

export default function MapsNavSettingsScreen() {
  const { t } = useTranslation('settings');
  return (
    <Screen>
      {isIos ? (
        <IosUnavailable title={t('mapsNav.title')} icon="navigate" reason={t('mapsNav.iosUnavailable')} />
      ) : (
        <MapsNavSection />
      )}
    </Screen>
  );
}
