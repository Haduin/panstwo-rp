# Komponenty: struktura i nazewnictwo (web)

Dotyczy `web/src`. Wyjątki: `src/api/generated` (generuje OpenAPI) i `src/theme` (źródło i wynik `astryx theme build`).

### Plik i folder w kebab-case, komponent w PascalCase
**Rób:** folder i pliki komponentu od jego nazwy w kebab-case, eksport w PascalCase, hook `use<Komponent>`: `features/laws/list-screen/list-screen.tsx` eksportuje `ListScreen`, `list-screen.hook.ts` eksportuje `useListScreen`. Moduły bez komponentu też w kebab-case (`shared/poc-year.ts`).
**Unikaj:** `ListScreen.tsx`, `budgetFormat.ts`, nazw pliku innych niż nazwa eksportowanego komponentu.
**Dlaczego:** nazwa pliku wynika z nazwy komponentu, więc plik da się znaleźć bez szukania.

### Każdy komponent we własnym folderze, jeden komponent na plik
**Rób:** `features/<funkcja>/<komponent>/<komponent>.tsx` z jednym eksportowanym komponentem; podkomponent dostaje własny folder obok rodzica w tej samej funkcji (`laws/osr-section/` używa `laws/osr-table/`). Wyjątek: kształty i podpisy przekazywane do biblioteki (`Circle`, `Square`, `planLabel` dla recharts w `monthly-chart.tsx`) zostają w pliku komponentu, który je przekazuje.
**Unikaj:** plików z kilkoma komponentami (dawny `DetailScreen.tsx`: 554 linie, 12 komponentów) i zagnieżdżania folderów podkomponentów w folderze rodzica.
**Dlaczego:** mały plik czyta się w całości, a płaska lista folderów funkcji pokazuje wszystkie jej komponenty.

### Rola pliku w sufiksie
**Rób:** pliki komponentu nazwane `<komponent>.<rola>.ts`. Podstawowy zestaw:
- `<komponent>.tsx`: JSX i import własnego CSS,
- `<komponent>.hook.ts`: `use<Komponent>`: zapytania React Query, stan, efekty, handlery,
- `<komponent>.utils.ts`: czyste funkcje i stałe bez Reacta (formatowanie, mapowanie DTO, adresy),
- `<komponent>.props.ts`: typ `<Komponent>Props` (i typy samych propsów, np. `SectionLayer` w `section.props.ts`),
- `<komponent>.test.tsx`, `<komponent>.css`, `fixtures/`.

Inna rola dostaje własny sufiks, gdy ma treść i jest zasadna. Przykład: komponent dużo mapuje i potrzebuje własnych typów pośrednich, więc tworzy `<komponent>.types.ts` z `interface` i `type`. Wzór z podstawowym zestawem: `features/laws/list-screen/` (`.tsx`, `.hook.ts`, `.utils.ts`, `.test.tsx`, `.css`).
**Unikaj:** wrzucania do `.utils.ts` albo `.props.ts` treści innej roli (dużego zestawu typów mapowania, stałych konfiguracji) tylko dlatego, że plik już istnieje.
**Dlaczego:** rolę pliku widać po nazwie, także gdy komponent potrzebuje czegoś spoza podstawowego zestawu.

### Propsy zawsze w `<komponent>.props.ts` jako `<Komponent>Props`
**Rób:** każdy komponent, który przyjmuje propsy, ma `interface <Komponent>Props` we własnym `.props.ts`, także przy jednym polu. Zamiast `export function OsrTable({ osr }: { osr: OsrDto })`:
```ts
// osr-table.props.ts
export interface OsrTableProps {
  osr: OsrDto;
}
// osr-table.tsx
export function OsrTable({ osr }: OsrTableProps) {
```
Propsy z cudzego typu jako alias z komentarzem: `export type CrumbLinkProps = AnchorHTMLAttributes<HTMLAnchorElement>` (`crumb-link.props.ts`), `MonthTooltipProps` dla recharts. Pole, którego znaczenie nie wynika z nazwy, ma komentarz `/** … */` (`vote-bar.props.ts`).
**Unikaj:** typów propsów wpisanych w sygnaturę funkcji, wspólnego typu propsów dla kilku komponentów bez własnej nazwy.
**Dlaczego:** kontrakt komponentu jest w jednym miejscu, łatwo go znaleźć i opisać. Pilnuje tego `app/conventions.test.ts`.

### Plik powstaje tylko, gdy ma treść
**Rób:** komponent bez stanu i logiki to `.tsx` z ewentualnym `.props.ts` i `.css` (`source-note/`, `ai-soon/`, `act-link/`); komponent bez propsów nie ma `.props.ts` (`list-loading/`).
**Unikaj:** pustych `.hook.ts` i `.utils.ts` „na zapas”.
**Dlaczego:** pliki tworzone dla porządku to szum, który trzeba otwierać i utrzymywać.

### Komponent renderuje, hook liczy
**Rób:** zapytania, `useState`, `useEffect` i handlery w `<komponent>.hook.ts`; komponent woła jeden hook i renderuje wynik (`DetailScreen` → `useDetailScreen()`, `BudgetScreen` → `useBudgetScreen(year)`). Klient API (`new XApi(new Configuration({ basePath: '' }))`) tworzy plik `.hook.ts`, który go używa. Jedno wywołanie bez logiki może zostać w komponencie (`useId` w `BudgetTile`, `useLocation` w `AppLayout`).
**Unikaj:** `useQuery` i obsługi błędów w `.tsx`, logiki rozproszonej między JSX.
**Dlaczego:** logikę da się przeczytać i zmienić bez przewijania znaczników.

### Logika bez Reacta w utils
**Rób:** obliczenia i formatowanie jako czyste funkcje w `.utils.ts` (`courseSteps` w `course.utils.ts`, `foldTail` w `budget-report.utils.ts`, `parseListSearch` w `list-screen.utils.ts`); test bez renderowania, w `<komponent>.utils.test.ts`.
**Unikaj:** funkcji z logiką zdefiniowanych w `.tsx` i w ciele komponentu.
**Dlaczego:** czystą funkcję testuje się jednym wywołaniem, bez DOM i mocków API.

### Gdzie leży kod: features, shared, app
**Rób:**
- `features/<funkcja>/`: komponenty jednej funkcji (`laws`, `budget`, `health`),
- `features/<funkcja>/<funkcja>.utils.ts`: kod wspólny kilku komponentów tej funkcji (`laws.utils.ts`: `formatDate`, `STATUS_LABEL`, `TERM`; `budget.utils.ts`),
- `shared/`: komponent lub moduł wielokrotnego użytku, używany w więcej niż jednej funkcji albo w `app/` (`shared/section/`, `shared/table/`, `shared/type-guards/`, `shared/anchor-through-router/`, `shared/poc-year.ts`),
- `app/`: powłoka aplikacji (`routes.tsx`, `app-layout/`, `app.css`).

**Unikaj:** importu z folderu innej funkcji (dawniej `DetailScreen` importował etykiety z `ListScreen`) i eksportowania wspólnych komponentów z pliku layoutu.
**Dlaczego:** funkcję da się zmienić albo usunąć bez szukania, kto jeszcze z niej korzysta.

### Wspólne elementy przez własne komponenty, nie przez powtarzane style
**Rób:** element, który występuje w wielu miejscach (sekcja, tabela, nagłówek ekranu, komunikat błędu), ma jeden komponent w `shared/`, który opakowuje HTML albo astryx i niesie wygląd z propozycji A. Ekrany składają się z tych komponentów:
- `<section>` → `Section` (`shared/section/`): nagłówek h2, `aria-labelledby`, odstępy, warstwy `layer="unconfirmed" | "forecast" | "ai"` z etykietą `tag`,
- tabela danych → `Table` (`shared/table/`): astryx `Table` z gęstością, liniami, przewijaniem w bok i podpowiedzią; hook `useTable` wykrywa przewijanie,
- nagłówek ekranu → `PageIntro`, błąd zapytania → `ErrorPanel`.

Wrapper przyjmuje dane i warianty (`layer`, `headingLevel`), a `className` tylko do ułożenia w rodzicu. Wspólny element jednej funkcji ma komponent w tej funkcji (`budget/chart-legend/`). Brakujący wariant dopisuje się do wrappera.
**Unikaj:** gołego `<section>`, `<table>` i astryx `Table` w ekranach; klas stylujących wspólny element w kilku plikach CSS (dawniej `.detail-section` i `.budget-section`, `.list-error` w `app.css`); zmiany wyglądu wrappera przez `className`. Wyjątek z komentarzem `shortcut:` to `osr-table.tsx` (wiersze-nagłówki sekcji, przyklejona kolumna).
**Dlaczego:** wygląd i dostępność wspólnego elementu poprawia się w jednym miejscu, a nie w każdym ekranie osobno.

### Powtarzalne sprawdzenia przez strażniki typów z `shared/type-guards`
**Rób:** sprawdzenia „brak wartości” i „pusta tablica” jako nazwane funkcje z `shared/type-guards/type-guards.ts`: `isNil`, `isNotNil`, `isEmpty`, `isNotEmpty`. Każda jest strażnikiem typu (`value is …`), więc po sprawdzeniu TypeScript zawęża typ: `if (isNil(v)) return …` i dalej `v` nie jest `null`; po `isNotEmpty(osr.years)` element `osr.years[0]` ma typ elementu. Przykłady: `isEmpty(detail.amendedActs)` w `amended-acts.tsx`, `isNotEmpty(detail.citedActs)` w `process-record.tsx`, `isNotNil(percent)` w `budget-tile.tsx`. Nowe sprawdzenie, które się powtarza, dopisuje się tam razem z testem w `type-guards.test.ts`. Strażnik zawęża typ w obu gałęziach `if`, więc predykat musi być prawdziwy także dla `else` (stąd brak wersji dla tekstu: `''` trafiłby do `else` jako „nie tekst”).
**Unikaj:** `x == null`, `!x` (łapie też `0` i `''`), `arr.length === 0` i `arr.length > 0` w komponentach i utils. Wyjątek: gdy `null` i `undefined` znaczą co innego, zostaje ścisłe porównanie z komentarzem (`budget.data === null` w `budget-screen.tsx`: `null` to 404, `undefined` to ładowanie). Do tych sprawdzeń nie dodajemy Zoda ani Yupa: służą do walidacji danych z zewnątrz, a odpowiedzi API mają typy z klienta OpenAPI.
**Dlaczego:** sprawdzenie czyta się jak zdanie, działa tak samo wszędzie i od razu zawęża typ, bez rzutowań i `!`.

### Import prosto z pliku
**Rób:** pełna ścieżka do pliku: `import { ProcessRow } from '../process-row/process-row'`.
**Unikaj:** `index.ts` z reeksportami (barrel).
**Dlaczego:** jedna rzecz ma jedną ścieżkę importu, a Vite nie wczytuje całego folderu przy imporcie jednego komponentu.

### CSS komponentu obok komponentu, reset rodzica przez `:where()`
**Rób:** style komponentu w `<komponent>.css`, importowanym w jego `.tsx`. Klasa układu używana przez kilka komponentów jednego ekranu w CSS rodzica (`.detail-intro` w `detail-screen.css`). Reguła rodzica, która ustawia coś dzieciom, przez `:where()`: `:where(.section > *) { margin: 0 }` w `section.css`.
**Unikaj:** jednego globalnego `app.css` ze stylami ekranów (w `app/app.css` tylko czcionki, fokus i układ strony) i resetów `.rodzic > *` o zwykłej specyficzności.
**Dlaczego:** kolejność plików CSS zależy od kolejności importów; reset ze zwykłą specyficznością nadpisywał `margin` w `.course` po podziale CSS.

### Testy i dane testowe przy kodzie
**Rób:** test ekranu obok ekranu (`list-screen.test.tsx`), dane w `fixtures/` przy teście, a wspólne dla funkcji w `features/<funkcja>/fixtures/` (`laws/fixtures/process-3136.json`); test przejść między ekranami w `app/navigation.test.tsx`.
**Unikaj:** osobnego katalogu `__tests__` i fixtures z nazwą w sufiksie (`budget-2026.fixture.json`).
**Dlaczego:** test i dane zmieniają się razem z komponentem.

### Konwencję sprawdza test
**Rób:** `app/conventions.test.ts` (uruchamiany z `pnpm test`) sprawdza nazwy plików w kebab-case, `<Komponent>Props` z własnego `.props.ts` (komponenty `export function` i `export const … = (…) =>`) i brak gołych `<section>` i `<table>` poza `shared/`. Nowy wyjątek dopisuje się do listy `allowed` w teście razem z komentarzem `shortcut:` w kodzie.
**Unikaj:** wyłączania testu i wyjątków bez komentarza.
**Dlaczego:** reguły sprawdzane automatycznie nie rozjeżdżają się z kodem między przeglądami.
