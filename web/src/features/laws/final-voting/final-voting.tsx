import { Text } from '@astryxdesign/core/Text';
import { formatDate } from '../laws.utils';
import { VoteBar } from '../vote-bar/vote-bar';
import { VotingBreakdown } from '../voting-breakdown/voting-breakdown';
import { finalReading } from './final-voting.utils';
import { isNil } from '../../../shared/type-guards/type-guards';
import type { FinalVotingProps } from './final-voting.props';
import './final-voting.css';

export function FinalVoting({ detail }: FinalVotingProps) {
  const v = detail.finalVoting;
  if (isNil(v)) {
    return <Text as="p">Sejm nie głosował jeszcze nad całością projektu.</Text>;
  }
  const { reading, voting } = finalReading(detail);
  return (
    <>
      <Text as="p" color="secondary">
        III czytanie{reading?.date ? `, ${formatDate(reading.date)}` : ''} · głosowało {v.yes + v.no + v.abstain} posłów
      </Text>
      <VoteBar voting={v} size="lg" />
      <dl className="vote-counts">
        <div>
          <dt>
            <span className="vote-key" data-vote="yes" aria-hidden="true" /> za
          </dt>
          <dd>{v.yes}</dd>
        </div>
        <div>
          <dt>
            <span className="vote-key" data-vote="no" aria-hidden="true" /> przeciw
          </dt>
          <dd>{v.no}</dd>
        </div>
        <div>
          <dt>
            <span className="vote-key" data-vote="abstain" aria-hidden="true" /> wstrzymało się
          </dt>
          <dd>{v.abstain}</dd>
        </div>
      </dl>
      {voting?.votingKey && <VotingBreakdown votingKey={voting.votingKey} />}
    </>
  );
}
