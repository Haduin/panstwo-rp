import type { VotingDetail } from '../../../api/generated';
import type { VotingSearch } from '../voting-screen/voting-screen.utils';

export interface NominalVotesProps {
  voting: VotingDetail;
  /** filtry z adresu: klub, głos, fragment nazwiska */
  search: VotingSearch;
  onSearch: (next: VotingSearch) => void;
}
