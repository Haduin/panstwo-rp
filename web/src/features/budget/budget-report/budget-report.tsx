import { Banner } from '@astryxdesign/core/Banner';
import { trezorUrl } from '../../../shared/data-sources';
import { ErrorPanel } from '../../../shared/error-panel/error-panel';
import { Section } from '../../../shared/section/section';
import { SourceInfo } from '../../../shared/source-info/source-info';
import { Breakdown } from '../breakdown/breakdown';
import { BudgetTile } from '../budget-tile/budget-tile';
import { millions, MONTHS, MONTHS_GENITIVE, netSources, plan } from '../budget.utils';
import { DataTable } from '../data-table/data-table';
import { DivisionHistory } from '../division-history/division-history';
import { HistoryChart } from '../history-chart/history-chart';
import { LocalGovernment } from '../local-government/local-government';
import { localGovernmentYears } from '../local-government/local-government.utils';
import { MonthlyChart } from '../monthly-chart/monthly-chart';
import { TaxSplit } from '../tax-split/tax-split';
import { TaxSplitHistory } from '../tax-split-history/tax-split-history';
import { foldTail, sortSources, TOP_DIVISIONS } from './budget-report.utils';
import type { BudgetReportProps } from './budget-report.props';
import './budget-report.css';

export function BudgetReport({
  budget,
  transfers,
  transfersFailed,
  history,
  historyFailed,
  inflation,
  localGovernment,
  localGovernmentFailed,
}: BudgetReportProps) {
  const untilMonth = `dane do końca ${MONTHS_GENITIVE[budget.latestMonth - 1]}`;
  const until = `${untilMonth} ${budget.year}`;
  const { revenue, expenditure, deficit } = budget.summary;
  const { year, latestMonth: month } = budget;
  const report = (name: 'RB27' | 'RB28', m: number) => ({
    label: `Trezor, ${name === 'RB27' ? 'Rb-27' : 'Rb-28'} za ${MONTHS[m - 1]} ${year}`,
    href: trezorUrl(name, year, m),
  });
  const rb27 = report('RB27', month);
  const rb28 = report('RB28', month);
  // czekamy na historię: zakres lat ma być ten sam co w „Budżecie państwa w latach”, bez przeskoku po jej wczytaniu
  const localYears = localGovernment && (history || historyFailed) ? localGovernmentYears(localGovernment, history?.[0]?.year) : [];
  const hasLocalGovernment = localYears.length > 1;

  return (
    <div className="budget">
      <Banner
        status="info"
        title={`Wykonanie częściowe: ${until}.`}
        description="Plan to plan po zmianach, czyli z uwzględnieniem zmian w trakcie roku, a nie kwoty z pierwotnej ustawy budżetowej. Kolejny miesiąc pojawi się po publikacji sprawozdania MF."
      />

      <div className="budget-tiles">
        <BudgetTile label="Dochody" amounts={revenue} until={untilMonth} />
        <BudgetTile label="Wydatki" amounts={expenditure} until={untilMonth} />
        <BudgetTile label={deficit.executed > 0 ? 'Nadwyżka' : 'Deficyt'} amounts={deficit} until={untilMonth} />
      </div>
      <SourceInfo dataset="budgetTotals" links={[rb27, rb28]} />

      <Section id="budget-monthly" title="Wykonanie narastająco, miesiąc po miesiącu">
        <MonthlyChart months={budget.months} latestMonth={budget.latestMonth} />
        <DataTable
          label={`Wykonanie narastająco i plan po zmianach, mln zł, ${until}`}
          rows={budget.months.map((m) => ({
            id: String(m.month),
            month: MONTHS[m.month - 1],
            revenue: millions(m.revenue.executed),
            revenuePlan: plan(m.revenue, millions),
            expenditure: millions(m.expenditure.executed),
            expenditurePlan: plan(m.expenditure, millions),
          }))}
          columns={[
            { key: 'month', header: 'Miesiąc' },
            { key: 'revenue', header: 'Dochody: wykonanie', align: 'end' },
            { key: 'revenuePlan', header: 'Dochody: plan po zmianach', align: 'end' },
            { key: 'expenditure', header: 'Wydatki: wykonanie', align: 'end' },
            { key: 'expenditurePlan', header: 'Wydatki: plan po zmianach', align: 'end' },
          ]}
        />
        <SourceInfo dataset="budgetTotals" links={[rb27, rb28]} />
      </Section>

      <div className="budget-breakdowns">
        <Breakdown
          id="budget-revenue"
          title="Dochody według tytułów"
          note={`mld zł, wykonanie z planu po zmianach, ${untilMonth}. PIT i CIT po przekazaniu udziałów samorządom.`}
          lines={sortSources(netSources(budget.revenueBySource))}
          tableLabel={`Dochody według tytułów, mln zł, ${until}`}
          withCode={false}
          source={<SourceInfo dataset="revenue" links={[rb27]} />}
        />
        <TaxSplit
          lines={budget.revenueBySource}
          until={untilMonth}
          source={<SourceInfo dataset="revenue" links={[rb27]} />}
          hasLocalGovernment={hasLocalGovernment}
        />
        <Breakdown
          id="budget-expenditure"
          title="Wydatki według działów"
          note={`${TOP_DIVISIONS} największych działów i pozostałe, mld zł, ${untilMonth}`}
          lines={foldTail(budget.expenditureByDivision)}
          tableLines={budget.expenditureByDivision}
          tableLabel={`Wydatki według działów, mln zł, ${until}`}
          withCode
          source={<SourceInfo dataset="divisions" links={[rb28]} />}
        />
        {transfers && (
          <Breakdown
            id="budget-transfers"
            title="Komu budżet przekazuje pieniądze"
            note={`mld zł, kasowo, wykonanie narastająco z planu po zmianach, ${untilMonth}. To dotacje z budżetu państwa, a nie całe przychody odbiorców: NFZ i ZUS żyją głównie ze składek.`}
            lines={transfers.transfers}
            tableLabel={`Transfery z budżetu państwa, mln zł, ${until}`}
            withCode={false}
            nameHeader="Odbiorca"
            source={<SourceInfo dataset="transfers" links={[report('RB28', transfers.month)]} />}
          />
        )}
        {transfersFailed && (
          <ErrorPanel title="Nie udało się pobrać transferów z budżetu" headingLevel={2}>
            Pozostałe dane budżetu są aktualne. Spróbuj odświeżyć stronę za chwilę.
          </ErrorPanel>
        )}
      </div>

      {/* sam bieżący rok nie jest porównaniem: wykres dopiero od dwóch lat */}
      {history && history.length > 1 && (
        <>
          <HistoryChart years={history} inflation={inflation} />
          <TaxSplitHistory years={history} hasLocalGovernment={hasLocalGovernment} />
          <DivisionHistory years={history} />
        </>
      )}
      {historyFailed && (
        <ErrorPanel title="Nie udało się pobrać budżetu z poprzednich lat" headingLevel={2}>
          Dane za bieżący rok są aktualne. Spróbuj odświeżyć stronę za chwilę.
        </ErrorPanel>
      )}
      {localGovernment && hasLocalGovernment && <LocalGovernment entity={localGovernment} years={localYears} />}
      {localGovernmentFailed && (
        <ErrorPanel title="Nie udało się pobrać finansów samorządów" headingLevel={2}>
          Dane budżetu państwa są aktualne. Spróbuj odświeżyć stronę za chwilę.
        </ErrorPanel>
      )}
    </div>
  );
}
