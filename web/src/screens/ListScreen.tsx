import { useState } from 'react';
import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { useNavigate, useSearch } from '@tanstack/react-router';
import { Button } from '@astryxdesign/core/Button';
import { EmptyState } from '@astryxdesign/core/EmptyState';
import { Heading } from '@astryxdesign/core/Heading';
import { Link } from '@astryxdesign/core/Link';
import { Pagination } from '@astryxdesign/core/Pagination';
import { RadioList, RadioListItem } from '@astryxdesign/core/RadioList';
import { Skeleton } from '@astryxdesign/core/Skeleton';
import { Tab, TabList } from '@astryxdesign/core/TabList';
import { Text } from '@astryxdesign/core/Text';
import { TextInput } from '@astryxdesign/core/TextInput';
import { VisuallyHidden } from '@astryxdesign/core/VisuallyHidden';
import {
  Configuration,
  instanceOfProjectStatusDto,
  ProcessesApi,
  type LawLabelDto,
  type ProcessSummary,
  type ProjectStatusDto,
  type ProposerDto,
} from '../api/generated';
import { POC_YEAR } from '../pocYear';

const processesApi = new ProcessesApi(new Configuration({ basePath: '' }));
const PAGE_SIZE = 20;

// domyślne wartości (zakładka projektów, strona 1) nie trafiają do adresu
export type ListSearch = { kind?: 'law'; status?: ProjectStatusDto; q?: string; page?: number };

export function parseListSearch(raw: Record<string, unknown>): ListSearch {
  const page = Number(raw.page);
  const q = raw.q == null ? '' : String(raw.q).trim();
  return {
    kind: raw.kind === 'law' ? 'law' : undefined,
    status: raw.kind !== 'law' && instanceOfProjectStatusDto(raw.status) ? (raw.status as ProjectStatusDto) : undefined,
    q: q || undefined,
    page: Number.isInteger(page) && page > 1 ? page : undefined,
  };
}

export const STATUS_LABEL: Record<ProjectStatusDto, string> = {
  in_sejm: 'w Sejmie',
  in_senate: 'w Senacie',
  awaiting_president: 'uchwalony, czeka na Prezydenta', // po Senacie, przed przekazaniem Prezydentowi
  with_president: 'u Prezydenta',
  vetoed: 'weto',
  referred_to_tribunal: 'skierowany do TK',
  rejected: 'odrzucony',
};

export const PROPOSER_LABEL: Record<ProposerDto, string> = {
  government: 'projekt rządowy',
  deputies: 'projekt poselski',
  senate: 'projekt senacki',
  president: 'projekt prezydencki',
  citizens: 'projekt obywatelski',
  committee: 'projekt komisyjny',
  other: 'inny wnioskodawca',
};

// postęp Sejm → Senat → Prezydent; ✓ za nami, ● teraz, ○ przed nami, ■ zatrzymany
type Step = 'done' | 'current' | 'next' | 'stopped';
const STEPS: Record<ProjectStatusDto, [Step, Step, Step]> = {
  in_sejm: ['current', 'next', 'next'],
  in_senate: ['done', 'current', 'next'],
  awaiting_president: ['done', 'done', 'next'],
  with_president: ['done', 'done', 'current'],
  vetoed: ['done', 'done', 'stopped'],
  referred_to_tribunal: ['done', 'done', 'stopped'],
  rejected: ['stopped', 'next', 'next'],
};
// znak przed tekstem, żeby etykieta nie zależała od koloru
export const LAW_LABEL: Record<LawLabelDto, string> = {
  in_force: '✓ obowiązuje',
  awaiting_entry_into_force: '◷ czeka na wejście w życie',
};

const STEP_MARK: Record<Step, string> = { done: '✓', current: '●', next: '○', stopped: '■' };
const STEP_NAMES = ['Sejm', 'Senat', 'Prezydent'];

export const formatDate = (iso: string) => iso.split('-').reverse().join('.');

function dates(p: ProcessSummary): string {
  const parts =
    p.kind === 'law'
      ? [p.passedOn && `uchwalona ${formatDate(p.passedOn)}`, p.signedOn && `podpisana ${formatDate(p.signedOn)}`]
      : [p.receivedOn && `wpłynął ${formatDate(p.receivedOn)}`, p.passedOn && `uchwalony ${formatDate(p.passedOn)}`];
  return parts.filter(Boolean).join(' · ');
}

function ProcessRow({ process }: { process: ProcessSummary }) {
  return (
    <li className="record">
      <p className="record-meta">
        <strong>druk {process.number}</strong>
        <span>{PROPOSER_LABEL[process.proposer]}</span>
        <span>{dates(process)}</span>
      </p>
      <Heading level={3}>
        <Link href={`/ustawy/${process.number}`}>{process.title}</Link>
      </Heading>
      {process.status && (
        <div className="record-status">
          <span className="steps" aria-hidden="true">
            {STEPS[process.status].map((step, i) => (
              <span key={STEP_NAMES[i]} className="step" data-step={step}>
                {STEP_MARK[step]} {STEP_NAMES[i]}
              </span>
            ))}
          </span>
          <Text type="supporting">
            Status: <strong>{STATUS_LABEL[process.status]}</strong>
          </Text>
        </div>
      )}
      {process.lawLabel && (
        <p className="law-label" data-label={process.lawLabel}>
          {LAW_LABEL[process.lawLabel]}
        </p>
      )}
    </li>
  );
}

function Loading() {
  return (
    <div className="list-state" role="status">
      <Text color="secondary">Wczytywanie listy…</Text>
      {[0, 1, 2].map((i) => (
        <div key={i} className="record-skeleton" aria-hidden="true">
          <Skeleton width="40%" height={16} index={i} />
          <Skeleton width="85%" height={24} index={i} />
          <Skeleton width="30%" height={16} index={i} />
        </div>
      ))}
    </div>
  );
}

export function ListScreen() {
  const search = useSearch({ from: '/' });
  const navigate = useNavigate({ from: '/' });
  const kind = search.kind ?? 'project';
  const page = search.page ?? 1;
  const [query, setQuery] = useState(search.q ?? '');
  const [shownQ, setShownQ] = useState(search.q);
  // fraza z adresu (np. „wstecz” w przeglądarce) wygrywa z tym, co wpisano w pole
  if (shownQ !== search.q) {
    setShownQ(search.q);
    setQuery(search.q ?? '');
  }

  const list = useQuery({
    queryKey: ['processes', kind, search.status, search.q, page],
    queryFn: () => processesApi.listProcesses({ kind, status: search.status, q: search.q, page, pageSize: PAGE_SIZE }),
    placeholderData: keepPreviousData,
  });

  const go = (next: ListSearch) => navigate({ search: parseListSearch({ ...search, page: undefined, ...next }) });
  const hasFilters = Boolean(search.status || search.q);

  return (
    <>
      <header className="page-intro">
        <Heading level={1} type="display-1" textWrap="balance">
          {`Ustawy i projekty ustaw ${POC_YEAR}`}
        </Heading>
        <Text as="p" color="secondary" textWrap="pretty">
          Co jest w toku w Sejmie, co podpisał Prezydent i od kiedy obowiązuje. Kliknij rekord, żeby zobaczyć przebieg
          prac, zmieniane ustawy i skutki dla budżetu.
        </Text>
      </header>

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

        <section className="list-results" aria-labelledby="wyniki" aria-busy={list.isFetching}>
          {/* rekordy mają nagłówki h3, więc sekcja potrzebuje h2 dla czytników ekranu */}
          <VisuallyHidden as="h2" id="wyniki">
            Wyniki
          </VisuallyHidden>
          {list.isPending ? (
            <Loading />
          ) : list.isError ? (
            <div className="list-error" role="alert">
              <Heading level={2}>Błąd pobierania</Heading>
              <Text as="p">Nie udało się wczytać listy. Spróbuj ponownie za chwilę.</Text>
              <Button label="Spróbuj ponownie" variant="primary" onClick={() => list.refetch()} />
            </div>
          ) : list.data.items.length === 0 ? (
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
        </section>
      </div>
    </>
  );
}
