import { Text } from '@astryxdesign/core/Text';
import { formatDate } from '../laws.utils';
import { VoteCounts } from '../../../shared/vote-counts/vote-counts';
import { VoteBar } from '../../../shared/vote-bar/vote-bar';
import { VotingBreakdown } from '../voting-breakdown/voting-breakdown';
import { finalReading } from './final-voting.utils';
import { isNil } from '../../../shared/type-guards/type-guards';
import type { FinalVotingProps } from './final-voting.props';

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
      <VoteCounts voting={v} />
      {voting?.votingKey && <VotingBreakdown votingKey={voting.votingKey} />}
    </>
  );
}
