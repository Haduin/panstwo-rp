import { Heading } from '@astryxdesign/core/Heading';
import { Link } from '@astryxdesign/core/Link';
import { Text } from '@astryxdesign/core/Text';
import { PROPOSER_LABEL, STATUS_LABEL } from '../laws.utils';
import { dates, LAW_LABEL, STEP_MARK, STEP_NAMES, STEPS } from './process-row.utils';
import type { ProcessRowProps } from './process-row.props';
import './process-row.css';

export function ProcessRow({ process }: ProcessRowProps) {
  return (
    <li className="record">
      <p className="record-meta">
        <strong>druk {process.number}</strong>
        <span>{PROPOSER_LABEL[process.proposer]}</span>
        <span>{dates(process)}</span>
      </p>
      <Heading level={3}>
        <Link href={`/ustawy/${process.number}`}>{process.title}</Link>
      </Heading>
      {process.status && (
        <div className="record-status">
          <span className="steps" aria-hidden="true">
            {STEPS[process.status].map((step, i) => (
              <span key={STEP_NAMES[i]} className="step" data-step={step}>
                {STEP_MARK[step]} {STEP_NAMES[i]}
              </span>
            ))}
          </span>
          <Text type="supporting">
            Status: <strong>{STATUS_LABEL[process.status]}</strong>
          </Text>
        </div>
      )}
      {process.lawLabel && (
        <p className="law-label" data-label={process.lawLabel}>
          {LAW_LABEL[process.lawLabel]}
        </p>
      )}
    </li>
  );
}
