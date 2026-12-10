import { BreadcrumbItem, Breadcrumbs } from '@astryxdesign/core/Breadcrumbs';
import { Button } from '@astryxdesign/core/Button';
import { Link } from '@astryxdesign/core/Link';
import { Skeleton } from '@astryxdesign/core/Skeleton';
import { Text } from '@astryxdesign/core/Text';
import { useDocumentTitle } from '../../../shared/document-title/document-title.hook';
import { ErrorPanel } from '../../../shared/error-panel/error-panel';
import { CrumbLink } from '../../../shared/crumb-link/crumb-link';
import { ProcessRecord } from '../process-record/process-record';
import { TERM } from '../laws.utils';
import { useDetailScreen } from './detail-screen.hook';
import './detail-screen.css';

export function DetailScreen() {
  const { printNumber, detail, notFound } = useDetailScreen();
  useDocumentTitle(notFound ? `Nie ma druku ${printNumber}` : `Druk ${printNumber} · Ustawy`);

  return (
    <>
      <Breadcrumbs label="Okruszki" separator="›">
        <BreadcrumbItem href="/" as={CrumbLink}>
          Ustawy
        </BreadcrumbItem>
        <BreadcrumbItem isCurrent>druk {printNumber}</BreadcrumbItem>
      </Breadcrumbs>
      {detail.isPending ? (
        <div className="detail-intro" role="status">
          <Text color="secondary">Wczytywanie druku {printNumber}…</Text>
          <Skeleton width="70%" height={40} />
          <Skeleton width="40%" height={24} />
          <Skeleton width="55%" height={120} />
        </div>
      ) : detail.isError ? (
        <ErrorPanel
          title={notFound ? `Nie ma druku ${printNumber}` : 'Błąd pobierania'}
          headingLevel={1}
          className="detail-intro"
          action={
            notFound ? (
              <Link href="/">Wróć do listy ustaw</Link>
            ) : (
              <Button label="Spróbuj ponownie" variant="primary" onClick={() => detail.refetch()} />
            )
          }
        >
          {notFound
            ? `Nie znaleźliśmy tego druku wśród procesów ${TERM}. kadencji Sejmu. Sprawdź numer albo wróć do listy.`
            : 'Nie udało się wczytać szczegółów druku. Spróbuj ponownie za chwilę.'}
        </ErrorPanel>
      ) : (
        <ProcessRecord detail={detail.data} />
      )}
    </>
  );
}
