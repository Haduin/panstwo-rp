import { SegmentedControl, SegmentedControlItem } from '@astryxdesign/core/SegmentedControl';
import { Text } from '@astryxdesign/core/Text';
import { Section } from '../../../shared/section/section';
import { SourceInfo } from '../../../shared/source-info/source-info';
import { trezorUrl } from '../../../shared/data-sources';
import { billions, MONTHS_GENITIVE, MONTHS_SHORT, plan } from '../budget.utils';
import { DataTable } from '../data-table/data-table';
import { YearBars } from '../year-bars/year-bars';
import { useHistoryChart, type HistoryView } from './history-chart.hook';
import type { HistoryChartProps } from './history-chart.props';
import {
  inflationPercent,
  quarterRange,
  signedBillions,
  TAXES,
  taxCell,
  yearLabel,
} from './history-chart.utils';

export function HistoryChart({ years, inflation }: HistoryChartProps) {
  const { data, range, current, last, base, quartersOnly, view, setView, real, pointOf } = useHistoryChart(years, inflation);

  return (
    <Section id="budget-history" title={`Budżet państwa w latach ${range}`}>
      <Text as="p" color="secondary" textWrap="pretty">
        Wykonanie w całym roku, mld zł{real ? ` (w cenach ${base} r.)` : ''}. Plan po zmianach (z uwzględnieniem zmian w trakcie roku) w dymku i w tabeli. Najedź na wykres albo przejdź do niego klawiszem Tab i użyj strzałek, aby zobaczyć kwoty.
        {current && ` Rok ${current.year} jest w toku: kwoty narastająco do końca ${MONTHS_GENITIVE[current.month - 1]}.`}
      </Text>
      {base !== undefined && (
        <SegmentedControl label="Kwoty na wykresie" value={view} onChange={(v) => setView(v as HistoryView)}>
          <SegmentedControlItem value="nominal" label="Nominalnie" />
          <SegmentedControlItem value="real" label={`W cenach ${base} r.`} />
        </SegmentedControl>
      )}
      <YearBars
        points={data}
        real={real}
        title={`Dochody i wydatki budżetu państwa w latach ${range}${real ? `, w cenach ${base} r.` : ''}`}
        tick={(y) => (y === current?.year ? `${y} (do ${MONTHS_SHORT[current.month - 1]})` : String(y))}
      />
      <Text as="p" type="supporting" color="secondary" textWrap="pretty">
        To dochody budżetu państwa. Część wpływów z PIT i CIT należy do samorządów, a od 2025 r. samorządy dostają znacznie
        większą część PIT: ile trafia do nich w każdym roku, pokazuje sekcja „PIT i CIT w latach”.
        {base === undefined
          ? ' Kwoty nie uwzględniają inflacji.'
          : ` Kwoty w cenach ${base} r. przeliczamy wskaźnikiem cen towarów i usług konsumpcyjnych (CPI, GUS): pokazują, ile byłyby warte przy cenach z ${base} r. To miara cen w koszyku gospodarstw domowych, a nie deflator PKB.`}
        {quartersOnly?.inflation?.quarters &&
          ` Dla ${quartersOnly.year} r. GUS nie podał jeszcze średniej rocznej: bierzemy średnią z ${quarterRange(quartersOnly.inflation.quarters)} kw.`}
      </Text>
      <DataTable
        label={`Budżet państwa w latach ${range}, wykonanie i plan po zmianach, mld zł`}
        rows={years.map((y) => {
          const point = pointOf(y.year);
          return {
            id: String(y.year),
            year: yearLabel(y),
            revenue: billions(y.totals.revenue.executed),
            revenuePlan: plan(y.totals.revenue, billions),
            expenditure: billions(y.totals.expenditure.executed),
            expenditurePlan: plan(y.totals.expenditure, billions),
            deficit: signedBillions(y.totals.deficit.executed),
            deficitPlan: plan(y.totals.deficit, signedBillions),
            ...Object.fromEntries(TAXES.map((t) => [t.code, taxCell(y, t.code)])),
            inflation: point?.inflation ? inflationPercent(point.inflation.index) : '–',
            revenueReal: point?.real ? billions(point.real.revenue * 1e9) : '–',
            expenditureReal: point?.real ? billions(point.real.expenditure * 1e9) : '–',
          };
        })}
        columns={[
          { key: 'year', header: 'Rok' },
          { key: 'revenue', header: 'Dochody', align: 'end' },
          { key: 'revenuePlan', header: 'Dochody: plan', align: 'end' },
          { key: 'expenditure', header: 'Wydatki', align: 'end' },
          { key: 'expenditurePlan', header: 'Wydatki: plan', align: 'end' },
          { key: 'deficit', header: 'Wynik: deficyt (−) albo nadwyżka (+)', align: 'end' },
          { key: 'deficitPlan', header: 'Wynik: plan', align: 'end' },
          ...TAXES.map((t) => ({ key: t.code, header: t.header, align: 'end' as const })),
          ...(base === undefined
            ? []
            : [
                { key: 'inflation', header: 'Inflacja (CPI)', align: 'end' as const },
                { key: 'revenueReal', header: `Dochody w cenach ${base} r.`, align: 'end' as const },
                { key: 'expenditureReal', header: `Wydatki w cenach ${base} r.`, align: 'end' as const },
              ]),
        ]}
      />
      {last && (
        <SourceInfo
          dataset="budgetHistory"
          trigger={inflation ? 'Źródło danych: budżet' : undefined}
          links={[
            { label: `Trezor, Rb-27 za ${last.year}`, href: trezorUrl('RB27', last.year, 12) },
            { label: `Trezor, Rb-28 za ${last.year}`, href: trezorUrl('RB28', last.year, 12) },
          ]}
        />
      )}
      {inflation && (
        <SourceInfo
          dataset="inflation"
          trigger="Źródło danych: inflacja"
          fetchedAt={inflation.fetchedAt}
          links={[
            { label: 'GUS BDL, CPI dla Polski (JSON)', href: inflation.sourceUrl },
            { label: 'GUS, Bank Danych Lokalnych', href: 'https://bdl.stat.gov.pl/bdl/dane/podgrup/temat' },
          ]}
        />
      )}
    </Section>
  );
}
