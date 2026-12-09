import { useId } from 'react';
import { Heading } from '@astryxdesign/core/Heading';
import { ProgressBar } from '@astryxdesign/core/ProgressBar';
import { Text } from '@astryxdesign/core/Text';
import { billions, hasPlan, NO_PLAN } from '../budget.utils';
import { isNotNil } from '../../../shared/type-guards/type-guards';
import type { BudgetTileProps } from './budget-tile.props';
import './budget-tile.css';

export function BudgetTile({ label, amounts, until }: BudgetTileProps) {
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
      {isNotNil(percent) && (
        <ProgressBar value={Math.min(percent, 100)} label={`${label}: ${percent}% planu po zmianach`} isLabelHidden />
      )}
      <Text as="p" weight="semibold">
        {isNotNil(percent) ? `${percent}% planu · ` : ''}
        {until}
      </Text>
    </div>
  );
}
