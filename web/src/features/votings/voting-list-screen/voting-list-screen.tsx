import { Button } from '@astryxdesign/core/Button';
import { CheckboxInput } from '@astryxdesign/core/CheckboxInput';
import { EmptyState } from '@astryxdesign/core/EmptyState';
import { Heading } from '@astryxdesign/core/Heading';
import { Pagination } from '@astryxdesign/core/Pagination';
import { Selector } from '@astryxdesign/core/Selector';
import { Text } from '@astryxdesign/core/Text';
import { TextInput } from '@astryxdesign/core/TextInput';
import { ErrorPanel } from '../../../shared/error-panel/error-panel';
import { PageIntro } from '../../../shared/page-intro/page-intro';
import { TERM } from '../../../shared/poc-term';
import { Section } from '../../../shared/section/section';
import { SourceInfo } from '../../../shared/source-info/source-info';
import { isEmpty } from '../../../shared/type-guards/type-guards';
import { VotingRow } from '../voting-row/voting-row';
import { useVotingListScreen } from './voting-list-screen.hook';
import { groupByDay, PAGE_SIZE, votingsApiUrl } from './voting-list-screen.utils';
import './voting-list-screen.css';

const ALL = '*';

export function VotingListScreen() {
  const { search, page, query, setQuery, list, go, hasFilters } = useVotingListScreen();

  return (
    <>
      <PageIntro
        title={`Głosowania Sejmu ${TERM}. kadencji`}
        description="Każde głosowanie posiedzeń Sejmu: ustawowe i pozostałe (wybory, uchwały, wnioski). Kliknij głosowanie, żeby zobaczyć, jak głosowały kluby i posłowie."
      />

      <div className="votings-layout">
        <aside className="votings-filters" aria-label="Filtry">
          <form
            role="search"
            className="votings-search"
            onSubmit={(e) => {
              e.preventDefault();
              go({ q: query });
            }}
          >
            <TextInput type="search" label="Szukaj w temacie i tytule" placeholder="np. akcyza" value={query} onChange={setQuery} />
            <Button type="submit" label="Szukaj" variant="primary" />
          </form>
          <Selector
            label="Posiedzenie"
            options={[
              { value: ALL, label: 'wszystkie posiedzenia' },
              ...(list.data?.sittings ?? []).map((s) => ({ value: String(s), label: `posiedzenie ${s}` })),
            ]}
            value={search.sitting ? String(search.sitting) : ALL}
            onChange={(value) => go({ sitting: value === ALL ? undefined : Number(value) })}
          />
          <CheckboxInput
            label="Tylko głosowania ustawowe"
            description="Należą do etapu procesu legislacyjnego ustawy."
            value={search.legislative ?? false}
            onChange={(checked) => go({ legislative: checked || undefined })}
          />
        </aside>

        <Section id="wyniki" title="Wyniki" isTitleHidden isBusy={list.isFetching} className="votings-results">
          {list.isPending ? (
            <Text as="p" color="secondary" role="status">
              Wczytuję głosowania…
            </Text>
          ) : list.isError ? (
            <ErrorPanel
              title="Błąd pobierania"
              headingLevel={2}
              action={<Button label="Spróbuj ponownie" variant="primary" onClick={() => list.refetch()} />}
            >
              Nie udało się wczytać głosowań. Spróbuj ponownie za chwilę.
            </ErrorPanel>
          ) : isEmpty(list.data.items) ? (
            <EmptyState
              headingLevel={2}
              title="Brak wyników"
              description={
                hasFilters
                  ? 'Nie ma głosowań spełniających te warunki. Sprawdź pisownię albo wyczyść filtry.'
                  : 'Nie pobraliśmy jeszcze żadnych głosowań tej kadencji.'
              }
              actions={
                hasFilters && (
                  <Button label="Wyczyść filtry" onClick={() => go({ sitting: undefined, legislative: undefined, q: undefined })} />
                )
              }
            />
          ) : (
            <>
              <Text as="p" type="supporting" color="secondary" aria-live="polite">
                Wyniki {(page - 1) * PAGE_SIZE + 1}–{(page - 1) * PAGE_SIZE + list.data.items.length} z {list.data.total} ·
                od najnowszych
              </Text>
              {groupByDay(list.data.items).map((day) => (
                <div key={day.key} className="votings-day">
                  <Heading level={3}>{day.heading}</Heading>
                  <ol className="votings-list">
                    {day.items.map((v) => (
                      <VotingRow key={`${v.sitting}-${v.number}`} voting={v} />
                    ))}
                  </ol>
                </div>
              ))}
              {list.data.total > PAGE_SIZE && (
                <Pagination
                  page={page}
                  totalItems={list.data.total}
                  pageSize={PAGE_SIZE}
                  label="Strony wyników"
                  onChange={(next) => go({ ...search, page: next })}
                />
              )}
              <SourceInfo dataset="votings" links={[{ label: `API Sejmu, głosowania kadencji ${TERM}`, href: votingsApiUrl }]} />
            </>
          )}
        </Section>
      </div>
    </>
  );
}
