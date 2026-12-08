import { Button } from '@astryxdesign/core/Button';
import { EmptyState } from '@astryxdesign/core/EmptyState';
import { Link } from '@astryxdesign/core/Link';
import { Pagination } from '@astryxdesign/core/Pagination';
import { RadioList, RadioListItem } from '@astryxdesign/core/RadioList';
import { Tab, TabList } from '@astryxdesign/core/TabList';
import { Text } from '@astryxdesign/core/Text';
import { TextInput } from '@astryxdesign/core/TextInput';
import type { ProjectStatusDto } from '../../../api/generated';
import { ErrorPanel } from '../../../shared/error-panel/error-panel';
import { Section } from '../../../shared/section/section';
import { PageIntro } from '../../../shared/page-intro/page-intro';
import { POC_YEAR } from '../../../shared/poc-year';
import { STATUS_LABEL } from '../laws.utils';
import { ListLoading } from '../list-loading/list-loading';
import { ProcessRow } from '../process-row/process-row';
import { isEmpty } from '../../../shared/type-guards/type-guards';
import { useListScreen } from './list-screen.hook';
import { PAGE_SIZE } from './list-screen.utils';
import './list-screen.css';

export function ListScreen() {
  const { search, kind, page, query, setQuery, list, go, hasFilters } = useListScreen();

  return (
    <>
      <PageIntro
        title={`Ustawy i projekty ustaw ${POC_YEAR}`}
        description="Co jest w toku w Sejmie, co podpisał Prezydent i od kiedy obowiązuje. Kliknij rekord, żeby zobaczyć przebieg prac, zmieniane ustawy i skutki dla budżetu."
      />

      <TabList
        role="tablist"
        aria-label="Rodzaj procesu"
        value={kind}
        onChange={(value) => go({ kind: value === 'law' ? 'law' : undefined, status: undefined })}
        hasDivider
        size="lg"
        className="kind-tabs"
      >
        <Tab value="project" label="Projekty ustaw" panelId="lista" />
        <Tab value="law" label="Ustawy" panelId="lista" />
      </TabList>

      <div className="list-layout" id="lista" role="tabpanel" aria-label={kind === 'law' ? 'Ustawy' : 'Projekty ustaw'}>
        <aside className="list-filters">
          <form
            role="search"
            className="title-search"
            onSubmit={(e) => {
              e.preventDefault();
              go({ q: query });
            }}
          >
            <TextInput
              type="search"
              label="Szukaj w tytułach"
              placeholder="np. akcyza"
              value={query}
              onChange={setQuery}
            />
            <Button type="submit" label="Szukaj" variant="primary" />
          </form>
          {kind === 'project' ? (
            <RadioList
              label="Status projektu"
              value={search.status ?? ''}
              onChange={(value) => go({ status: (value || undefined) as ProjectStatusDto })}
            >
              <RadioListItem value="" label="wszystkie" />
              {Object.entries(STATUS_LABEL).map(([value, label]) => (
                <RadioListItem key={value} value={value} label={label} />
              ))}
            </RadioList>
          ) : (
            <Text as="p" type="supporting" color="secondary">
              Ustawy podpisane przez Prezydenta. Ustawa nie ma statusu, ma daty uchwalenia i podpisu.
            </Text>
          )}
        </aside>

        {/* rekordy mają nagłówki h3, więc sekcja potrzebuje h2 dla czytników ekranu */}
        <Section id="wyniki" title="Wyniki" isTitleHidden isBusy={list.isFetching} className="list-results">
          {list.isPending ? (
            <ListLoading />
          ) : list.isError ? (
            <ErrorPanel
              title="Błąd pobierania"
              headingLevel={2}
              action={<Button label="Spróbuj ponownie" variant="primary" onClick={() => list.refetch()} />}
            >
              Nie udało się wczytać listy. Spróbuj ponownie za chwilę.
            </ErrorPanel>
          ) : isEmpty(list.data.items) ? (
            <EmptyState
              headingLevel={2}
              title="Brak wyników"
              description={
                search.q
                  ? `Nie znaleźliśmy rekordów dla „${search.q}”${search.status ? ` ze statusem ${STATUS_LABEL[search.status]}` : ''}. Sprawdź pisownię albo wyczyść filtry.`
                  : 'Nie ma rekordów spełniających te warunki.'
              }
              actions={
                hasFilters && <Button label="Wyczyść filtry" onClick={() => go({ status: undefined, q: undefined })} />
              }
            />
          ) : (
            <>
              <Text as="p" type="supporting" color="secondary" aria-live="polite">
                Wyniki {(page - 1) * PAGE_SIZE + 1}–{(page - 1) * PAGE_SIZE + list.data.items.length} z{' '}
                {list.data.total} · sortowanie: ostatnia zmiana
              </Text>
              <ol className="records">
                {list.data.items.map((p) => (
                  <ProcessRow key={`${p.term}-${p.number}`} process={p} />
                ))}
              </ol>
              {list.data.total > PAGE_SIZE && (
                <Pagination
                  page={page}
                  totalItems={list.data.total}
                  pageSize={PAGE_SIZE}
                  label="Strony wyników"
                  onChange={(next) => go({ ...search, page: next })}
                />
              )}
              <Text as="p" type="supporting" color="secondary" className="list-source">
                Źródło:{' '}
                <Link href="https://api.sejm.gov.pl/sejm/term10/processes">API Sejmu, procesy legislacyjne</Link>
              </Text>
            </>
          )}
        </Section>
      </div>
    </>
  );
}
