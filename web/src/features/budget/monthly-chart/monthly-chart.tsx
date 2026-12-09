import { CartesianGrid, Line, LineChart, ReferenceArea, Tooltip, XAxis, YAxis } from 'recharts';
import { Text } from '@astryxdesign/core/Text';
import { billions, MONTHS_SHORT, NO_PLAN } from '../budget.utils';
import { ChartLegend } from '../chart-legend/chart-legend';
import { MonthTooltip } from '../month-tooltip/month-tooltip';
import type { MonthlyChartProps } from './monthly-chart.props';
import { noPlanRange, SERIES, toPoint } from './monthly-chart.utils';
import './monthly-chart.css';

const Circle = ({ cx, cy }: { cx?: number; cy?: number }) => (
  <circle cx={cx} cy={cy} r={5} fill={SERIES.revenue.color} stroke="var(--color-background-body)" strokeWidth={2} />
);
const Square = ({ cx = 0, cy = 0 }: { cx?: number; cy?: number }) => (
  <rect x={cx - 5} y={cy - 5} width={10} height={10} fill={SERIES.expenditure.color} stroke="var(--color-background-body)" strokeWidth={2} />
);

// podpis linii planu przy ostatnim miesiącu: tożsamość serii nie tylko kolorem
const planLabel = (what: string, lastIndex: number) =>
  function PlanLabel({ x, y, index, value }: { x?: number | string; y?: number | string; index?: number; value?: unknown }) {
    if (index !== lastIndex || typeof value !== 'number') return null;
    return (
      <text x={Number(x)} y={Number(y) - 8} textAnchor="end" fontSize={14} fill="var(--color-text-primary)">
        plan {what} {billions(value * 1e9)}
      </text>
    );
  };

export function MonthlyChart({ months, latestMonth }: MonthlyChartProps) {
  const data = months.map(toPoint);
  const noPlan = noPlanRange(months);

  return (
    <>
      <Text as="p" color="secondary" textWrap="pretty">
        Suma od początku roku, mld zł. Linie przerywane to plan po zmianach. Najedź na wykres albo przejdź do niego klawiszem Tab i
        użyj strzałek, aby zobaczyć kwoty.
      </Text>
      <ChartLegend
        items={[
          {
            marker: (
              <svg width="14" height="14" aria-hidden="true">
                <circle cx="7" cy="7" r="5" fill={SERIES.revenue.color} />
              </svg>
            ),
            label: 'Dochody (wykonanie)',
          },
          {
            marker: (
              <svg width="14" height="14" aria-hidden="true">
                <rect x="2" y="2" width="10" height="10" fill={SERIES.expenditure.color} />
              </svg>
            ),
            label: 'Wydatki (wykonanie)',
          },
          {
            marker: (
              <svg width="28" height="14" aria-hidden="true">
                <line x1="0" y1="7" x2="28" y2="7" stroke="var(--color-text-primary)" strokeWidth="2" strokeDasharray="5 4" />
              </svg>
            ),
            label: 'plan po zmianach',
          },
          ...(latestMonth < 12
            ? [
                {
                  marker: (
                    <svg width="14" height="14" aria-hidden="true">
                      <rect width="14" height="14" fill="url(#budget-no-data)" stroke="var(--color-border)" />
                    </svg>
                  ),
                  label: 'miesiące bez danych',
                },
              ]
            : []),
        ]}
      />
      <div className="monthly-chart">
        <LineChart
          responsive
          style={{ width: '100%', height: '100%' }}
          data={data}
          margin={{ top: 24, right: 16, bottom: 0, left: 0 }}
          title="Wykonanie dochodów i wydatków narastająco na tle planu po zmianach"
        >
          <defs>
            <pattern id="budget-no-data" width="8" height="8" patternUnits="userSpaceOnUse" patternTransform="rotate(45)">
              <line x1="0" y1="0" x2="0" y2="8" stroke="var(--color-border)" strokeWidth="2" />
            </pattern>
          </defs>
          <CartesianGrid vertical={false} stroke="var(--color-border)" strokeOpacity={0.5} />
          <XAxis
            dataKey="month"
            type="number"
            domain={[1, 12]}
            ticks={[1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12]}
            tickFormatter={(m: number) => MONTHS_SHORT[m - 1]}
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
          {latestMonth < 12 && (
            <ReferenceArea
              x1={latestMonth + 0.5}
              x2={12}
              fill="url(#budget-no-data)"
              fillOpacity={1}
            />
          )}
          <Line dataKey="expenditurePlan" name="Wydatki: plan po zmianach" stroke={SERIES.expenditure.color} strokeWidth={2} strokeDasharray="6 5" label={planLabel('wydatków', data.length - 1)} dot={false} activeDot={false} isAnimationActive={false} />
          <Line dataKey="revenuePlan" name="Dochody: plan po zmianach" stroke={SERIES.revenue.color} strokeWidth={2} strokeDasharray="6 5" label={planLabel('dochodów', data.length - 1)} dot={false} activeDot={false} isAnimationActive={false} />
          <Line dataKey="expenditure" name="Wydatki" stroke={SERIES.expenditure.color} strokeWidth={2} dot={Square} activeDot={Square} isAnimationActive={false} />
          <Line dataKey="revenue" name="Dochody" stroke={SERIES.revenue.color} strokeWidth={2} dot={Circle} activeDot={Circle} isAnimationActive={false} />
          <Tooltip content={MonthTooltip} cursor={{ stroke: 'var(--color-text-secondary)', strokeWidth: 1 }} isAnimationActive={false} />
        </LineChart>
      </div>
      {noPlan && (
        <Text as="p" type="supporting" color="secondary" textWrap="pretty">
          {noPlan[0].toUpperCase() + noPlan.slice(1)}: {NO_PLAN}. Sprawozdania MF za te miesiące nie podają planu po zmianach,
          więc linia planu zaczyna się później.
        </Text>
      )}
    </>
  );
}
