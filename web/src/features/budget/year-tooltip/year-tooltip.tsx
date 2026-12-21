import { Text } from '@astryxdesign/core/Text';
import { billions } from '../budget.utils';
import { inflationPercent, planNote, quarterRange, resultInWords, signedPercent, yearLabel, type YearPoint } from '../history-chart/history-chart.utils';
import type { YearTooltipProps } from './year-tooltip.props';
// wspólny wygląd dymka wykresów budżetu (.chart-tooltip)
import '../month-tooltip/month-tooltip.css';

export function YearTooltip({ active, payload }: YearTooltipProps) {
  const point = payload?.[0]?.payload as YearPoint | undefined;
  if (!active || !point) return null;
  return (
    <div className="chart-tooltip">
      <Text weight="bold">{point.label ?? yearLabel(point)}</Text>
      <ul>
        <li>
          <strong>Dochody:</strong> {billions(point.revenue * 1e9)} mld zł{planNote(point.revenuePlan, billions)}
        </li>
        <li>
          <strong>Wydatki:</strong> {billions(point.expenditure * 1e9)} mld zł{planNote(point.expenditurePlan, billions)}
        </li>
        <li>
          <strong>{point.deficit > 0 ? 'Nadwyżka' : 'Deficyt'}:</strong> {billions(Math.abs(point.deficit) * 1e9)} mld zł
          {planNote(point.deficitPlan, resultInWords)}
        </li>
        {point.real && (
          <li>
            <strong>W cenach {point.real.base} r.:</strong> dochody {billions(point.real.revenue * 1e9)}, wydatki{' '}
            {billions(point.real.expenditure * 1e9)} mld zł
          </li>
        )}
        {point.inflation && (
          <li>
            <strong>Inflacja (CPI{point.inflation.quarters ? `, średnio ${quarterRange(point.inflation.quarters)} kw.` : ''}):</strong>{' '}
            {inflationPercent(point.inflation.index)}
          </li>
        )}
        {point.realChange && (
          <li>
            <strong>Realnie rok do roku:</strong> dochody {signedPercent(point.realChange.revenue)}, wydatki{' '}
            {signedPercent(point.realChange.expenditure)}
          </li>
        )}
      </ul>
    </div>
  );
}
