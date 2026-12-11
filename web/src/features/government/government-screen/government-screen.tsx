import { Button } from '@astryxdesign/core/Button';
import { EmptyState } from '@astryxdesign/core/EmptyState';
import { Text } from '@astryxdesign/core/Text';
import { ErrorPanel } from '../../../shared/error-panel/error-panel';
import { PageIntro } from '../../../shared/page-intro/page-intro';
import { Section } from '../../../shared/section/section';
import { SourceInfo } from '../../../shared/source-info/source-info';
import { Table } from '../../../shared/table/table';
import { isEmpty } from '../../../shared/type-guards/type-guards';
import { useGovernmentScreen } from './government-screen.hook';
import {
  CURRENT_COLUMNS,
  currentRows,
  currentSourceLinks,
  HISTORY_COLUMNS,
  HISTORY_PAGE_SIZE,
  historyRows,
} from './government-screen.utils';
import './government-screen.css';

/** Skład Rady Ministrów dziś i urzędy sprawowane wcześniej, z postanowień Prezydenta w Monitorze Polskim. */
export function GovernmentScreen() {
  const ministers = useGovernmentScreen();

  return (
    <div className="government">
      <PageIntro
        title="Rada Ministrów"
        description="Kto dziś zasiada w rządzie i kto sprawował urzędy wcześniej, od 2023 r. Bez wiceministrów: ich powołań nie ogłasza się w Monitorze Polskim."
      />
      {ministers.isPending ? (
        <Text as="p" color="secondary" role="status">
          Wczytuję skład rządu…
        </Text>
      ) : ministers.isError ? (
        <ErrorPanel
          title="Błąd pobierania"
          headingLevel={2}
          action={<Button label="Spróbuj ponownie" variant="primary" onClick={() => ministers.refetch()} />}
        >
          Nie udało się wczytać składu rządu. Spróbuj ponownie za chwilę.
        </ErrorPanel>
      ) : isEmpty(ministers.data) ? (
        <EmptyState headingLevel={2} title="Brak danych" description="Nie pobraliśmy jeszcze postanowień o składzie rządu." />
      ) : (
        <>
          <Section id="sklad" title="Skład dziś">
            <Text as="p" color="secondary">
              Wicepremier zwykle kieruje też ministerstwem, więc ta sama osoba może mieć dwa wiersze.
            </Text>
            <Table label="Skład Rady Ministrów dziś" rows={currentRows(ministers.data)} columns={CURRENT_COLUMNS} />
            <SourceInfo dataset="government" links={currentSourceLinks(ministers.data)} />
          </Section>
          <Section id="wczesniej" title="Wcześniej">
            <Text as="p" color="secondary">
              Urzędy zakończone odwołaniem, dymisją albo powołaniem nowego rządu, od ostatnio zakończonych. „Do” to dzień
              odwołania: tego dnia urząd sprawuje już następca.
            </Text>
            <Table
              label="Urzędy sprawowane wcześniej"
              rows={historyRows(ministers.data)}
              columns={HISTORY_COLUMNS}
              pageSize={HISTORY_PAGE_SIZE}
            />
          </Section>
        </>
      )}
    </div>
  );
}
