import type { VotingDetail } from '../../../api/generated';
import type { VotingSearch } from '../voting-screen/voting-screen.utils';

export interface VotingRecordProps {
  voting: VotingDetail;
  /** filtry listy imiennej z adresu */
  search: VotingSearch;
  onSearch: (next: VotingSearch) => void;
}
