import { Text } from '@astryxdesign/core/Text';
import { Section } from '../../../shared/section/section';
import { billions, hasPlan, millions, NO_PLAN, plan, SOURCE } from '../budget.utils';
import { ChartLegend } from '../chart-legend/chart-legend';
import { DataTable } from '../data-table/data-table';
import type { BreakdownProps } from './breakdown.props';
import './breakdown.css';

export function Breakdown(props: BreakdownProps) {
  const { id, title, note, lines, tableLines = lines, tableLabel, withCode, nameHeader = withCode ? 'Nazwa' : 'Źródło' } = props;
  const max = Math.max(...lines.map((l) => Math.max(l.amounts.planAfterChanges, l.amounts.executed)));
  const width = (zl: number) => `${(Math.max(zl, 0) / max) * 100}%`;

  return (
    <Section id={id} title={title}>
      <Text as="p" color="secondary">
        {note}
      </Text>
      <ChartLegend
        items={[
          { marker: <span className="swatch swatch--executed" aria-hidden="true" />, label: 'wykonanie' },
          { marker: <span className="swatch swatch--plan" aria-hidden="true" />, label: 'plan po zmianach' },
        ]}
      />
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
          { key: 'name', header: nameHeader, width: { type: 'proportional', value: 3 } },
          { key: 'executed', header: 'Wykonanie', align: 'end' },
          { key: 'plan', header: 'Plan po zmianach', align: 'end' },
        ]}
      />
      <Text as="p" type="supporting" color="secondary">
        {SOURCE}
      </Text>
    </Section>
  );
}
