import { useId } from 'react';
import { useQuery } from '@tanstack/react-query';
import { Banner } from '@astryxdesign/core/Banner';
import { Collapsible } from '@astryxdesign/core/Collapsible';
import { EmptyState } from '@astryxdesign/core/EmptyState';
import { Heading } from '@astryxdesign/core/Heading';
import { ProgressBar } from '@astryxdesign/core/ProgressBar';
import { Spinner } from '@astryxdesign/core/Spinner';
import { Table, type TableColumn } from '@astryxdesign/core/Table';
import { Text } from '@astryxdesign/core/Text';
import { BudgetApi, Configuration, ResponseError, type BudgetAmounts, type BudgetLine, type StateBudget } from '../api/generated';
import { billions, hasPlan, millions, MONTHS, MONTHS_GENITIVE, NO_PLAN } from './budgetFormat';
import { MonthlyChart } from './MonthlyChart';
import './BudgetScreen.css';

const budgetApi = new BudgetApi(new Configuration({ basePath: '' }));

async function fetchBudget(year: number): Promise<StateBudget | null> {
  try {
    return await budgetApi.getStateBudget({ year });
  } catch (e) {
    // 404 z kontraktu: rok jeszcze nie zaimportowany
    if (e instanceof ResponseError && e.response.status === 404) return null;
    throw e;
  }
}

const TOP_DIVISIONS = 15;
const SOURCE = 'Źródło: Ministerstwo Finansów, Trezor (sprawozdania Rb-27 i Rb-28).';

export function BudgetScreen({ year }: { year: number }) {
  const budget = useQuery({ queryKey: ['budget', year], queryFn: () => fetchBudget(year) });

  return (
    <>
      <header className="page-intro">
        <Heading level={1} type="display-1">
          Budżet państwa {year}
        </Heading>
        <Text as="p" color="secondary" textWrap="pretty">
          Ile państwo zebrało i wydało w tym roku w porównaniu z planem po zmianach.
        </Text>
      </header>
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
      {budget.data === null && (
        <EmptyState
          headingLevel={2}
          title={`Brak danych budżetu za ${year}`}
          description="Dane z Ministerstwa Finansów nie zostały jeszcze pobrane. Pojawią się po pierwszym imporcie."
        />
      )}
      {budget.data && <Budget budget={budget.data} />}
    </>
  );
}

function Budget({ budget }: { budget: StateBudget }) {
  const untilMonth = `dane do końca ${MONTHS_GENITIVE[budget.latestMonth - 1]}`;
  const until = `${untilMonth} ${budget.year}`;
  const { revenue, expenditure, deficit } = budget.summary;

  return (
    <div className="budget">
      <Banner
        status="info"
        title={`Wykonanie częściowe: ${until}.`}
        description="Plan to plan po zmianach, czyli z uwzględnieniem zmian w trakcie roku, a nie kwoty z pierwotnej ustawy budżetowej. Kolejny miesiąc pojawi się po publikacji sprawozdania MF."
      />

      <div className="budget-tiles">
        <Tile label="Dochody" amounts={revenue} until={untilMonth} />
        <Tile label="Wydatki" amounts={expenditure} until={untilMonth} />
        <Tile label={deficit.executed > 0 ? 'Nadwyżka' : 'Deficyt'} amounts={deficit} until={untilMonth} />
      </div>

      <section className="budget-section" aria-labelledby="budget-monthly">
        <Heading level={2} id="budget-monthly">
          Wykonanie narastająco, miesiąc po miesiącu
        </Heading>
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
      </section>

      <div className="budget-breakdowns">
        <Breakdown
          id="budget-revenue"
          title="Dochody według źródeł"
          note={`mld zł, wykonanie z planu po zmianach, ${untilMonth}`}
          lines={[...budget.revenueBySource].sort((a, b) => Number(a.code === 'other') - Number(b.code === 'other'))}
          tableLabel={`Dochody według źródeł, mln zł, ${until}`}
          withCode={false}
        />
        <Breakdown
          id="budget-expenditure"
          title="Wydatki według działów"
          note={`${TOP_DIVISIONS} największych działów i pozostałe, mld zł, ${untilMonth}`}
          lines={foldTail(budget.expenditureByDivision)}
          tableLines={budget.expenditureByDivision}
          tableLabel={`Wydatki według działów, mln zł, ${until}`}
          withCode
        />
      </div>

      <p className="budget-soon">
        <Text weight="bold">Dane historyczne: wkrótce.</Text>{' '}
        <Text>Porównanie z latami 2015–2025 pojawi się w kolejnej wersji.</Text>
      </p>
    </div>
  );
}

const plan = (a: BudgetAmounts, format: (zl: number) => string) => (hasPlan(a.planAfterChanges) ? format(a.planAfterChanges) : NO_PLAN);

function Tile({ label, amounts, until }: { label: string; amounts: BudgetAmounts; until: string }) {
  const id = useId();
  const executed = Math.abs(amounts.executed);
  const planned = Math.abs(amounts.planAfterChanges);
  const percent = hasPlan(planned) ? Math.round((executed / planned) * 100) : null;

  return (
    <div className="budget-tile" role="group" aria-labelledby={id}>
      <Heading level={2} id={id} className="budget-tile__label">
        {label}
      </Heading>
      <p className="budget-tile__value">
        <span className="budget-tile__number">{billions(executed)}</span> <span>mld zł</span>
      </p>
      <Text as="p">{hasPlan(planned) ? `z ${billions(planned)} mld zł planu po zmianach` : NO_PLAN}</Text>
      {percent !== null && (
        <ProgressBar value={Math.min(percent, 100)} label={`${label}: ${percent}% planu po zmianach`} isLabelHidden />
      )}
      <Text as="p" weight="semibold">
        {percent !== null ? `${percent}% planu · ` : ''}
        {until}
      </Text>
    </div>
  );
}

function foldTail(lines: BudgetLine[]): BudgetLine[] {
  // backend sortuje działy malejąco po wykonaniu
  if (lines.length <= TOP_DIVISIONS + 1) return lines;
  const tail = lines.slice(TOP_DIVISIONS);
  const sum = (key: keyof BudgetAmounts) => tail.reduce((s, l) => s + l.amounts[key], 0);
  return [
    ...lines.slice(0, TOP_DIVISIONS),
    { code: 'rest', name: `Pozostałe działy (${tail.length})`, amounts: { planAfterChanges: sum('planAfterChanges'), executed: sum('executed') } },
  ];
}

function Breakdown(props: {
  id: string;
  title: string;
  note: string;
  lines: BudgetLine[];
  tableLines?: BudgetLine[];
  tableLabel: string;
  withCode: boolean;
}) {
  const { id, title, note, lines, tableLines = lines, tableLabel, withCode } = props;
  const max = Math.max(...lines.map((l) => Math.max(l.amounts.planAfterChanges, l.amounts.executed)));
  const width = (zl: number) => `${(Math.max(zl, 0) / max) * 100}%`;

  return (
    <section className="budget-section" aria-labelledby={id}>
      <Heading level={2} id={id}>
        {title}
      </Heading>
      <Text as="p" color="secondary">
        {note}
      </Text>
      <ul className="chart-legend" aria-label="Legenda">
        <li>
          <span className="swatch swatch--executed" aria-hidden="true" /> wykonanie
        </li>
        <li>
          <span className="swatch swatch--plan" aria-hidden="true" /> plan po zmianach
        </li>
      </ul>
      <ul className="bars">
        {lines.map(({ code, name, amounts }) => (
          <li key={code} className="bars__row">
            <span className="bars__name">{name}</span>
            <span className="bars__value">
              {billions(amounts.executed)}
              {hasPlan(amounts.planAfterChanges) ? ` z ${billions(amounts.planAfterChanges)}` : `, ${NO_PLAN}`}
            </span>
            <span className="bars__track" aria-hidden="true">
              <span className="bars__plan" style={{ width: width(amounts.planAfterChanges) }} />
              <span className="bars__executed" style={{ width: width(amounts.executed) }} />
            </span>
          </li>
        ))}
      </ul>
      <DataTable
        label={tableLabel}
        rows={tableLines.map(({ code, name, amounts }) => ({
          id: code,
          code,
          name,
          executed: millions(amounts.executed),
          plan: plan(amounts, millions),
        }))}
        columns={[
          ...(withCode ? [{ key: 'code', header: 'Dział', width: { type: 'pixel' as const, value: 72 } }] : []),
          { key: 'name', header: withCode ? 'Nazwa' : 'Źródło', width: { type: 'proportional', value: 3 } },
          { key: 'executed', header: 'Wykonanie', align: 'end' },
          { key: 'plan', header: 'Plan po zmianach', align: 'end' },
        ]}
      />
      <Text as="p" type="supporting" color="secondary">
        {SOURCE}
      </Text>
    </section>
  );
}

type Row = Record<string, string> & { id: string };

function DataTable({ label, rows, columns }: { label: string; rows: Row[]; columns: TableColumn<Row>[] }) {
  return (
    <Collapsible trigger="Pokaż dane w tabeli" defaultIsOpen={false} className="data-table">
      <div className="data-table__scroll" role="region" aria-label={label} tabIndex={0}>
        <Table aria-label={label} data={rows} columns={columns} idKey="id" density="compact" dividers="rows" />
      </div>
    </Collapsible>
  );
}
