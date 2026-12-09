import { Text } from '@astryxdesign/core/Text';
import { billions, MONTHS, NO_PLAN } from '../budget.utils';
import { SERIES, type Point } from '../monthly-chart/monthly-chart.utils';
import { isNil } from '../../../shared/type-guards/type-guards';
import type { MonthTooltipProps } from './month-tooltip.props';
import './month-tooltip.css';

export function MonthTooltip({ active, payload }: MonthTooltipProps) {
  const point = payload?.[0]?.payload as Point | undefined;
  if (!active || !point) return null;
  const row = (key: 'revenue' | 'expenditure', planKey: 'revenuePlan' | 'expenditurePlan') => {
    const planned = point[planKey];
    return (
      <li>
        <strong>{SERIES[key].name}:</strong> {billions(point[key] * 1e9)} mld zł
        <br />
        plan po zmianach: {isNil(planned) ? NO_PLAN : `${billions(planned * 1e9)} mld zł`}
      </li>
    );
  };
  return (
    <div className="chart-tooltip">
      <Text weight="bold">{MONTHS[point.month - 1]}, narastająco</Text>
      <ul>
        {row('revenue', 'revenuePlan')}
        {row('expenditure', 'expenditurePlan')}
      </ul>
    </div>
  );
}
