import { Text } from '@astryxdesign/core/Text';
import { Section } from '../../../shared/section/section';
import { SourceInfo } from '../../../shared/source-info/source-info';
import { trezorUrl } from '../../../shared/data-sources';
import { billions, MONTHS_GENITIVE, MONTHS_SHORT, plan } from '../budget.utils';
import { DataTable } from '../data-table/data-table';
import { YearBars } from '../year-bars/year-bars';
import type { HistoryChartProps } from './history-chart.props';
import { signedBillions, TAXES, taxCell, toYearPoint, yearLabel, yearRange } from './history-chart.utils';

export function HistoryChart({ years }: HistoryChartProps) {
  const data = years.map(toYearPoint);
  const range = yearRange(years);
  const current = data.find((p) => p.partial);
  const closed = years.filter((y) => y.month === 12);
  const last = closed[closed.length - 1];

  return (
    <Section id="budget-history" title={`Budżet państwa w latach ${range}`}>
      <Text as="p" color="secondary" textWrap="pretty">
        Wykonanie w całym roku, mld zł. Plan po zmianach (z uwzględnieniem zmian w trakcie roku) w dymku i w tabeli. Najedź na wykres albo przejdź do niego klawiszem Tab i użyj strzałek, aby zobaczyć kwoty.
        {current && ` Rok ${current.year} jest w toku: kwoty narastająco do końca ${MONTHS_GENITIVE[current.month - 1]}.`}
      </Text>
      <YearBars
        points={data}
        title={`Dochody i wydatki budżetu państwa w latach ${range}`}
        tick={(y) => (y === current?.year ? `${y} (do ${MONTHS_SHORT[current.month - 1]})` : String(y))}
      />
      <Text as="p" type="supporting" color="secondary" textWrap="pretty">
        To dochody budżetu państwa. Część wpływów z PIT i CIT należy do samorządów, a od 2025 r. samorządy dostają znacznie
        większą część PIT: ile trafia do nich w każdym roku, pokazuje sekcja „PIT i CIT w latach”. Kwoty nie uwzględniają inflacji.
      </Text>
      <DataTable
        label={`Budżet państwa w latach ${range}, wykonanie i plan po zmianach, mld zł`}
        rows={years.map((y) => ({
          id: String(y.year),
          year: yearLabel(y),
          revenue: billions(y.totals.revenue.executed),
          revenuePlan: plan(y.totals.revenue, billions),
          expenditure: billions(y.totals.expenditure.executed),
          expenditurePlan: plan(y.totals.expenditure, billions),
          deficit: signedBillions(y.totals.deficit.executed),
          deficitPlan: plan(y.totals.deficit, signedBillions),
          ...Object.fromEntries(TAXES.map((t) => [t.code, taxCell(y, t.code)])),
        }))}
        columns={[
          { key: 'year', header: 'Rok' },
          { key: 'revenue', header: 'Dochody', align: 'end' },
          { key: 'revenuePlan', header: 'Dochody: plan', align: 'end' },
          { key: 'expenditure', header: 'Wydatki', align: 'end' },
          { key: 'expenditurePlan', header: 'Wydatki: plan', align: 'end' },
          { key: 'deficit', header: 'Wynik: deficyt (−) albo nadwyżka (+)', align: 'end' },
          { key: 'deficitPlan', header: 'Wynik: plan', align: 'end' },
          ...TAXES.map((t) => ({ key: t.code, header: t.header, align: 'end' as const })),
        ]}
      />
      {last && (
        <SourceInfo
          dataset="budgetHistory"
          links={[
            { label: `Trezor, Rb-27 za ${last.year}`, href: trezorUrl('RB27', last.year, 12) },
            { label: `Trezor, Rb-28 za ${last.year}`, href: trezorUrl('RB28', last.year, 12) },
          ]}
        />
      )}
    </Section>
  );
}
