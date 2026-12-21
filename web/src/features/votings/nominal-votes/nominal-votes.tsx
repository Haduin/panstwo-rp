import { Button } from '@astryxdesign/core/Button';
import { Selector } from '@astryxdesign/core/Selector';
import { Text } from '@astryxdesign/core/Text';
import { TextInput } from '@astryxdesign/core/TextInput';
import type { VoteDto } from '../../../api/generated';
import { Table } from '../../../shared/table/table';
import { isEmpty } from '../../../shared/type-guards/type-guards';
import { VOTE_COLUMNS, VOTES_PAGE_SIZE, voteRows } from '../../../shared/voting/voting.utils';
import { ALL, clubOptions, filterVotes, voteOptions } from './nominal-votes.utils';
import type { NominalVotesProps } from './nominal-votes.props';
import './nominal-votes.css';

/** Lista imienna z filtrami po klubie, głosie i nazwisku; filtry żyją w adresie strony. */
export function NominalVotes({ voting, search, onSearch }: NominalVotesProps) {
  const shown = filterVotes(voting.votes, search);
  const hasFilters = Boolean(search.club || search.vote || search.name);

  return (
    <div className="nominal-votes">
      <div className="nominal-filters">
        <Selector
          label="Klub"
          options={clubOptions(voting)}
          value={search.club ?? ALL}
          onChange={(value) => onSearch({ club: value === ALL ? undefined : value })}
        />
        <Selector
          label="Głos"
          options={voteOptions(voting)}
          value={search.vote ?? ALL}
          onChange={(value) => onSearch({ vote: value === ALL ? undefined : (value as VoteDto) })}
        />
        <TextInput
          type="search"
          label="Poseł"
          placeholder="np. Kowalski"
          value={search.name ?? ''}
          onChange={(value) => onSearch({ name: value })}
        />
      </div>
      <Text as="p" type="supporting" color="secondary" aria-live="polite">
        Pokazano {shown.length} z {voting.votes.length} posłów
      </Text>
      {isEmpty(shown) ? (
        <div className="nominal-empty">
          <Text as="p">Żaden poseł nie pasuje do tych filtrów.</Text>
          <Button label="Wyczyść filtry" onClick={() => onSearch({ club: undefined, vote: undefined, name: undefined })} />
        </div>
      ) : (
        <>
          <Table label="Głosy imienne" rows={voteRows({ ...voting, votes: shown })} columns={VOTE_COLUMNS} pageSize={VOTES_PAGE_SIZE} />
          {hasFilters && (
            <Button
              label="Wyczyść filtry"
              variant="secondary"
              onClick={() => onSearch({ club: undefined, vote: undefined, name: undefined })}
            />
          )}
        </>
      )}
    </div>
  );
}
