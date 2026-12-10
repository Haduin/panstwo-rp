import type { VoteCountsProps } from './vote-counts.props';
import './vote-counts.css';

/** Liczby głosów za, przeciw i wstrzymujących się z kluczem jak w pasku głosów. */
export function VoteCounts({ voting }: VoteCountsProps) {
  return (
    <dl className="vote-counts">
      <div>
        <dt>
          <span className="vote-key" data-vote="yes" aria-hidden="true" /> za
        </dt>
        <dd>{voting.yes}</dd>
      </div>
      <div>
        <dt>
          <span className="vote-key" data-vote="no" aria-hidden="true" /> przeciw
        </dt>
        <dd>{voting.no}</dd>
      </div>
      <div>
        <dt>
          <span className="vote-key" data-vote="abstain" aria-hidden="true" /> wstrzymało się
        </dt>
        <dd>{voting.abstain}</dd>
      </div>
    </dl>
  );
}
