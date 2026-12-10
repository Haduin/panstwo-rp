import { Heading } from '@astryxdesign/core/Heading';
import { Link } from '@astryxdesign/core/Link';
import {
  MetadataList,
  MetadataListItem,
} from '@astryxdesign/core/MetadataList';
import { Text } from '@astryxdesign/core/Text';
import { Section } from '../../../shared/section/section';
import { SourceInfo } from '../../../shared/source-info/source-info';
import { Table } from '../../../shared/table/table';
import { isEmpty, isNotEmpty } from '../../../shared/type-guards/type-guards';
import { VoteBar } from '../../../shared/vote-bar/vote-bar';
import { VoteCounts } from '../../../shared/vote-counts/vote-counts';
import {
  CLUB_COLUMNS,
  clubRows,
  ON_LIST_CLUB_COLUMNS,
  votingApiUrl,
} from '../../../shared/voting/voting.utils';
import { Hemicycle } from '../hemicycle/hemicycle';
import { NominalVotes } from '../nominal-votes/nominal-votes';
import { KIND_LABEL, votingHeading } from '../votings.utils';
import {
  majorityText,
  meta,
  OFF_CLUB_COLUMNS,
  offClubRows,
  OPTION_COLUMNS,
  optionRows,
  votingPdfUrl,
} from './voting-record.utils';
import type { VotingRecordProps } from './voting-record.props';
import './voting-record.css';

export function VotingRecord({ voting, search, onSearch }: VotingRecordProps) {
  const onList = voting.kind === 'on_list';
  const majority = majorityText(voting);

  return (
    <>
      <header className="voting-intro">
        <Text as="p" color="secondary">
          {meta(voting)}
        </Text>
        <Heading level={1} textWrap="balance">
          {votingHeading(voting)}
        </Heading>
        <Text as="p">{voting.title}</Text>
        <MetadataList>
          <MetadataListItem label="Rodzaj">
            {KIND_LABEL[voting.kind]}
          </MetadataListItem>
          {majority && (
            <MetadataListItem label="Wymagana większość">
              {majority}
            </MetadataListItem>
          )}
          <MetadataListItem label="Głosowało">
            {voting.totalVoted} posłów
          </MetadataListItem>
          <MetadataListItem label="Nie głosowało">
            {voting.notParticipating} posłów
          </MetadataListItem>
        </MetadataList>
        {isNotEmpty(voting.processes) ? (
          <ul className="voting-processes" aria-label="Procesy legislacyjne">
            {voting.processes.map((p) => (
              <li key={p.number}>
                Głosowanie ustawowe, druk {p.number}:{' '}
                <Link href={`/ustawy/${p.number}`}>{p.title}</Link>
              </li>
            ))}
          </ul>
        ) : (
          <Text as="p" color="secondary">
            Nie należy do etapu procesu legislacyjnego ustawy.
          </Text>
        )}
      </header>

      <div className="voting-sections">
        <Section id="wynik" title="Wynik">
          {onList ? (
            <Table
              label="Głosy według opcji"
              rows={optionRows(voting)}
              columns={OPTION_COLUMNS}
            />
          ) : (
            <>
              <VoteBar voting={voting.result} size="lg" />
              <VoteCounts voting={voting.result} />
            </>
          )}
        </Section>

        <Section id="sala" title="Układ sali">
          <Hemicycle voting={voting} />
        </Section>

        <Section id="kluby" title="Według klubów">
          <Text as="p" color="secondary">
            Klub posła w dniu głosowania.
          </Text>
          <Table
            label="Głosy według klubów"
            rows={clubRows(voting)}
            columns={onList ? ON_LIST_CLUB_COLUMNS : CLUB_COLUMNS}
            stickyFirstColumn
          />
        </Section>

        <Section id="inaczej" title="Inaczej niż większość klubu">
          <Text as="p" color="secondary">
            Posłowie, których głos różni się od głosu oddanego przez większość
            obecnych członków ich klubu. Pomijamy kluby z remisem i z mniej niż
            trzema obecnymi oraz posłów niezrzeszonych.
          </Text>
          {onList ? (
            <Text as="p">Nie dotyczy głosowania na liście.</Text>
          ) : isEmpty(voting.offClub) ? (
            <Text as="p">
              Wszyscy obecni posłowie głosowali tak jak większość swojego klubu.
            </Text>
          ) : (
            <Table
              label="Głosy inne niż większość klubu"
              rows={offClubRows(voting)}
              columns={OFF_CLUB_COLUMNS}
            />
          )}
        </Section>

        <Section id="imienne" title="Głosy imienne">
          <NominalVotes voting={voting} search={search} onSearch={onSearch} />
        </Section>
      </div>

      <SourceInfo
        dataset="votings"
        links={[
          {
            label: `API Sejmu, posiedzenie ${voting.sitting}, głosowanie ${voting.number}`,
            href: votingApiUrl(voting.sitting, voting.number),
          },
          {
            label: 'Wyniki głosowania w PDF (Sejm)',
            href: votingPdfUrl(voting),
          },
        ]}
      />
    </>
  );
}
