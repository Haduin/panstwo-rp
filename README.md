# Państwo RP

**Prawo i finanse państwa prostym językiem.**

Co uchwalił Sejm, co podpisał Prezydent, od kiedy obowiązuje, które ustawy zmienia i ile ma kosztować budżet. Państwo RP zbiera te informacje z publicznych źródeł (Sejm, Dziennik Ustaw, Ministerstwo Finansów, GUS) i pokazuje je w jednym miejscu, tak żeby dało się je zrozumieć bez studiów prawniczych.

[![CI](https://github.com/Haduin/panstwo-rp/actions/workflows/ci.yml/badge.svg)](https://github.com/Haduin/panstwo-rp/actions/workflows/ci.yml)
[![Licencja: AGPL-3.0](https://img.shields.io/badge/licencja-AGPL--3.0-blue)](LICENSE)

> **Stan: wersja próbna (POC).** Działają lista ustaw i projektów z kadencji X Sejmu, przebieg prac, akty zmieniane, skutki dla budżetu z OSR oraz wykonanie budżetu państwa 2026. Analiza AI jest w planach.

| Ustawy i projekty | Szczegóły ustawy | Budżet państwa |
|---|---|---|
| ![Lista ustaw i projektów ustaw](docs/zrzuty/lista-ustaw.png) | ![Szczegóły ustawy: status, daty, przebieg prac](docs/zrzuty/szczegoly-ustawy.png) | ![Budżet państwa 2026: dochody, wydatki, deficyt](docs/zrzuty/budzet.png) |

## Po co to jest

Dane o państwie są publiczne, ale rozproszone i trudne w odbiorze. Głosowania są w API Sejmu, tekst ustawy w ELI, prognoza kosztów w PDF-ie z oceną skutków regulacji (OSR), a wykonanie budżetu w arkuszach Ministerstwa Finansów. Żeby odpowiedzieć na proste pytanie „co ta ustawa zmienia i ile kosztuje”, trzeba dziś przejrzeć kilka serwisów i kilkadziesiąt stron.

Chcemy, żeby każdy mógł:

- zobaczyć, na jakim etapie jest ustawa i jak głosował Sejm,
- sprawdzić, które przepisy się zmieniają i kogo to dotyczy,
- porównać prognozę kosztów z OSR z tym, co potem faktycznie wydano,
- śledzić dochody i wydatki państwa rok do roku.

## Zasady

- **Tylko źródła publiczne, z możliwością sprawdzenia.** Zapisujemy surowe odpowiedzi źródeł z datą pobrania, a każda liczba ma link do miejsca, z którego pochodzi.
- **Fakty osobno, interpretacja osobno.** Wynik głosowania czy kwota w budżecie to fakt. Streszczenie i opis skutków to interpretacja i tak jest oznaczona.
- **Neutralność polityczna.** Opisujemy przepisy i liczby, nie oceniamy partii ani polityków. Głosowania pokazujemy jako dane.
- **AI zawsze z podstawą w tekście.** Analiza generowana automatycznie musi wskazać artykuły, na których się opiera. Bez podstawy w przepisach nie ma tezy. To nie jest porada prawna.

## Źródła danych

| Źródło | Co daje |
|---|---|
| [API Sejmu](https://api.sejm.gov.pl/) | posiedzenia, głosowania, druki, procesy legislacyjne, posłowie |
| [API ELI](https://api.sejm.gov.pl/eli/) | akty z Dziennika Ustaw i Monitora Polskiego, odesłania, akty zmieniane |
| [Trezor API MF](https://trezor-api.mf.gov.pl/) | sprawozdania z wykonania budżetu (Rb-27, Rb-28) |
| [dane.gov.pl](https://dane.gov.pl/) | otwarte dane, w tym zbiory budżetowe MF |
| [GUS BDL](https://bdl.stat.gov.pl/) | statystyki do mierzenia skutków ustaw |
| [SAOS](https://www.saos.org.pl/) | orzeczenia sądów, w tym TK, SN i NSA |

Dane pochodzą z serwisów udostępniających informację publiczną i otwarte dane, na zasadach ponownego wykorzystywania informacji sektora publicznego. Teksty aktów prawnych nie podlegają prawu autorskiemu (art. 4 ustawy o prawie autorskim). Szczegóły i znane pułapki każdego źródła: [`CLAUDE.md`](CLAUDE.md) i [`docs/research/`](docs/research/).

## Jak pomóc

Nie trzeba być programistą. Przydadzą się:

- **Wszyscy:** jeśli jakiś opis jest niezrozumiały, [zgłoś to](https://github.com/Haduin/panstwo-rp/issues/new?template=niezrozumialy-opis.yml). Projekt ma tłumaczyć państwo na ludzki język, więc to najcenniejsza uwaga.
- **Prawnicy, ekonomiści, osoby od finansów publicznych:** sprawdzajcie dane i analizy, [zgłaszajcie błędy](https://github.com/Haduin/panstwo-rp/issues/new?template=blad-w-danych.yml), podpowiadajcie [źródła danych](https://github.com/Haduin/panstwo-rp/issues/new?template=zrodlo-danych.yml).
- **Programiści:** backend w Kotlinie (Ktor, Exposed), front w React i TypeScript, parsowanie PDF i arkuszy MF. Zacznij od zgłoszeń z etykietą [`good first issue`](https://github.com/Haduin/panstwo-rp/labels/good%20first%20issue) albo [`help wanted`](https://github.com/Haduin/panstwo-rp/labels/help%20wanted).
- **Projektanci i specjaliści od dostępności:** interfejs ma spełniać WCAG AA i działać od 360 px.

Pomysły i pytania: [Dyskusje](https://github.com/Haduin/panstwo-rp/discussions). Zasady współpracy: [`CONTRIBUTING.md`](CONTRIBUTING.md). Obowiązuje [kodeks postępowania](CODE_OF_CONDUCT.md).

### Projekt rozwijany z pomocą AI

Kod powstaje z pomocą agentów AI (Claude Code). Instrukcje dla agentów są w [`CLAUDE.md`](CLAUDE.md), skille w `.claude/` i `.skills/`, a historia wcześniejszych zgłoszeń w `.scratch/`. Zostawiamy je jawnie: dokumentują proces, a przy okazji opisują źródła danych. Każda zmiana i tak przechodzi przez pull request i przegląd.

## Mapa drogowa

1. **Ustawy i głosowania:** cykliczny import z Sejmu i ELI (jest).
2. **Wpływ na budżet:** OSR z druków rządowych (jest), porównanie prognozy z wykonaniem (w planach).
3. **Budżet:** wykonanie budżetu państwa (jest), sektor finansów publicznych, dług, samorządy (w toku).
4. **Analiza AI:** streszczenie ustawy, kogo dotyczy, skutki prawne i budżetowe, z odwołaniem do artykułów.
5. **Prawo jak historia gita:** nowelizacje jako commity, teksty jednolite jako tagi ([koncepcja](docs/koncepcja-prawo-jak-git.md)).

## Uruchomienie lokalne

### Wymagania

- Docker (z Compose)
- JDK 25 lub nowszy do uruchomienia Gradle; toolchain Java 25 Gradle znajduje sam (np. z SDKMAN)
- Node.js 22+ z corepack; raz: `corepack enable pnpm`
- `pdftotext` z poppler-utils (np. `apt install poppler-utils`): import i testy czytają nim OSR z PDF druków
- Do testów backendu działający Docker (Testcontainers uruchamia `postgres:19`)

### Start

Raz: `cp .env.example .env` i ustaw hasło (te same wartości w `POSTGRES_*` i `DB_*`).

```bash
db/up.sh                                    # baza PostgreSQL 19
(cd backend && ./gradlew :api:run)          # backend na :8080, migracje Flyway przy starcie
(cd web && pnpm install && pnpm dev)        # web na http://localhost:5173
```

`./gradlew :api:run` wczytuje zmienne z `.env`. Vite przekazuje `/api` do backendu.

### Import danych

Harmonogram w aplikacji uruchamia pełny import przyrostowo co noc o 3:00. Przy starcie aplikacji nic się nie importuje: pierwszy import uruchom ręcznie (tylko z `localhost`, działa w tle):

```bash
curl -X POST 'localhost:8080/api/import-runs?source=all&term=10&year=2026'    # Sejm, ELI i budżet po kolei; pierwszy raz kilkadziesiąt minut (limit Trezora)
curl -X POST 'localhost:8080/api/import-runs?source=sejm&term=10&year=2026'   # jedno źródło: sejm, mps, eli albo budget
curl -X POST 'localhost:8080/api/import-runs?source=mps&term=9'               # posłowie, kluby, komisje i głosowania kadencji 9 (pierwszy raz ok. 9,4 tys. zapytań)
curl 'localhost:8080/api/votings/10/67/63'                                     # głosowanie z wynikiem według klubów i głosami imiennymi
curl 'localhost:8080/api/votings/10?legislative=true&q=akcyz'                  # lista głosowań kadencji (filtry: sitting, legislative, q, page)
curl -X POST 'localhost:8080/api/import-runs?source=all&rederive=true'        # przeliczenie z zapisanych surowych odpowiedzi, bez zapytań do źródeł
curl localhost:8080/api/import-runs                                           # stan, liczba rekordów, błędy
curl 'localhost:8080/api/processes?q=akcyz'                                    # lista procesów
curl 'localhost:8080/api/processes?kind=project&status=vetoed'                 # projekty ustaw po statusie
curl localhost:8080/api/processes/10/3136                                      # etapy, głosowanie, ogłoszenie (ELI), akty zmieniane
curl localhost:8080/api/processes/10/3245                                      # projekt bez ELI: akty przywołane w tekście (niepotwierdzone)
```

## Testy

```bash
(cd backend && ./gradlew test)   # seam HTTP API na prawdziwym PostgreSQL 19 + walidacja względem OpenAPI
(cd web && pnpm test)            # Vitest: strony z podstawionymi odpowiedziami HTTP
(cd web && pnpm typecheck)
```

## Kontrakt API

Kontrakt powstaje z opisu tras w kodzie biblioteką `ktor-openapi` (`io.github.smiley4.ktoropenapi`). Backend wystawia go pod `/api/openapi.json`, a kopia leży w `openapi/openapi.json`. Testy sprawdzają, że każda odpowiedź zgadza się ze specem i że kopia jest aktualna. Po zmianie tras odśwież ją: `(cd backend && ./gradlew :api:test -PupdateOpenApi)`.
Klient TypeScript (`web/src/api/generated/`, poza repozytorium) generuje `pnpm generate:api`; `dev`, `build`, `test` i `typecheck` robią to same.

## Układ repozytorium

| Katalog | Zawartość |
|---|---|
| `backend/` | Gradle, moduły `domain`, `persistence`, `import-core`, `import-sejm`, `import-eli`, `import-budget`, `api` |
| `web/` | React 19, Vite, TanStack Query i Router, astryx |
| `openapi/` | kontrakt API |
| `prototypes/` | prototypy w Pythonie (punkt odniesienia, nierozwijane) |
| `docs/` | [opis działania systemu](docs/system/README.md), ADR, research, standardy kodu, projekt interfejsu, koncepcje |

## Licencja

Kod: [GNU AGPL-3.0](LICENSE). Możesz go używać, zmieniać i uruchamiać, także jako własny serwis, pod warunkiem że udostępnisz kod swojej wersji na tej samej licencji. Dane pochodzą ze źródeł publicznych wymienionych wyżej i podlegają ich warunkom.
