import { Button } from '@astryxdesign/core/Button';
import { Collapsible } from '@astryxdesign/core/Collapsible';
import { Heading } from '@astryxdesign/core/Heading';
import { Text } from '@astryxdesign/core/Text';
import { SourceInfo } from '../../../shared/source-info/source-info';
import { Table } from '../../../shared/table/table';
import { useVoting } from '../../../shared/voting/voting.hook';
import { CLUB_COLUMNS, clubRows, VOTE_COLUMNS, VOTES_PAGE_SIZE, voteRows, votingApiUrl, votingPath } from '../../../shared/voting/voting.utils';
import { Link } from '@astryxdesign/core/Link';
import type { VotingBreakdownProps } from './voting-breakdown.props';
import './voting-breakdown.css';

/** Wynik głosowania według klubów i rozwijana lista imienna. */
export function VotingBreakdown({ votingKey }: VotingBreakdownProps) {
  const voting = useVoting(votingKey);
  const source = (
    <SourceInfo
      dataset="votings"
      trigger="Źródło głosów imiennych"
      links={[
        {
          label: `API Sejmu, posiedzenie ${votingKey.sitting}, głosowanie ${votingKey.number}`,
          href: votingApiUrl(votingKey.sitting, votingKey.number),
        },
      ]}
    />
  );

  if (voting.isPending) {
    return (
      <Text as="p" color="secondary" className="voting-breakdown">
        Wczytuję głosy według klubów…
      </Text>
    );
  }
  if (voting.isError) {
    return (
      <div className="voting-breakdown" role="alert">
        <Text as="p">Nie udało się wczytać głosów według klubów.</Text>
        <Button label="Spróbuj ponownie" variant="secondary" onClick={() => voting.refetch()} />
      </div>
    );
  }
  if (voting.data === null) {
    return (
      <Text as="p" color="secondary" className="voting-breakdown">
        Głosów imiennych z tego głosowania jeszcze nie pobraliśmy.
      </Text>
    );
  }
  const data = voting.data;
  return (
    <div className="voting-breakdown">
      <Heading level={3}>Według klubów</Heading>
      <Text as="p" color="secondary">
        Klub posła w dniu głosowania.
      </Text>
      <Table label="Głosy według klubów" rows={clubRows(data)} columns={CLUB_COLUMNS} stickyFirstColumn />
      <Collapsible trigger={`Głosy imienne (${data.votes.length} posłów)`} defaultIsOpen={false}>
        <Table label="Głosy imienne" rows={voteRows(data)} columns={VOTE_COLUMNS} pageSize={VOTES_PAGE_SIZE} />
      </Collapsible>
      <Link href={votingPath(votingKey.sitting, votingKey.number)}>
        Szczegóły głosowania: układ sali, głosy inne niż większość klubu, filtry
      </Link>
      {source}
    </div>
  );
}
