import type { VotingDto } from '../../../api/generated';

export interface VoteBarProps {
  voting: VotingDto;
  /** 'sm' w przebiegu prac, 'lg' w głosowaniu nad całością */
  size: 'sm' | 'lg';
}
