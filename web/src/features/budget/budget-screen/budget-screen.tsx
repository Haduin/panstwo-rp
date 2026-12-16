import { Banner } from '@astryxdesign/core/Banner';
import { EmptyState } from '@astryxdesign/core/EmptyState';
import { Spinner } from '@astryxdesign/core/Spinner';
import { Text } from '@astryxdesign/core/Text';
import { PageIntro } from '../../../shared/page-intro/page-intro';
import { BudgetReport } from '../budget-report/budget-report';
import { useBudgetScreen } from './budget-screen.hook';
import type { BudgetScreenProps } from './budget-screen.props';
import './budget-screen.css';

export function BudgetScreen({ year }: BudgetScreenProps) {
  const { budget, transfers, history, localGovernment } = useBudgetScreen(year);

  return (
    <>
      <PageIntro
        title={`Budżet państwa ${year}`}
        description="Ile państwo zebrało i wydało w tym roku w porównaniu z planem po zmianach."
      />
      {budget.isPending && (
        <p className="budget-status" role="status">
          <Spinner size="sm" /> <Text>Wczytuję dane budżetu…</Text>
        </p>
      )}
      {budget.isError && (
        <Banner
          status="error"
          title="Nie udało się pobrać danych budżetu"
          description="Serwer nie odpowiada albo zwrócił błąd. Spróbuj odświeżyć stronę za chwilę."
        />
      )}
      {/* celowo === null: null to 404 (brak danych), undefined to jeszcze ładowanie */}
      {budget.data === null && (
        <EmptyState
          headingLevel={2}
          title={`Brak danych budżetu za ${year}`}
          description="Dane z Ministerstwa Finansów nie zostały jeszcze pobrane. Pojawią się po pierwszym imporcie."
        />
      )}
      {budget.data && (
        <BudgetReport
          budget={budget.data}
          transfers={transfers.data ?? undefined}
          transfersFailed={transfers.isError}
          history={history.data?.years}
          historyFailed={history.isError}
          inflation={history.data?.inflation}
          localGovernment={localGovernment.data ?? undefined}
          localGovernmentFailed={localGovernment.isError}
        />
      )}
    </>
  );
}
