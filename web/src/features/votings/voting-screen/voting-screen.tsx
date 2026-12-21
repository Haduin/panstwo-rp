import { BreadcrumbItem, Breadcrumbs } from '@astryxdesign/core/Breadcrumbs';
import { Button } from '@astryxdesign/core/Button';
import { Link } from '@astryxdesign/core/Link';
import { Skeleton } from '@astryxdesign/core/Skeleton';
import { Text } from '@astryxdesign/core/Text';
import { CrumbLink } from '../../../shared/crumb-link/crumb-link';
import { useDocumentTitle } from '../../../shared/document-title/document-title.hook';
import { ErrorPanel } from '../../../shared/error-panel/error-panel';
import { VotingRecord } from '../voting-record/voting-record';
import { votingHeading } from '../votings.utils';
import { useVotingScreen } from './voting-screen.hook';
import './voting-screen.css';

export function VotingScreen() {
  const { params, voting, search, setSearch } = useVotingScreen();
  const name = `głosowanie ${params.number}, posiedzenie ${params.sitting}`;
  useDocumentTitle(voting.data ? `${votingHeading(voting.data)} · ${name}` : `Głosowanie ${params.number}, posiedzenie ${params.sitting}`);

  return (
    <>
      <Breadcrumbs label="Okruszki" separator="›">
        <BreadcrumbItem href="/glosowania" as={CrumbLink}>
          Głosowania
        </BreadcrumbItem>
        <BreadcrumbItem isCurrent>{name}</BreadcrumbItem>
      </Breadcrumbs>
      {voting.isPending ? (
        <div className="voting-intro" role="status">
          <Text color="secondary">Wczytywanie: {name}…</Text>
          <Skeleton width="60%" height={40} />
          <Skeleton width="100%" height={36} />
          <Skeleton width="45rem" height={240} />
        </div>
      ) : voting.isError ? (
        <ErrorPanel
          title="Błąd pobierania"
          headingLevel={1}
          className="voting-intro"
          action={<Button label="Spróbuj ponownie" variant="primary" onClick={() => voting.refetch()} />}
        >
          Nie udało się wczytać głosowania. Spróbuj ponownie za chwilę.
        </ErrorPanel>
      ) : voting.data === null ? (
        <ErrorPanel
          title={`Nie ma głosowania ${params.number} z posiedzenia ${params.sitting}`}
          headingLevel={1}
          className="voting-intro"
          action={<Link href="/glosowania">Wróć do listy głosowań</Link>}
        >
          Tego głosowania nie pobraliśmy albo nie ma go w tej kadencji Sejmu. Sprawdź numery albo wróć do listy.
        </ErrorPanel>
      ) : (
        <VotingRecord voting={voting.data} search={search} onSearch={setSearch} />
      )}
    </>
  );
}
