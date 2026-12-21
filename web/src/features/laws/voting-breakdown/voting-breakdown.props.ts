import type { VotingKeyDto } from '../../../api/generated';

export interface VotingBreakdownProps {
  /** posiedzenie i numer głosowania w kadencji rekordu */
  votingKey: VotingKeyDto;
}
