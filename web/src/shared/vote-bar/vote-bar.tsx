import type { VoteBarProps } from './vote-bar.props';
import './vote-bar.css';

export function VoteBar({ voting, size }: VoteBarProps) {
  const total = voting.yes + voting.no + voting.abstain || 1;
  return (
    <span className="vote-bar" data-size={size} aria-hidden="true">
      <span data-vote="yes" style={{ flexGrow: voting.yes / total }} />
      <span data-vote="no" style={{ flexGrow: voting.no / total }} />
      <span data-vote="abstain" style={{ flexGrow: voting.abstain / total }} />
    </span>
  );
}
