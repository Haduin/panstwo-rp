# Państwo RP

Serwis, który tłumaczy na ludzki język, co dzieje się w państwie od strony prawnej i finansowej.
Najpierw aplikacja webowa, potem mobilna (kolejność jeszcze do ustalenia).

## Cel (MVP)

1. **Ustawy i głosowania**: cykliczne pobieranie z Sejmu ustaw przegłosowanych, wyników głosowań i stanu procesu legislacyjnego.
2. **Analiza AI**: streszczenie ustawy prostym językiem i opis jej przewidywanych konsekwencji (kogo dotyczy, co się zmienia, od kiedy).
3. **Porównanie w czasie**: zestawienie starszych ustaw z tym, jak faktycznie zadziałały (dane GUS, wykonanie budżetu, orzecznictwo), oraz z aktualnymi zmianami.
4. **Budżet**: wykresy dochodów i wydatków państwa (części budżetowe, działy, plan a wykonanie, porównanie rok do roku).
5. **Baza prawna**: Konstytucja i ustawy z nią powiązane, wraz z odesłaniami między aktami, jako kontekst do analiz.

Później: serwis informacyjny w stylu „ustawa X wpływa na Y i Z”, powiadomienia, aplikacja mobilna.

## Źródła danych (najważniejsza część projektu)

Sprawdzone 2026-12-04: wszystkie publiczne, bez klucza API, zwracają JSON.

| Źródło | Co daje | Adres |
|---|---|---|
| **API Sejmu** | posiedzenia, głosowania (z głosami posłów), druki, procesy legislacyjne, posłowie, kluby | `https://api.sejm.gov.pl/sejm/term10/...` (np. `/votings`, `/prints`, `/processes`) |
| **API ELI (Sejm)** | akty prawne z Dziennika Ustaw i Monitora Polskiego: status, tekst (PDF/HTML), odesłania, akty zmieniające i zmieniane | `https://api.sejm.gov.pl/eli/acts/DU/{rok}/{poz}`, Konstytucja = `DU/1997/483` |
| **GUS BDL** | statystyki (gospodarka, demografia, regiony) do mierzenia skutków ustaw | `https://bdl.stat.gov.pl/api/v1/` |
| **dane.gov.pl** | otwarte dane, w tym zbiory budżetowe MF | `https://api.dane.gov.pl/1.4/` |
| **SAOS** | orzeczenia sądów, w tym TK, SN i NSA | `https://www.saos.org.pl/api/` |

Budżet (sprawdzone, prototyp w `prototypes/budzet/budzet.py`):
- **Wykonanie 2015–2025**: dane.gov.pl, zbiór 163 (MF). API zwraca listę plików, a dane leżą w ZIP-ach z arkuszami XLS/XLSX (ZIP w ZIP-ie, nazwy w różnych kodowaniach, kolumny przesuwają się między latami). Arkusze: „ZESTAWIENIE OGÓLNE” (dochody, wydatki, deficyt) i „WYDATKI … WEDŁUG DZIAŁÓW” (wiersze a = plan, c = wykonanie; kwoty w kolumnie „Razem”, w tys. zł).
- **Dochody 2015–2025**: to samo archiwum, arkusz „DOCHODY … ZESTAWIENIE OGÓŁEM” (VAT, akcyza, CIT, PIT…; plan i wykonanie). Uwaga: to dochody *budżetu państwa*; udziały samorządów w PIT/CIT są poza nim (od 2025 dużo większe). „Przychody” w nomenklaturze MF to finansowanie (dług), nie podatki.
- **Skutki ustaw dla budżetu (OSR)**: każdy rządowy projekt w API Sejmu ma PDF (`{nr}.pdf`) z OSR. Pkt 6 „Wpływ na sektor finansów publicznych” to standardowa tabela: 10 lat, mln zł, dochody/wydatki/saldo × budżet państwa/JST/pozostałe. Czytelna przez `pdftotext -layout`. W `*-uzasadnienie.docx` tej tabeli nie ma. Tu powstanie porównanie „prognoza OSR a wykonanie”.
- **Wykonanie w trakcie roku**: gov.pl/web/finanse/szacunkowe-wykonanie-budzetu, tylko PDF-y (miesięczne szacunki).
- **Projekt na kolejny rok**: API Sejmu, druk „Rządowy projekt ustawy budżetowej na rok …”, załącznik `*-ustawa.docx`. Kwoty główne są w art. 1 (regex). Podział na działy jest tylko w PDF z załącznikami.

Aktualne finanse publiczne 2026 (Spec B, agregator): research w `docs/research/zrodla-finansow-publicznych-2026.md`. Na start: **Trezor API MF** (`trezor-api.mf.gov.pl/api/v1/sprawozdania-RB28`/`-RB27`; REST/JSON, bez klucza, wymaga `rok`, `miesiac`, `limit`, `page`; dane bardzo szczegółowe, ok. 119 tys. wierszy na miesiąc, wartości narastające od początku roku), zbiory MF na dane.gov.pl (szukać po instytucji MF = 13, nie wyszukiwarką) i Eurostat (dług i deficyt sektora GG, kwartalnie).

Do sprawdzenia (brak pewnego API, prawdopodobnie scraping lub pliki):
- **legislacja.gov.pl (RCL)**: projekty rządowe wraz z **OSR (Ocena Skutków Regulacji)**, czyli oficjalna prognoza skutków ustawy. Kluczowe dla funkcji „konsekwencje”.
- **NIK**: analizy wykonania budżetu (weryfikacja skutków po latach).
- **Senat**: poprawki do ustaw.
- **trybunal.gov.pl**: orzeczenia TK o zgodności z Konstytucją.

Zasady pracy ze źródłami:
- Zapisuj surowe odpowiedzi (z datą pobrania i URL), a analizy licz na tej kopii. Źródło może się zmienić, a analiza musi dać się odtworzyć.
- Synchronizacja przyrostowa, bez pobierania wszystkiego od nowa. Sejm: przez pole `changeDate`. ELI: pobierane są tylko akty, których brak w bazie, a własny akt ustawy do czasu wejścia w życie (świadomy skrót, `shortcut:` w `EliImport.fetch`).
- Kadencja Sejmu (`term10`) ma być parametrem, nie stałą: porównania sięgają wcześniejszych kadencji.
- Nie obciążaj API: limity zapytań, cache, `User-Agent` z nazwą projektu.

## Analiza AI

- Dostawca modelu jest wymienny (konektor): Anthropic Claude, Google Gemini albo model lokalny (np. Ollama). Jeden wspólny interfejs, wybór w konfiguracji.
- Każda analiza przechowuje: model i jego wersję, prompt, datę wygenerowania oraz ID aktu i jego wersję źródłową.
- Analiza **zawsze** podaje przepisy (artykuły), na których się opiera, i link do źródła. Bez podstawy w tekście nie ma tezy.
- W interfejsie analiza AI jest wyraźnie oznaczona jako generowana automatycznie, bez porady prawnej. Fakty (wynik głosowania, kwota w budżecie) oddzielone od interpretacji.
- Neutralność polityczna: opis skutków bez ocen partii i polityków. Głosowania pokazujemy jako dane.

## Stos technologiczny

Ustalone 2026-12-05 (POC, podział na moduły):
- **Backend**: Kotlin, Ktor, Exposed, Koin. Moduły Gradle (w `backend/`): `domain`, `persistence`, `import-core` (klient HTTP źródeł, zapis surowych odpowiedzi), `import-sejm`, `import-eli`, `import-budget`, `api`. Kontrakt OpenAPI generowany z opisu tras przez `ktor-openapi` (`io.github.smiley4.ktoropenapi`), kopia w `openapi/openapi.json`.
- **Frontend**: React 19, TypeScript, Vite, astryx (`@astryxdesign/core`, design system Mety, github.com/meta/astryx; nieskopowany `astryx` w npm to obcy pakiet), TanStack (moduły według potrzeb), react-hook-form.
- **Baza**: PostgreSQL 19 (obraz `postgres:19` dostępny).
- **Prototypy w Pythonie** (`prototypes/`) zostają jako punkt odniesienia i nie są dalej rozwijane.
- Do ustalenia: harmonogram pobierania (zależnie od źródła), parsowanie PDF (zewnętrzny `pdftotext` czy biblioteka JVM).

Repo: GitHub, `Haduin/panstwo-rp`.

## Konwencje

- Język interfejsu i treści: polski. Kod i nazwy w kodzie: angielski.
- Klucze API modeli tylko w zmiennych środowiskowych (`.env`, poza repozytorium).
- Najpierw warstwa danych (pobieranie i przechowywanie), potem analiza AI, na końcu interfejs.
- Każde zgłoszenie implementacyjne (od 2026-12-06 issue na GitHubie) robimy na osobnym feature branchu nazwanym od numeru issue: `#15` → `feature/15-<slug>`, odgałęzionym od `main` (albo od gałęzi blokującego zgłoszenia, gdy jej PR nie jest scalony: stos PR-ów). PR zawiera `Closes #<nr>`. Starsze zgłoszenia z `.scratch/` miały gałęzie `feature/NN-<slug>` od nazwy pliku. Nie commitujemy prac do `main` bezpośrednio. Każde zgłoszenie trafia do `main` przez pull request na GitHubie (`Haduin/panstwo-rp`, `gh pr create`), scalany merge commitem (squash wyłączony, bo psuje stosy PR-ów; historia zgłoszeń: `git log --first-parent main`). Po merge'u: `git switch main && git pull`, potem usuwamy lokalny branch zgłoszenia (`git branch -d feature/NN-<slug>`).
- Dokumentacja systemu dla człowieka w `docs/system/`: każde zgłoszenie implementacyjne w swoim PR dodaje notkę w `docs/system/zmiany/` i poprawia stronę obszaru, pisane prostym językiem (skill `humanizer`). Reguła: `docs/standards/global.md`. Bez wymuszenia w CI.

## Front: projekt i jakość

- Wygląd: propozycja A (urzędowo-spokojna), jedyne źródło decyzji w `docs/design/propozycja-a/` (zrzuty, `tokeny.css`, źródła makiet, notatka „co zostaje, czego unikać”).
- Po każdym nowym komponencie i każdej sekcji frontu: przegląd skillami Impeccable (`/impeccable audit`, potem `polish` lub `adapt`) i Taste Skill (`design-taste-frontend`), poprawki do skutku. Kryteria: zgodność z propozycją A, WCAG AA (kontrast, klawiatura, widoczny fokus, czytniki ekranu), responsywność od 360 px. Sprawdzenie w przeglądarce przez Playwright MCP (1280 i 390 px). Bez tego zadanie frontu nie jest skończone.

## MVP (ustalone 2026-12-04): rekordy ustaw z analizą prawno-budżetową

Widok projektów ustaw i ustaw podpisanych przez Prezydenta. Każdy rekord zawiera status, „na co wpływa” w prawie, wpływ na budżet i analizę AI.
Prototyp: `prototypes/ustawy/ustawy.py` (wynik w `ustawy.json` i `ustawy.html`).

Źródła rekordu (sprawdzone):
- Lista: `/sejm/term10/processes?documentType=projekt ustawy&limit=5000` (jedno zapytanie, ok. 1050 projektów).
- Status i daty: `/processes/{nr}`, drzewo `stages`; podpis to `stageType: PresidentSignature`; po publikacji proces ma pole `ELI`.
- Wpływ na prawo: ustawa opublikowana ma w ELI `references["Akty zmienione"]` (z datą wejścia w życie). Projekt: przywołania „Dz. U. z RRRR r. poz. N” w `{nr}-ustawa.docx`; obwieszczenie z tekstem jednolitym rozwiązujemy przez `references["Tekst jednolity dla aktu"]`. Zasięg zmiany: liczba „Akty wykonawcze” i „Orzeczenie TK” zmienianego aktu.
- Wpływ na budżet: OSR z `{nr}.pdf` (tylko projekty rządowe).

### TODO: MVP
- [ ] Analiza AI rekordu: wymienny dostawca, wejście = tekst projektu, uzasadnienie, OSR i tytuły zmienianych aktów; wyjście = streszczenie, kogo dotyczy, skutki prawne i budżetowe, z odwołaniem do artykułów.
- [ ] Wpływ na prawo na poziomie przepisów: które artykuły zmienianych ustaw się zmieniają (tekst projektu: „w art. X …”), a nie tylko które ustawy.
- [ ] Projekty bez `-ustawa.docx` (część poselskich) to tylko PDF; brak listy zmienianych aktów.
- [ ] Przypadki z prawdziwych danych dla statusu: weto, skierowanie do TK, ustawa ponownie uchwalona po wecie (reguły w `STATUS_RULES` mają `shortcut`).
- [ ] Przywołania Dz. U. w projekcie obejmują też akty tylko wspomniane, nie zmieniane.

## Koncepcja na później: „Aktualne prawo” jak historia gita

Szczegóły w `docs/koncepcja-prawo-jak-git.md`. W skrócie:
- Prawo to graf (akty, artykuły, wersje w czasie), a nie drzewo. Konstytucja to warstwa odniesienia (krawędzie DOTYCZY), nie korzeń.
- Nowelizacja = commit, tekst jednolity = tag, `main` = obowiązujące dziś, `develop` = podpisane, ale jeszcze nie w mocy, projekt ustawy = pull request (podpis Prezydenta = merge).
- Start od ostatniego tekstu jednolitego plus „Nowelizacje po tekście jednolitym” z ELI. Test: tekst jednolity n + nowelizacje = tekst jednolity n+1.
- Pierwszy eksperyment na jednej ustawie (VAT), prototyp na zwykłym gicie.

## TODO

### Parser OSR (skutki ustaw dla budżetu)
- [ ] Pobierać z API Sejmu rządowe projekty ustaw (`/sejm/term{N}/prints`, tytuł zaczyna się od „Rządowy projekt ustawy”); kadencja jako parametr.
- [ ] Ściągać PDF druku (`/prints/{nr}/{nr}.pdf`) i zamieniać na tekst przez `pdftotext -layout`.
- [ ] Znajdować sekcję „OCENA SKUTKÓW REGULACJI”, pkt 6 „Wpływ na sektor finansów publicznych”, i parsować tabelę: lata (0–10, nagłówek z rokiem), wiersze dochody/wydatki/saldo × budżet państwa/JST/pozostałe jednostki (np. NFZ), kwoty w mln zł, kolumna „Łącznie”.
- [ ] Zapisywać też tekst „Źródła finansowania” i „Dodatkowe informacje… założenia”, bo to kontekst dla analizy AI.
- [ ] Obsłużyć przypadki brzegowe: puste wiersze (brak skutków), OSR bez tabeli („projekt nie wpływa na…”), tabela łamana na dwie strony, starsze formaty OSR.
- [ ] Samokontrola: dla każdego wiersza suma lat = „Łącznie”; saldo = dochody − wydatki.
- [ ] Przetestować na kilku drukach (punkt startowy: nr 3136, akcyza na alkohol, sprawdzony ręcznie) i na projektach z poprzednich kadencji.
- [ ] Powiązać druk z ustawą uchwaloną (proces legislacyjny / ELI), bo OSR dotyczy projektu, a wersja uchwalona może się różnić (poprawki Sejmu i Senatu).
- [ ] Porównanie „prognoza OSR a wykonanie”: zestawić prognozę z wykonaniem dochodów/wydatków z MF (zbiór 163) dla właściwego podatku lub działu w kolejnych latach.

### Dane budżetowe
- [ ] Dochody samorządów (udziały w PIT/CIT), ustalone 2026-12-11. Sumy krajowe są już w Rb-27 (rozdziały 75621/75622/75623/75640/75634, kwoty ujemne): PIT i CIT brutto i udziały w #64; sektor JST razem ze zbioru 4315 w #29, sekcja „Samorządy” w #79. Dane per JST (3313/1878, Rb-27S z 872, GUS BDL, klucz TERYT) w #80. Fakty: research §3.5 i §3.8.
- [ ] Miesięczne szacunki wykonania z gov.pl (PDF) do bieżącego śledzenia roku.
- [ ] Podział projektu budżetu na działy (tylko PDF z załącznikami do druku).

## Standardy kodu

Spis w `docs/standards/INDEX.md`. Przed pracą w danym obszarze przeczytaj pasujący plik. Reguły to „Rób / Unikaj / Dlaczego”, a przegląd kodu (`/code-review`, oś Standards) sprawdza zgodność z nimi. Nową regułę dopisuje skill `update-standard`.

## Agent skills

### Issue tracker

Nowe zgłoszenia jako issues na GitHubie (`Haduin/panstwo-rp`, `gh issue`). Starsze (spec POC i zgłoszenia 01–13) zostają w `.scratch/` jako historia. See `docs/agents/issue-tracker.md`.

### Triage labels

Domyślne etykiety: needs-triage, needs-info, ready-for-agent, ready-for-human, wontfix. See `docs/agents/triage-labels.md`.

### Domain docs

Single-context: `GLOSSARY.md` i `docs/adr/` w katalogu głównym. See `docs/agents/domain.md`.
