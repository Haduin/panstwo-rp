import { useEffect, useRef, useState, type AnchorHTMLAttributes, type ReactNode } from 'react';
import { useQuery } from '@tanstack/react-query';
import { useParams } from '@tanstack/react-router';
import { BreadcrumbItem, Breadcrumbs } from '@astryxdesign/core/Breadcrumbs';
import { Button } from '@astryxdesign/core/Button';
import { Collapsible } from '@astryxdesign/core/Collapsible';
import { Heading } from '@astryxdesign/core/Heading';
import { Link } from '@astryxdesign/core/Link';
import { MetadataList, MetadataListItem } from '@astryxdesign/core/MetadataList';
import { Skeleton } from '@astryxdesign/core/Skeleton';
import { Text } from '@astryxdesign/core/Text';
import { VisuallyHidden } from '@astryxdesign/core/VisuallyHidden';
import {
  Configuration,
  ProcessesApi,
  ResponseError,
  type LegalActDto,
  type OsrDto,
  type OsrStatusDto,
  type ProcessDetail,
  type StageDto,
  type VotingDto,
} from '../api/generated';
import { AnchorThroughRouter } from '../AppLayout';
import { formatDate, PROPOSER_LABEL, STATUS_LABEL } from './ListScreen';
import { POC_YEAR } from '../pocYear';

const processesApi = new ProcessesApi(new Configuration({ basePath: '' }));
// shortcut: adres rekordu nie ma kadencji, a lista pokazuje tylko 10. kadencję; dodać kadencję do trasy, gdy dojdą wcześniejsze
const TERM = 10;

// motyw nie sięga do linku wewnątrz BreadcrumbItem; w propozycji A link okruszka jest podkreślony jak każdy inny
function CrumbLink(props: AnchorHTMLAttributes<HTMLAnchorElement>) {
  return (
    <AnchorThroughRouter
      {...props}
      style={{
        ...props.style,
        color: 'var(--color-text-accent)',
        textDecorationLine: 'underline',
        textUnderlineOffset: '3px',
        minHeight: 'var(--size-element-lg)',
      }}
    />
  );
}

const plural = new Intl.PluralRules('pl-PL');
const count = (n: number, forms: Record<'one' | 'few' | 'many', string>) =>
  `${n} ${forms[plural.select(n) as 'one' | 'few' | 'many'] ?? forms.many}`;

const fetchedAt = new Intl.DateTimeFormat('pl-PL', {
  timeZone: 'Europe/Warsaw',
  day: '2-digit',
  month: '2-digit',
  year: 'numeric',
  hour: '2-digit',
  minute: '2-digit',
});

// kwoty OSR ze znakiem i typograficznym minusem; grupy cyfr także w liczbach czterocyfrowych
const amount = new Intl.NumberFormat('pl-PL', { signDisplay: 'exceptZero', maximumFractionDigits: 1, useGrouping: 'always' });
const formatAmount = (n: number) => amount.format(n).replace('-', '−');

const sejmUrl = (number: string) => `https://www.sejm.gov.pl/Sejm${TERM}.nsf/PrzebiegProc.xsp?nr=${number}`;
const processApiUrl = (number: string) => `https://api.sejm.gov.pl/sejm/term${TERM}/processes/${number}`;

// ---------- przebieg prac ----------

type CourseStep = {
  date?: string | null;
  name: string;
  group: string;
  note?: string;
  voting?: VotingDto;
  returned?: boolean;
  state: 'done' | 'current' | 'next';
};

const capitalize = (s?: string | null) => (s ? s[0].toUpperCase() + s.slice(1) : undefined);

const institution = (type?: string | null) =>
  /Senate/.test(type ?? '') ? 'Senat' : /President|Veto/.test(type ?? '') ? 'Prezydent' : 'Sejm';

/** Etapy z datą w kolejności z API Sejmu, po ogłoszeniu także Dziennik Ustaw; obecny etap to ostatni, który już nastąpił. */
export function courseSteps(detail: ProcessDetail): CourseStep[] {
  const dated = detail.stages.filter((s) => s.date);
  const steps: CourseStep[] = dated.map((stage, i) => {
    const report = stage.children.find((c) => c.type === 'CommitteeReport' && c.printNumber);
    return {
      date: stage.date,
      name: stage.name,
      group: institution(stage.type),
      note: capitalize(stage.decision) ?? (report ? `${report.name}: druk ${report.printNumber}` : undefined),
      voting: stage.children.find((c) => c.voting)?.voting,
      // Sejm odsyła projekt do komisji po II czytaniu („skierowano ponownie do komisji…”)
      returned: /ponownie/.test(dated[i - 1]?.decision ?? ''),
      state: 'done',
    };
  });
  const law = detail.publication;
  if (law?.promulgatedOn) {
    steps.push({ date: law.promulgatedOn, name: `Ogłoszono: ${law.publishedIn ?? law.eli}`, group: 'Dziennik Ustaw', state: 'done' });
  }
  if (law?.entryIntoForce) {
    const awaiting = detail.lawLabel === 'awaiting_entry_into_force';
    steps.push({ date: law.entryIntoForce, name: 'Wejście w życie', group: 'Dziennik Ustaw', state: awaiting ? 'next' : 'done' });
  }
  const current = steps.findLastIndex((s) => s.state === 'done');
  if (current >= 0) steps[current].state = 'current';
  return steps;
}

function VoteBar({ voting, size }: { voting: VotingDto; size: 'sm' | 'lg' }) {
  const total = voting.yes + voting.no + voting.abstain || 1;
  return (
    <span className="vote-bar" data-size={size} aria-hidden="true">
      <span data-vote="yes" style={{ flexGrow: voting.yes / total }} />
      <span data-vote="no" style={{ flexGrow: voting.no / total }} />
      <span data-vote="abstain" style={{ flexGrow: voting.abstain / total }} />
    </span>
  );
}

const votingText = (v: VotingDto) => `za ${v.yes} · przeciw ${v.no} · wstrzymało się ${v.abstain}`;

function Course({ steps }: { steps: CourseStep[] }) {
  return (
    <ol className="course">
      {steps.map((step, i) => (
        <li key={i} className="course-step" data-state={step.state} data-returned={step.returned || undefined}>
          {step.group !== steps[i - 1]?.group && <p className="course-group">{step.group}</p>}
          {step.returned && <p className="course-return">↩ powrót do komisji</p>}
          <span className="course-dot" aria-hidden="true" />
          <p className="course-line">
            <time dateTime={step.date ?? undefined}>{step.date ? formatDate(step.date) : '—'}</time>
            <span className="course-name">{step.name}</span>
            {step.state === 'current' && <strong className="course-now">TU JEST TERAZ</strong>}
            {step.state === 'next' && <VisuallyHidden> (przed nami)</VisuallyHidden>}
          </p>
          {step.note && <p className="course-note">{step.note}</p>}
          {step.voting && (
            <div className="course-note">
              <VoteBar voting={step.voting} size="sm" />
              <span>Głosowanie: {votingText(step.voting)}</span>
            </div>
          )}
        </li>
      ))}
    </ol>
  );
}

// ---------- sekcje ----------

function Section({ id, title, children, variant }: { id: string; title: string; children: ReactNode; variant?: string }) {
  return (
    <section id={id} aria-labelledby={`${id}-h`} className="detail-section" data-variant={variant}>
      <Heading level={2} id={`${id}-h`}>
        {title}
      </Heading>
      {children}
    </section>
  );
}

function SourceNote({ children }: { children: ReactNode }) {
  return (
    <Text as="p" type="supporting" color="secondary" className="source-note">
      źródło: {children}
    </Text>
  );
}

function FinalVoting({ detail }: { detail: ProcessDetail }) {
  const v = detail.finalVoting;
  if (!v) {
    return <Text as="p">Sejm nie głosował jeszcze nad całością projektu.</Text>;
  }
  const reading = detail.stages.findLast((s: StageDto) => s.children.some((c) => c.voting && c.voting.yes === v.yes && c.voting.no === v.no));
  return (
    <>
      <Text as="p" color="secondary">
        III czytanie{reading?.date ? `, ${formatDate(reading.date)}` : ''} · głosowało {v.yes + v.no + v.abstain} posłów
      </Text>
      <VoteBar voting={v} size="lg" />
      <dl className="vote-counts">
        <div>
          <dt>
            <span className="vote-key" data-vote="yes" aria-hidden="true" /> za
          </dt>
          <dd>{v.yes}</dd>
        </div>
        <div>
          <dt>
            <span className="vote-key" data-vote="no" aria-hidden="true" /> przeciw
          </dt>
          <dd>{v.no}</dd>
        </div>
        <div>
          <dt>
            <span className="vote-key" data-vote="abstain" aria-hidden="true" /> wstrzymało się
          </dt>
          <dd>{v.abstain}</dd>
        </div>
      </dl>
    </>
  );
}

const actLink = (act: LegalActDto) =>
  act.isapUrl ? <Link href={act.isapUrl}>{act.title} ↗</Link> : <span>{act.title}</span>;

function AmendedActs({ detail }: { detail: ProcessDetail }) {
  if (detail.amendedActs.length === 0) {
    return <Text as="p">ELI nie podaje aktów zmienianych przez tę ustawę.</Text>;
  }
  const widest = Math.max(1, ...detail.amendedActs.map((a) => a.act.executiveActs));
  return (
    <ul className="acts">
      {detail.amendedActs.map(({ act, entryIntoForce }) => (
        <li key={act.eli} className="act">
          <span className="act-title">{actLink(act)}</span>
          {entryIntoForce && (
            <span>
              Zmiana wchodzi w życie <strong>{formatDate(entryIntoForce)}</strong>
            </span>
          )}
          <span className="act-reach">
            <span className="reach-bar" aria-hidden="true">
              <span style={{ width: `${(act.executiveActs / widest) * 100}%` }} />
            </span>
            {count(act.executiveActs, { one: 'akt wykonawczy', few: 'akty wykonawcze', many: 'aktów wykonawczych' })} ·{' '}
            {count(act.tribunalRulings, { one: 'orzeczenie TK', few: 'orzeczenia TK', many: 'orzeczeń TK' })}
          </span>
        </li>
      ))}
    </ul>
  );
}

const OSR_MISSING: Record<Exclude<OsrStatusDto, 'available'>, string> = {
  not_government:
    'To projekt nierządowy. Ocenę skutków regulacji z tabelą wpływu na finanse publiczne dołącza do projektu tylko rząd.',
  no_osr:
    'W druku nie znaleźliśmy oceny skutków regulacji z punktem „Wpływ na sektor finansów publicznych” albo PDF druku nie został jeszcze pobrany.',
  no_table: 'Ocena skutków regulacji opisuje wpływ na finanse publiczne słowami, bez tabeli kwot. Treść jest poniżej.',
};

/** Czy element jest szerszy niż widoczny obszar; aktualizowane przy zmianie rozmiaru okna. */
function useOverflows<T extends HTMLElement>() {
  const ref = useRef<T>(null);
  const [overflows, setOverflows] = useState(false);
  useEffect(() => {
    const check = () => setOverflows(!!ref.current && ref.current.scrollWidth > ref.current.clientWidth + 1);
    check();
    window.addEventListener('resize', check);
    return () => window.removeEventListener('resize', check);
  }, []);
  return [ref, overflows] as const;
}

function OsrTable({ osr }: { osr: OsrDto }) {
  const [ref, overflows] = useOverflows<HTMLDivElement>();
  const columns = osr.rows[0]?.amounts.map((_, i) => String(osr.years[i] ?? `rok ${i}`)) ?? [];
  const range = osr.years.length ? `w latach ${osr.years[0]}–${osr.years.at(-1)}` : 'w kolejnych latach';
  return (
    <>
      {overflows && (
        <Text as="p" type="supporting" className="scroll-hint">
          Tabela jest szersza niż ekran: przewiń ją w bok →
        </Text>
      )}
      {/* przewijana tabela musi dać się przewinąć klawiaturą */}
      <div ref={ref} className="osr-scroll" tabIndex={overflows ? 0 : undefined} role="region" aria-label="Tabela OSR">
        <table className="osr-table">
          <caption>
            <VisuallyHidden>Skutki finansowe {range}, mln zł</VisuallyHidden>
          </caption>
          <thead>
            <tr>
              <th scope="col">mln zł</th>
              {columns.map((c) => (
                <th key={c} scope="col">
                  {c}
                </th>
              ))}
              <th scope="col" className="osr-total">
                Łącznie
              </th>
            </tr>
          </thead>
          <tbody>
            {osr.rows.map((row, i) => {
              const head = row.section !== osr.rows[i - 1]?.section;
              return (
                <tr key={i} data-head={head || undefined}>
                  <th scope="row">{head ? row.label : `w tym ${row.label}`}</th>
                  {row.amounts.map((a, j) => (
                    <td key={j}>{formatAmount(a)}</td>
                  ))}
                  <td className="osr-total">{formatAmount(row.total)}</td>
                </tr>
              );
            })}
          </tbody>
        </table>
      </div>
    </>
  );
}

function Osr({ detail }: { detail: ProcessDetail }) {
  const { osr } = detail;
  const pdf = `https://api.sejm.gov.pl/sejm/term${TERM}/prints/${detail.process.number}/${detail.process.number}.pdf`;
  return (
    <section id="budzet" aria-labelledby="budzet-h" className="detail-section osr">
      <p className="layer-tag" data-layer="forecast">
        PROGNOZA
      </p>
      <Heading level={2} id="budzet-h">
        Wpływ na budżet według rządu (OSR)
      </Heading>
      {osr.status === 'available' ? (
        <>
          <Text as="p">
            <strong>Prognoza rządu z projektu ustawy, nie wykonanie.</strong> Kwoty w mln zł. „+” oznacza więcej
            pieniędzy w sektorze finansów publicznych, „−” mniej.
          </Text>
          <OsrTable osr={osr} />
        </>
      ) : (
        <Text as="p">
          <strong>OSR niedostępny.</strong> {OSR_MISSING[osr.status]}
        </Text>
      )}
      {osr.rawText && (
        <Collapsible defaultIsOpen={false} trigger="Pokaż oryginalny tekst OSR (pkt 6 i założenia)" className="osr-raw">
          <pre>{osr.rawText}</pre>
        </Collapsible>
      )}
      {detail.process.proposer === 'government' && (
        <SourceNote>
          <Link href={pdf}>druk {detail.process.number}, OSR pkt 6</Link>
        </SourceNote>
      )}
    </section>
  );
}

function AiSoon({ isLaw }: { isLaw: boolean }) {
  return (
    <section id="ai" aria-labelledby="ai-h" className="detail-section ai">
      <p className="layer-tag" data-layer="ai">
        <svg width="20" height="20" viewBox="0 0 20 20" aria-hidden="true">
          <rect x="3" y="5" width="14" height="11" fill="none" stroke="currentColor" strokeWidth="2" />
          <path d="M10 2v3M7.5 10h.01M12.5 10h.01" stroke="currentColor" strokeWidth="2.5" strokeLinecap="round" />
        </svg>
        Analiza AI · wkrótce
      </p>
      <Heading level={2} id="ai-h">
        {isLaw ? 'Co ta ustawa znaczy w praktyce' : 'Co ten projekt znaczy w praktyce'}
      </Heading>
      <Text as="p" textWrap="pretty">
        Tu pojawi się streszczenie prostym językiem: kogo {isLaw ? 'ustawa' : 'projekt'} dotyczy i co się zmienia, z
        odwołaniem do artykułów. Treść będzie oznaczona jako <em>wygenerowana automatycznie</em> i nie będzie poradą
        prawną.
      </Text>
    </section>
  );
}

// ---------- ekran ----------

function Status({ detail }: { detail: ProcessDetail }) {
  const { process, lawLabel, publication } = detail;
  if (lawLabel === 'awaiting_entry_into_force' && publication?.entryIntoForce) {
    return <p className="status-badge">◷ Czeka na wejście w życie: od {formatDate(publication.entryIntoForce)}</p>;
  }
  if (lawLabel === 'in_force') {
    return (
      <p className="status-badge">
        ✓ Obowiązuje{publication?.entryIntoForce ? ` od ${formatDate(publication.entryIntoForce)}` : ''}
      </p>
    );
  }
  if (process.status) return <p className="status-badge">● Status: {STATUS_LABEL[process.status]}</p>;
  return <p className="status-badge">✓ Podpisana, czeka na ogłoszenie w Dzienniku Ustaw</p>;
}

function Record({ detail }: { detail: ProcessDetail }) {
  const { process, publication } = detail;
  const isLaw = process.kind === 'law';
  const toc = [
    ['przebieg', 'Przebieg prac'],
    ['glosowanie', 'Głosowanie'],
    publication ? ['wplyw', 'Zmieniane ustawy'] : ['przywolane', 'Akty przywołane'],
    ['budzet', 'Wpływ na budżet'],
    ['ai', 'Analiza AI'],
  ];

  return (
    <>
      <header className="detail-intro">
        <Text as="p" color="secondary">
          {isLaw ? 'Ustawa' : 'Projekt ustawy'} · druk {process.number} · {PROPOSER_LABEL[process.proposer]}
        </Text>
        <Heading level={1} textWrap="balance">
          {publication?.title ?? process.title}
        </Heading>
        <Status detail={detail} />
        <MetadataList className="detail-facts">
          {publication?.promulgatedOn && (
            <MetadataListItem label="Ogłoszona">
              {publication.publishedIn}, {formatDate(publication.promulgatedOn)}
            </MetadataListItem>
          )}
          {process.signedOn && <MetadataListItem label="Podpisana">{formatDate(process.signedOn)}</MetadataListItem>}
          {process.passedOn && (
            <MetadataListItem label="Uchwalona przez Sejm">{formatDate(process.passedOn)}</MetadataListItem>
          )}
          {process.receivedOn && (
            <MetadataListItem label="Wpłynęła do Sejmu">{formatDate(process.receivedOn)}</MetadataListItem>
          )}
        </MetadataList>
        <p className="detail-links">
          <Link href={sejmUrl(process.number)}>Strona druku w Sejmie ↗</Link>
          {publication?.isapUrl && <Link href={publication.isapUrl}>Tekst w ISAP ↗</Link>}
        </p>
      </header>

      <div className="detail-layout">
        <nav className="detail-toc" aria-label="Na tej stronie">
          <p>Na tej stronie</p>
          <ul>
            {toc.map(([id, label]) => (
              <li key={id}>
                <Link href={`#${id}`}>{label}</Link>
              </li>
            ))}
          </ul>
        </nav>

        <div className="detail-sections">
          <Section id="przebieg" title="Przebieg prac">
            <Text as="p" color="secondary">
              {publication ? 'Od wpłynięcia do ogłoszenia.' : 'Od wpłynięcia do dziś.'} Wcięcie oznacza powrót do
              wcześniejszego etapu.
            </Text>
            <Course steps={courseSteps(detail)} />
            <SourceNote>
              <Link href={processApiUrl(process.number)}>Sejm, proces {process.number}</Link>
            </SourceNote>
          </Section>

          <Section id="glosowanie" title="Głosowanie nad całością">
            <FinalVoting detail={detail} />
            <SourceNote>
              <Link href={processApiUrl(process.number)}>Sejm, proces {process.number}</Link>
            </SourceNote>
          </Section>

          {publication ? (
            <Section id="wplyw" title="Na co wpływa: zmieniane ustawy">
              <Text as="p" color="secondary">
                Zasięg pokazuje, ile aktów wykonawczych i orzeczeń TK wisi na zmienianej ustawie.
              </Text>
              <AmendedActs detail={detail} />
              <SourceNote>
                <Link href={`https://api.sejm.gov.pl/eli/acts/${publication.eli}`}>ELI, {publication.publishedIn}</Link>
              </SourceNote>
            </Section>
          ) : (
            <Section id="przywolane" title="Akty przywołane" variant="unconfirmed">
              <Text as="p">
                <strong>Niepotwierdzone:</strong> ustawy przywołane w tekście projektu. Projekt prawdopodobnie je zmienia;
                lista zmienianych ustaw pojawi się po ogłoszeniu.
              </Text>
              {detail.citedActs.length > 0 ? (
                <ul className="cited">
                  {detail.citedActs.map((act) => (
                    <li key={act.eli}>{actLink(act)}</li>
                  ))}
                </ul>
              ) : (
                <Text as="p" color="secondary">
                  W tekście projektu nie znaleźliśmy przywołań Dziennika Ustaw (albo druk nie ma tekstu w formacie DOCX).
                </Text>
              )}
            </Section>
          )}

          <Osr detail={detail} />
          <AiSoon isLaw={isLaw} />

          <Text as="p" type="supporting" color="secondary" className="detail-fetched">
            Dane pobrane: {fetchedAt.format(new Date(process.fetchedAt))} · Źródła:{' '}
            <Link href="https://api.sejm.gov.pl">API Sejmu</Link>
            {publication && (
              <>
                , <Link href="https://api.sejm.gov.pl/eli">ELI</Link>
              </>
            )}
            {detail.osr.status === 'available' && <>, OSR z druku {process.number}</>}
          </Text>
        </div>
      </div>
    </>
  );
}

export function DetailScreen() {
  const { printNumber } = useParams({ from: '/ustawy/$printNumber' });
  const detail = useQuery({
    queryKey: ['process', TERM, printNumber],
    queryFn: () => processesApi.getProcess({ term: TERM, number: printNumber }),
  });
  const notFound = detail.error instanceof ResponseError && detail.error.response.status === 404;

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
        <div className="list-error detail-intro" role="alert">
          <Heading level={1}>{notFound ? `Nie ma druku ${printNumber}` : 'Błąd pobierania'}</Heading>
          <Text as="p">
            {notFound
              ? `Nie znaleźliśmy tego druku wśród procesów z ${POC_YEAR} roku. Sprawdź numer albo wróć do listy.`
              : 'Nie udało się wczytać szczegółów druku. Spróbuj ponownie za chwilę.'}
          </Text>
          {notFound ? (
            <Link href="/">Wróć do listy ustaw</Link>
          ) : (
            <Button label="Spróbuj ponownie" variant="primary" onClick={() => detail.refetch()} />
          )}
        </div>
      ) : (
        <Record detail={detail.data} />
      )}
    </>
  );
}
