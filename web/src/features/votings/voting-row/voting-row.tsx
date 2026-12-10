import { Link } from '@astryxdesign/core/Link';
import { Text } from '@astryxdesign/core/Text';
import { VisuallyHidden } from '@astryxdesign/core/VisuallyHidden';
import { VoteBar } from '../../../shared/vote-bar/vote-bar';
import { votingPath } from '../../../shared/voting/voting.utils';
import { formatTime, votingHeading } from '../votings.utils';
import type { VotingRowProps } from './voting-row.props';
import './voting-row.css';

export function VotingRow({ voting: v }: VotingRowProps) {
  const onList = v.kind === 'on_list';
  return (
    <li className="voting-row">
      <p className="voting-row-meta">
        <strong>nr {v.number}</strong>
        <span>{formatTime(v.votedAt)}</span>
        {v.legislative && <span className="voting-row-tag">ustawowe</span>}
      </p>
      <Link href={votingPath(v.sitting, v.number)} className="voting-row-link">
        {votingHeading(v)}
        {/* nagłówki się powtarzają („Poprawka 3”), więc numer odróżnia linki na liście linków czytnika */}
        <VisuallyHidden>
          , głosowanie nr {v.number}, posiedzenie {v.sitting}
        </VisuallyHidden>
      </Link>
      <Text as="p" type="supporting" color="secondary" className="voting-row-title">
        {v.title}
      </Text>
      {onList ? (
        <Text as="p" type="supporting">
          Głosowanie na liście (wybór spośród kandydatów)
        </Text>
      ) : (
        <div className="voting-row-result">
          <VoteBar voting={v.result} size="sm" />
          <Text type="supporting">
            za {v.result.yes} · przeciw {v.result.no} · wstrzymało się {v.result.abstain}
          </Text>
        </div>
      )}
    </li>
  );
}
