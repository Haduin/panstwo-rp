import { useId } from 'react';
import { Bar, BarChart, CartesianGrid, Cell, Tooltip, XAxis, YAxis } from 'recharts';
import { ChartLegend } from '../chart-legend/chart-legend';
import { SERIES } from '../monthly-chart/monthly-chart.utils';
import { YearTooltip } from '../year-tooltip/year-tooltip';
import type { YearPoint } from '../history-chart/history-chart.utils';
import type { YearBarsProps } from './year-bars.props';
import './year-bars.css';

// wydatki kreskowane: serie rozróżnia kształt wypełnienia, nie sam kolor (propozycja A)
const fill = (key: 'revenue' | 'expenditure', hatch: string) => (key === 'expenditure' ? `url(#${hatch})` : SERIES.revenue.color);

const swatch = (key: 'revenue' | 'expenditure' | 'partial', hatch: string) => (
  <svg width="14" height="14" aria-hidden="true">
    <rect
      x="1"
      y="1"
      width="12"
      height="12"
      fill={key === 'partial' ? 'var(--color-text-secondary)' : fill(key, hatch)}
      fillOpacity={key === 'partial' ? 0.4 : 1}
      stroke={key === 'partial' ? 'var(--color-text-secondary)' : SERIES[key].color}
      strokeWidth="2"
    />
  </svg>
);

/** Dochody i wydatki rok po roku jako słupki z legendą; rok w toku półprzezroczysty. */
export function YearBars({ points, title, tick, real = false }: YearBarsProps) {
  const hasPartial = points.some((p) => p.partial);
  // kilka wykresów na stronie: każdy ma własny wzór; useId daje znaki spoza nazwy CSS, a id trafia do url(#…)
  const hatch = `hatch-${useId().replace(/[^\w-]/g, '')}`;

  return (
    <>
      <ChartLegend
        items={[
          { marker: swatch('revenue', hatch), label: 'Dochody' },
          { marker: swatch('expenditure', hatch), label: 'Wydatki' },
          ...(hasPartial ? [{ marker: swatch('partial', hatch), label: 'rok w toku (dane częściowe)' }] : []),
        ]}
      />
      <div className="year-bars">
        <BarChart
          responsive
          style={{ width: '100%', height: '100%' }}
          data={points}
          margin={{ top: 8, right: 16, bottom: 0, left: 0 }}
          title={title}
        >
          <defs>
            <pattern id={hatch} width="6" height="6" patternUnits="userSpaceOnUse" patternTransform="rotate(45)">
              <rect width="6" height="6" fill={SERIES.expenditure.color} />
              <line x1="0" y1="0" x2="0" y2="6" stroke="var(--color-background-body)" strokeWidth="2" />
            </pattern>
          </defs>
          <CartesianGrid vertical={false} stroke="var(--color-border)" strokeOpacity={0.5} />
          <XAxis
            dataKey="year"
            tickFormatter={tick}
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
            <Bar key={key} dataKey={real ? (p: YearPoint) => p.real?.[key] : key} name={SERIES[key].name} fill={fill(key, hatch)} isAnimationActive={false}>
              {points.map((p) => (
                <Cell key={p.year} fillOpacity={p.partial ? 0.4 : 1} stroke={SERIES[key].color} strokeWidth={p.partial ? 2 : 0} />
              ))}
            </Bar>
          ))}
          <Tooltip content={YearTooltip} cursor={{ fill: 'var(--color-border)', fillOpacity: 0.3 }} isAnimationActive={false} />
        </BarChart>
      </div>
    </>
  );
}
