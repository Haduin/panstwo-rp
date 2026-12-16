/** Źródło danych: instytucja i jej system (klucz jak w `GET /api/sources`). */
export type SourceKey = 'sejm' | 'eli' | 'trezor' | 'mf-series' | 'gus-bdl';

export interface DataSource {
  name: string;
  institution: string;
  /** strona główna API */
  home: string;
  /** jak często pobieramy */
  schedule: string;
  /** zasada liczenia wspólna dla wszystkich zbiorów źródła */
  method?: string;
}

/** Zbiór: zestaw danych z jednego źródła z własnym adresem i sposobem liczenia. */
export interface Dataset {
  /** kotwica na stronie „Skąd dane” */
  id: string;
  source: SourceKey;
  title: string;
  /** adresy zasobów; parametry w nawiasach klamrowych */
  endpoints: string[];
  /** co bierzemy i jak liczymy, prostym językiem */
  method: string;
}

const NIGHTLY = 'Codziennie ok. 3:00, tylko to, co zmieniło się od ostatniego pobrania.';

export const SOURCES: Record<SourceKey, DataSource> = {
  sejm: { name: 'API Sejmu', institution: 'Kancelaria Sejmu', home: 'https://api.sejm.gov.pl/', schedule: NIGHTLY },
  eli: {
    name: 'API ELI',
    institution: 'Kancelaria Sejmu (Dziennik Ustaw i Monitor Polski)',
    home: 'https://api.sejm.gov.pl/eli/',
    schedule: NIGHTLY,
  },
  trezor: {
    name: 'Trezor API',
    institution: 'Ministerstwo Finansów',
    home: 'https://trezor-api.mf.gov.pl/',
    schedule: 'Codziennie ok. 3:00; nowy miesiąc pojawia się po publikacji sprawozdania przez MF.',
    method:
      'Kwoty narastająco od początku roku, kasowo. Plan to plan po zmianach, a nie kwota z pierwotnej ustawy budżetowej. Pomijamy sprawozdania zbiorcze, żeby kwoty się nie dublowały.',
  },
  'mf-series': {
    name: 'dane.gov.pl, zbiór 4315 „Szeregi czasowe – finanse publiczne”',
    institution: 'Ministerstwo Finansów',
    home: 'https://dane.gov.pl/pl/dataset/4315',
    schedule: 'Codziennie ok. 3:00 sprawdzamy, czy MF opublikował nowy plik; zwykle ok. 4 miesiące po końcu kwartału.',
    method: 'Kwoty za kwartał, nie narastająco; rok to suma czterech kwartałów. „b.d.” w arkuszu to brak danych, nie zero.',
  },
  'gus-bdl': {
    name: 'Bank Danych Lokalnych (BDL API)',
    institution: 'Główny Urząd Statystyczny',
    home: 'https://bdl.stat.gov.pl/',
    schedule: 'Codziennie ok. 3:00; nowy kwartał pojawia się po publikacji przez GUS.',
  },
};

export const DATASETS = {
  processes: {
    id: 'procesy',
    source: 'sejm',
    title: 'Procesy legislacyjne',
    endpoints: [
      'https://api.sejm.gov.pl/sejm/term{kadencja}/processes',
      'https://api.sejm.gov.pl/sejm/term{kadencja}/processes/{nr druku}',
    ],
    method:
      'Lista projektów ustaw kadencji i przebieg każdego z nich: etapy, głosowania, podpis Prezydenta. Status projektu wyliczamy z ostatniego etapu.',
  },
  osr: {
    id: 'osr',
    source: 'sejm',
    title: 'Ocena skutków regulacji (OSR)',
    endpoints: ['https://api.sejm.gov.pl/sejm/term{kadencja}/prints/{nr druku}/{nr druku}.pdf'],
    method:
      'Tabelę z pkt 6 „Wpływ na sektor finansów publicznych” odczytujemy z PDF druku rządowego projektu. Kwoty w mln zł, przepisane bez przeliczeń. To prognoza rządu, nie wykonanie.',
  },
  votings: {
    id: 'glosowania',
    source: 'sejm',
    title: 'Głosowania imienne i posłowie',
    endpoints: [
      'https://api.sejm.gov.pl/sejm/term{kadencja}/votings/{posiedzenie}/{nr głosowania}',
      'https://api.sejm.gov.pl/sejm/term{kadencja}/MP',
    ],
    method:
      'Wszystkie głosowania kadencji z głosem każdego posła. Klub to klub posła w dniu głosowania, a nie dzisiejszy. Głosowanie przy etapie ustawy łączymy po numerze posiedzenia i głosowania z przebiegu procesu.',
  },
  sponsors: {
    id: 'wnioskodawcy',
    source: 'sejm',
    title: 'Wnioskodawcy projektów poselskich',
    endpoints: ['https://api.sejm.gov.pl/sejm/term{kadencja}/prints/{nr druku}/{nr druku}.pdf'],
    method:
      'Podpisy „(-) Imię Nazwisko” i upoważnionego przedstawiciela odczytujemy z pisma przewodniego w PDF druku. Druk zeskanowany bez tekstu nie ma listy podpisów.',
  },
  government: {
    id: 'sklad-rzadu',
    source: 'eli',
    title: 'Skład Rady Ministrów',
    endpoints: [
      'https://api.sejm.gov.pl/eli/acts/search?publisher=MP&year={rok}&title=Postanowienie Prezydenta',
      'https://api.sejm.gov.pl/eli/acts/MP/{rok}/{pozycja}/text.pdf',
    ],
    method:
      'Postanowienia Prezydenta o powołaniu i odwołaniu członków Rady Ministrów z Monitora Polskiego, od 2023 r., odczytane z PDF. Urząd upoważniony do przedstawiania stanowiska Rządu bierzemy z pisma przewodniego druku, a osobę ze składu rządu w dniu wpłynięcia projektu do Sejmu. Wiceministrów nie ma w Monitorze Polskim, więc ich nie pokazujemy.',
  },
  acts: {
    id: 'akty',
    source: 'eli',
    title: 'Akty prawne i akty zmienione',
    endpoints: ['https://api.sejm.gov.pl/eli/acts/DU/{rok}/{pozycja}'],
    method:
      'Ogłoszona ustawa i akty, które zmienia (odesłanie „Akty zmienione”), z datami wejścia w życie. Zasięg zmiany to liczba aktów wykonawczych i orzeczeń TK przy zmienianym akcie.',
  },
  budgetTotals: {
    id: 'budzet-ogolem',
    source: 'trezor',
    title: 'Dochody, wydatki i deficyt',
    endpoints: [
      'https://trezor-api.mf.gov.pl/api/v1/sprawozdania-RB27?rok={rok}&miesiac={miesiąc}',
      'https://trezor-api.mf.gov.pl/api/v1/sprawozdania-RB28?rok={rok}&miesiac={miesiąc}',
    ],
    method: 'Dochody ze sprawozdania Rb-27, wydatki z Rb-28, deficyt to dochody minus wydatki.',
  },
  budgetHistory: {
    id: 'budzet-w-latach',
    source: 'trezor',
    title: 'Budżet państwa w latach',
    endpoints: [
      'https://trezor-api.mf.gov.pl/api/v1/sprawozdania-RB27?rok={rok}&miesiac=12',
      'https://trezor-api.mf.gov.pl/api/v1/sprawozdania-RB28?rok={rok}&miesiac=12',
    ],
    method:
      'Dla zamkniętego roku sprawozdania za grudzień, czyli wykonanie za cały rok; dla roku w toku najnowszy miesiąc. Kwoty nominalne; przeliczenie na ceny stałe opisuje zbiór „Inflacja (CPI)”.',
  },
  revenue: {
    id: 'dochody',
    source: 'trezor',
    title: 'Dochody według tytułów',
    endpoints: ['https://trezor-api.mf.gov.pl/api/v1/sprawozdania-RB27?rok={rok}&miesiac={miesiąc}'],
    method:
      'Wiersze Rb-27 łączymy w tytuły dochodu (VAT, akcyza, CIT, PIT, pozostałe) według rozdziałów i paragrafów klasyfikacji budżetowej. Udziały samorządów w PIT i CIT (rozdziały 75621, 75622, 75623, 75634, 75640) budżet państwa księguje jako ujemne dochody: pokazujemy je osobno, a PIT i CIT w budżecie państwa to wpływy po ich odjęciu.',
  },
  divisions: {
    id: 'dzialy',
    source: 'trezor',
    title: 'Wydatki według działów',
    endpoints: ['https://trezor-api.mf.gov.pl/api/v1/sprawozdania-RB28?rok={rok}&miesiac={miesiąc}'],
    method: 'Wiersze Rb-28 sumujemy według działu klasyfikacji budżetowej; nazwy działów ze słownika Trezora.',
  },
  transfers: {
    id: 'transfery',
    source: 'trezor',
    title: 'Transfery z budżetu państwa',
    endpoints: ['https://trezor-api.mf.gov.pl/api/v1/sprawozdania-RB28?rok={rok}&miesiac={miesiąc}'],
    method: 'Wybrane rozdziały i paragrafy Rb-28: dotacje do FUS i funduszy rolników, NFZ, świadczenia zlecone, subwencje i dotacje celowe dla samorządów. To pieniądze z budżetu państwa, a nie całe przychody odbiorców.',
  },
  localGovernment: {
    id: 'samorzady',
    source: 'mf-series',
    title: 'Samorządy razem',
    endpoints: ['https://api.dane.gov.pl/1.4/datasets/4315/resources'],
    method:
      'Arkusz JST: dochody, wydatki i wynik wszystkich gmin, powiatów i województw razem, kasowo, w mld zł. Dotacje to suma dotacji celowych, rozwojowych i na programy z udziałem środków UE (§§ 205 i 625). Pozostałe dochody własne to dochody własne bez udziałów w PIT i CIT.',
  },
  inflation: {
    id: 'inflacja',
    source: 'gus-bdl',
    title: 'Inflacja (CPI)',
    endpoints: [
      'https://bdl.stat.gov.pl/api/v1/variables?subject-id=P4635',
      'https://bdl.stat.gov.pl/api/v1/data/by-unit/000000000000?var-id=217230&var-id={zmienne kwartalne}',
    ],
    method:
      'Wskaźnik cen towarów i usług konsumpcyjnych ogółem, poprzedni rok = 100: średnia roczna do 2025 r. (zmienna 217230), a dla roku, którego średniej GUS jeszcze nie podał, średnia z kwartałów rok do roku (temat P4635, od 2026 r. według klasyfikacji COICOP 2018). Kwotę z roku przeliczamy na ceny roku bazowego, mnożąc ją przez wskaźniki kolejnych lat aż do roku bazowego. Rok bazowy to ostatni rok ze średnią roczną.',
  },
} satisfies Record<string, Dataset>;

export type DatasetKey = keyof typeof DATASETS;

/** Adres sprawozdania Trezora za miesiąc; bez `rok` i `miesiac` API nie odpowiada. */
export const trezorUrl = (report: 'RB27' | 'RB28', year: number, month: number) =>
  `https://trezor-api.mf.gov.pl/api/v1/sprawozdania-${report}?rok=${year}&miesiac=${month}&limit=100&page=1`;

export const fetchedAtFormat = new Intl.DateTimeFormat('pl-PL', {
  timeZone: 'Europe/Warsaw',
  day: '2-digit',
  month: '2-digit',
  year: 'numeric',
  hour: '2-digit',
  minute: '2-digit',
});
