import { Button } from '@astryxdesign/core/Button';
import { EmptyState } from '@astryxdesign/core/EmptyState';
import { Text } from '@astryxdesign/core/Text';
import { ErrorPanel } from '../../../shared/error-panel/error-panel';
import { PageIntro } from '../../../shared/page-intro/page-intro';
import { isEmpty } from '../../../shared/type-guards/type-guards';
import { CabinetChanges } from '../cabinet-changes/cabinet-changes';
import { CabinetOnDay } from '../cabinet-on-day/cabinet-on-day';
import { MinisterRoles } from '../minister-roles/minister-roles';
import { useGovernmentScreen } from './government-screen.hook';
import './government-screen.css';

/** Skład Rady Ministrów w wybranym dniu, zmiany w składzie i urzędy jednej osoby, z postanowień Prezydenta w Monitorze Polskim. */
export function GovernmentScreen() {
  const { ministers, day, firstDay, lastDay, setDay, person, personRoles } = useGovernmentScreen();

  return (
    <div className="government">
      <PageIntro
        title="Rada Ministrów"
        description="Kto zasiadał w rządzie w wybranym dniu i jak zmieniał się skład, od 2023 r. Bez wiceministrów: ich powołań nie ogłasza się w Monitorze Polskim."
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
          {person && <MinisterRoles person={person} roles={personRoles} />}
          <CabinetOnDay roles={ministers.data} day={day} firstDay={firstDay} lastDay={lastDay} onDayChange={setDay} />
          <CabinetChanges roles={ministers.data} />
        </>
      )}
    </div>
  );
}
