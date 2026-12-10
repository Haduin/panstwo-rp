import { Bar, BarChart, CartesianGrid, Cell, Tooltip, XAxis, YAxis } from 'recharts';
import { Text } from '@astryxdesign/core/Text';
import { Section } from '../../../shared/section/section';
import { SourceInfo } from '../../../shared/source-info/source-info';
import { trezorUrl } from '../../../shared/data-sources';
import { billions, MONTHS_GENITIVE, MONTHS_SHORT, plan } from '../budget.utils';
import { ChartLegend } from '../chart-legend/chart-legend';
import { DataTable } from '../data-table/data-table';
import { SERIES } from '../monthly-chart/monthly-chart.utils';
import { YearTooltip } from '../year-tooltip/year-tooltip';
import type { HistoryChartProps } from './history-chart.props';
import { signedBillions, TAXES, taxCell, toYearPoint, yearLabel, yearRange } from './history-chart.utils';
import './history-chart.css';

// wydatki kreskowane: serie rozróżnia kształt wypełnienia, nie sam kolor (propozycja A)
const HATCH = 'budget-history-hatch';
const fill = (key: 'revenue' | 'expenditure') => (key === 'expenditure' ? `url(#${HATCH})` : SERIES.revenue.color);

const swatch = (key: 'revenue' | 'expenditure' | 'partial') => (
  <svg width="14" height="14" aria-hidden="true">
    <rect
      x="1"
      y="1"
      width="12"
      height="12"
      fill={key === 'partial' ? 'var(--color-text-secondary)' : fill(key)}
      fillOpacity={key === 'partial' ? 0.4 : 1}
      stroke={key === 'partial' ? 'var(--color-text-secondary)' : SERIES[key].color}
      strokeWidth="2"
    />
  </svg>
);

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
      <ChartLegend
        items={[
          { marker: swatch('revenue'), label: 'Dochody' },
          { marker: swatch('expenditure'), label: 'Wydatki' },
          ...(current ? [{ marker: swatch('partial'), label: 'rok w toku (dane częściowe)' }] : []),
        ]}
      />
      <div className="history-chart">
        <BarChart
          responsive
          style={{ width: '100%', height: '100%' }}
          data={data}
          margin={{ top: 8, right: 16, bottom: 0, left: 0 }}
          title={`Dochody i wydatki budżetu państwa w latach ${range}`}
        >
          <defs>
            <pattern id={HATCH} width="6" height="6" patternUnits="userSpaceOnUse" patternTransform="rotate(45)">
              <rect width="6" height="6" fill={SERIES.expenditure.color} />
              <line x1="0" y1="0" x2="0" y2="6" stroke="var(--color-background-body)" strokeWidth="2" />
            </pattern>
          </defs>
          <CartesianGrid vertical={false} stroke="var(--color-border)" strokeOpacity={0.5} />
          <XAxis
            dataKey="year"
            tickFormatter={(y: number) => (y === current?.year ? `${y} (do ${MONTHS_SHORT[current.month - 1]})` : String(y))}
            tick={{ fill: 'var(--color-text-secondary)', fontSize: 14 }}
            stroke="var(--color-border)"
            interval="preserveStartEnd"
          />
          <YAxis
            width={44}
            tickFormatter={(v: number) => v.toLocaleString('pl-PL')}
            tick={{ fill: 'var(--color-text-secondary)', fontSize: 14 }}
            axisLine={false}
            tickLine={false}
          />
          {(['revenue', 'expenditure'] as const).map((key) => (
            <Bar key={key} dataKey={key} name={SERIES[key].name} fill={fill(key)} isAnimationActive={false}>
              {data.map((p) => (
                <Cell key={p.year} fillOpacity={p.partial ? 0.4 : 1} stroke={SERIES[key].color} strokeWidth={p.partial ? 2 : 0} />
              ))}
            </Bar>
          ))}
          <Tooltip content={YearTooltip} cursor={{ fill: 'var(--color-border)', fillOpacity: 0.3 }} isAnimationActive={false} />
        </BarChart>
      </div>
      <Text as="p" type="supporting" color="secondary" textWrap="pretty">
        To dochody budżetu państwa. Udziały samorządów w PIT i CIT do niego nie trafiają, a od 2025 r. samorządy dostają
        znacznie większą część PIT. Dlatego spadek PIT w budżecie państwa nie oznacza, że podatnicy zapłacili mniej. Kwoty nie
        uwzględniają inflacji.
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
