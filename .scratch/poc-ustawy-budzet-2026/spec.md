# Spec A: POC Państwo RP (ustawy i budżet państwa 2026)

Status: ready-for-agent

## Problem Statement

Obywatel, który chce zrozumieć, co dzieje się w polskim prawie i finansach państwa, musi dziś przeglądać kilka oficjalnych serwisów (Sejm, ISAP/ELI, Ministerstwo Finansów). Każdy ma własny format, żargon i strukturę. Nie da się w jednym miejscu zobaczyć:
- jakie projekty ustaw są w toku, a jakie ustawy podpisał Prezydent;
- gdzie dany projekt ustawy utknął;
- które akty prawne ustawa zmienia i od kiedy;
- ile ustawa ma kosztować według rządu;
- jak wygląda budżet państwa na ten rok i jego bieżące wykonanie.

Autor projektu ma prototypy w Pythonie, które dowodzą, że dane są dostępne. Brakuje jednak docelowej aplikacji (Kotlin + React), która pobiera je cyklicznie, przechowuje i pokazuje.

## Solution

Działający lokalnie POC aplikacji webowej z trzema ekranami na prawdziwych danych z 2026 roku:
- **Lista** procesów legislacyjnych z aktywnością w 2026, rozdzielona na *projekty ustaw* i *ustawy*.
- **Szczegóły rekordu**:
  - wizualny graf przebiegu procesu (etapy);
  - wynik głosowania nad całością;
  - akty zmieniane i akty przywołane;
  - tabela OSR ze skutkami dla finansów publicznych;
  - sekcja „Analiza AI” oznaczona jako niedostępna.
- **Budżet państwa 2026**: plan po zmianach i wykonanie (dochody, wydatki, deficyt), wykonanie narastające miesiąc po miesiącu, dochody według źródeł i wydatki według działów.

Dane są pobierane automatycznie raz na dobę z API Sejmu, ELI i Trezor API Ministerstwa Finansów. Wygląd aplikacji opiera się na własnym motywie, który autor wybiera spośród propozycji wygenerowanych w Claude albo Google Stitch.

## User Stories

### Lista i przeglądanie
1. Jako obywatel chcę zobaczyć listę procesów legislacyjnych z aktywnością w 2026, żeby wiedzieć, co się dzieje w prawie w tym roku.
2. Jako obywatel chcę przełączać się między zakładkami *Projekty ustaw* i *Ustawy*, żeby oddzielić propozycje od prawa już podpisanego przez Prezydenta.
3. Jako obywatel chcę filtrować projekty ustaw po statusie projektu, żeby zobaczyć np. tylko te, które czekają u Prezydenta.
4. Jako obywatel chcę wyszukiwać po tytule, żeby szybko znaleźć ustawę, o której słyszałem.
5. Jako obywatel chcę widzieć przy każdym rekordzie numer druku, wnioskodawcę (rząd, posłowie, Senat, Prezydent, obywatele, komisja) i najważniejsze daty, żeby ocenić rekord bez otwierania szczegółów.
6. Jako obywatel chcę widzieć przy ustawie, czy już obowiązuje, czy czeka na wejście w życie, żeby wiedzieć, czy zmiana mnie już dotyczy.
7. Jako obywatel chcę, żeby projekt zawetowany przez Prezydenta był widoczny jako projekt ustawy ze statusem *weto*, a nie jako ustawa, żeby nie wprowadzał mnie w błąd.
8. Jako obywatel chcę, żeby projekt z 2025 podpisany w 2026 też był na liście, bo w tym roku coś się z nim wydarzyło.

### Szczegóły rekordu
9. Jako obywatel chcę zobaczyć przebieg procesu legislacyjnego jako wizualny graf etapów, żeby od razu zrozumieć, przez co przeszedł projekt i gdzie jest teraz.
10. Jako obywatel chcę widzieć w grafie powroty i rozgałęzienia (ponowne skierowanie do komisji, poprawki Senatu, ponowne głosowanie po wecie), bo proces nie zawsze jest liniowy.
11. Jako obywatel chcę widzieć datę każdego etapu, żeby wiedzieć, jak długo trwały prace.
12. Jako obywatel chcę zobaczyć wynik głosowania nad całością (za, przeciw, wstrzymujący się), żeby wiedzieć, jakie było poparcie.
13. Jako obywatel chcę zobaczyć listę aktów zmienianych przez ustawę razem z dniem wejścia w życie każdej zmiany, żeby wiedzieć, co dokładnie się zmienia i od kiedy.
14. Jako obywatel chcę widzieć przy projekcie ustawy listę aktów przywołanych w jego tekście, wyraźnie oznaczoną jako niepotwierdzona, żeby mieć orientację, czego projekt może dotyczyć, zanim zostanie ogłoszony.
15. Jako obywatel chcę widzieć przy każdym akcie zmienianym jego zasięg (liczba aktów wykonawczych i orzeczeń TK), żeby ocenić, jak szeroko zmiana się rozchodzi.
16. Jako obywatel chcę przejść z aktu do jego strony w ISAP, żeby przeczytać oficjalny tekst.
17. Jako obywatel chcę zobaczyć tabelę OSR z prognozowanymi skutkami dla finansów publicznych w kolejnych latach (dochody, wydatki, saldo), żeby wiedzieć, ile ustawa ma kosztować lub przynieść według rządu.
18. Jako obywatel chcę widzieć sumę skutków OSR z całego okresu, żeby mieć jedną liczbę do porównań.
19. Jako obywatel chcę, żeby było jasno napisane, że OSR to prognoza rządu z projektu, a nie wykonanie, żeby nie pomylić obietnicy z faktem.
20. Jako obywatel chcę zobaczyć informację, że OSR nie jest dostępny (projekt nierządowy albo brak tabeli), zamiast pustego miejsca.
21. Jako obywatel chcę widzieć sekcję „Analiza AI” oznaczoną jako „wkrótce”, żeby wiedzieć, że ta funkcja jest planowana.
22. Jako obywatel chcę przejść do oficjalnej strony procesu w Sejmie, żeby sprawdzić źródło.
23. Jako obywatel chcę widzieć, kiedy dane rekordu zostały ostatnio pobrane, żeby ocenić ich aktualność.

### Budżet państwa 2026
24. Jako obywatel chcę zobaczyć kafle z dochodami, wydatkami i deficytem budżetu państwa na 2026, plan i wykonanie, żeby szybko ocenić stan finansów.
25. Jako obywatel chcę wiedzieć, za jaki miesiąc są najnowsze dane wykonania, żeby rozumieć, że wykonanie jest częściowe.
26. Jako obywatel chcę zobaczyć wykres wykonania dochodów i wydatków narastająco miesiąc po miesiącu na tle planu, żeby widzieć tempo realizacji budżetu.
27. Jako obywatel chcę zobaczyć dochody według źródeł (VAT, akcyza, CIT, PIT i pozostałe), żeby wiedzieć, skąd państwo bierze pieniądze.
28. Jako obywatel chcę zobaczyć wydatki według działów, plan i wykonanie, żeby wiedzieć, na co państwo wydaje.
29. Jako obywatel chcę, żeby plan był opisany jako „plan po zmianach”, żeby nie pomylić go z kwotami z pierwotnej ustawy budżetowej.
30. Jako obywatel chcę widzieć dokładne kwoty po najechaniu na element wykresu i mieć dostęp do tabeli z danymi, żeby nie polegać tylko na kształcie wykresu.

### Pobieranie danych (operator)
31. Jako operator chcę, żeby dane z Sejmu, ELI i Trezora pobierały się automatycznie raz na dobę, żeby serwis był aktualny bez mojej pracy.
32. Jako operator chcę, żeby nocne pobieranie z Sejmu było przyrostowe (tylko procesy ze zmienionym `changeDate`), żeby nie obciążać API.
33. Jako operator chcę ręcznie uruchomić pierwszy, pełny import przez endpoint, żeby ciężki import nie startował przy każdym uruchomieniu aplikacji.
34. Jako operator chcę ręcznie uruchomić import wybranego źródła, żeby szybko odświeżyć dane po zmianie parsera.
35. Jako operator chcę, żeby jeden zepsuty rekord nie przerywał całego importu, żeby błąd w jednym druku nie blokował reszty.
36. Jako operator chcę widzieć listę przebiegów importu (źródło, start, koniec, liczba rekordów, błędy), żeby zauważyć, gdy źródło zmieni format.
37. Jako operator chcę, żeby import przestrzegał limitów zapytań (np. Trezor: 200 na minutę), żeby nie zostać zablokowanym.
38. Jako operator chcę, żeby import z Trezora rozpoznawał brak danych za nowy miesiąc (odpowiedź 204) jako „jeszcze nie opublikowano”, a nie jako błąd.
39. Jako operator chcę, żeby każda surowa odpowiedź źródła była zapisana z adresem URL i czasem pobrania, żeby dane i przyszłe analizy dało się odtworzyć.
40. Jako operator chcę móc przeliczyć dane domenowe z zapisanych surowych odpowiedzi bez ponownego pobierania, żeby poprawka parsera nie wymagała obciążania źródeł.
41. Jako operator chcę, żeby proces, który dostał adres ELI, automatycznie dociągnął akty zmieniane z datami wejścia w życie, żeby ustawa po ogłoszeniu miała pełne dane.

### Wygląd i standard
42. Jako autor projektu chcę wygenerować trzy propozycje kolorystyki i układu w Claude albo Stitch i wybrać jedną, żeby aplikacja miała spójny, świadomie wybrany styl.
43. Jako autor projektu chcę, żeby wybrana propozycja była zapisana w repo jako jedno miejsce przekazania decyzji projektowych, żeby agent implementował zgodnie z nią.
44. Jako autor projektu chcę, żeby motyw aplikacji był własnym motywem astryx, a nie gotowym motywem z biblioteki, żeby wygląd był w pełni mój.
45. Jako autor projektu chcę, żeby wszystkie komponenty, także własne (graf etapów, wykresy), korzystały z tego samego motywu, żeby aplikacja wyglądała jednolicie.

### Rozwój
46. Jako deweloper chcę uruchomić całość lokalnie trzema poleceniami (baza w Dockerze, backend, frontend), żeby szybko zacząć pracę.
47. Jako deweloper chcę mieć kontrakt API w jednym pliku OpenAPI, z którego generowany jest klient TypeScript, żeby frontend i backend nie rozjeżdżały się, a przyszła aplikacja mobilna miała gotowy kontrakt.
48. Jako deweloper chcę, żeby test kontraktowy sprawdzał każdą odpowiedź backendu względem specyfikacji OpenAPI, żeby zmiana backendu bez zmiany kontraktu była wykryta.
49. Jako deweloper chcę, żeby testy nigdy nie odpytywały zewnętrznych API na żywo, tylko korzystały z nagranych odpowiedzi, żeby były szybkie i powtarzalne.
50. Jako deweloper chcę, żeby elementy spoza POC (analiza AI, dane historyczne) były widocznie oznaczone jako TODO, żeby nikt nie wziął ich za błąd.

## Implementation Decisions

### Język domeny
- Terminologia według `GLOSSARY.md`:
  - **proces legislacyjny**: identyfikowany numerem druku;
  - **projekt ustawy**: przed podpisem Prezydenta, także po wecie;
  - **ustawa**: po podpisie Prezydenta. Ma daty podpisu, ogłoszenia i wejścia w życie, nie ma statusu;
  - **etap**, **status projektu**, **wejście w życie**;
  - **akt prawny**, **akt zmieniany** (potwierdzony w ELI), **akt przywołany** (z tekstu projektu, niepotwierdzony);
  - **budżet państwa** (nie mylić z *finansami publicznymi*);
  - **dochody** (nie *przychody*).
- Statusy projektu: *w Sejmie*, *w Senacie*, *uchwalony, czeka na Prezydenta* (do 2026-12-06: *uchwalony przez Sejm*; API Sejmu nie ma etapu przekazania do Senatu, więc po III czytaniu projekt jest od razu w Senacie), *u Prezydenta*, *weto*, *skierowany do TK*, *odrzucony*. Status jest wyliczany z drzewa etapów, nie zapisywany ręcznie.
- Ustawa w UI dostaje etykietę wyliczaną z dat: „czeka na wejście w życie” albo „obowiązuje”.

### Zakres danych
- Procesy legislacyjne: projekty ustaw z 10. kadencji, w których jakikolwiek etap ma datę w 2026. Kadencja i rok są parametrami, nie stałymi.
- Budżet państwa 2026:
  - sprawozdania Rb-27 (dochody) i Rb-28 (wydatki) z Trezor API;
  - miesięcznie, w pełnej szczegółowości (część, dział, rozdział, paragraf, dysponent);
  - kolumna `plan` = plan po zmianach;
  - wartości narastające od początku roku.

### Architektura backendu
- Kotlin, Ktor, Exposed, Koin; toolchain Java 25 LTS; Gradle z wrapperem; budowa wielomodułowa.
- Moduły i odpowiedzialności:
  - **`domain`**: pojęcia ze słownika i reguły domenowe, w tym wyliczanie statusu projektu z drzewa etapów i etykiety ustawy z dat. Bez zależności od bazy i HTTP.
  - **`persistence`**: schemat i dostęp do PostgreSQL przez Exposed, migracje Flyway (wersjonowane pliki SQL), widoki SQL z podsumowaniami budżetu.
  - **`import-sejm`**: lista procesów, szczegóły procesu z drzewem etapów, druki, wynik głosowania nad całością, PDF druku z OSR, DOCX z tekstem projektu (akty przywołane).
  - **`import-eli`**: dla procesu z adresem ELI: dane ustawy (Dz. U., ogłoszenie) i akty zmieniane z datami wejścia w życie. Zasięg aktu: liczba aktów wykonawczych i orzeczeń TK. Obwieszczenie z tekstem jednolitym rozwiązywane do aktu bazowego.
  - **`import-budget`**: Trezor API, Rb-27 i Rb-28 dla 2026, miesiąc po miesiącu.
  - **`api`**: aplikacja Ktor z endpointami REST, harmonogramem importu, konfiguracją Koin i uruchamianiem migracji.
- Import ma dwa kroki, zgodnie z ADR-0001:
  1. pobierz i zapisz surową odpowiedź ze źródłem, URL i czasem pobrania;
  2. wyprowadź z niej dane domenowe.
  Krok 2 da się uruchomić ponownie bez kroku 1.
- Harmonogram działa w procesie aplikacji `api` (korutyny), raz na dobę w nocy. Pierwszy pełny import i import pojedynczego źródła uruchamia się ręcznie z endpointu, a nie przy starcie aplikacji. Moduły `import-*` są bibliotekami, więc da się je później wydzielić do osobnego workera.
- Klient HTTP do źródeł ma wymienny silnik. To punkt podstawienia nagranych odpowiedzi w testach. Wysyła `User-Agent` z nazwą projektu i przestrzega limitów zapytań źródła.
- Parsowanie PDF (OSR) przez zewnętrzne `pdftotext -layout` za interfejsem w kodzie, żeby dało się je wymienić. Parsowanie DOCX przez odczyt XML z archiwum.
- Pojedynczy błąd rekordu jest logowany w przebiegu importu i nie przerywa importu. Odpowiedź 204 z Trezora oznacza „miesiąc jeszcze nieopublikowany”.

### Schemat danych (opis)
- **Surowe odpowiedzi**: źródło, URL, czas pobrania, typ treści, treść (`jsonb` dla JSON, bajty dla PDF/DOCX).
- **Proces legislacyjny**: numer druku, kadencja, tytuł, opis, wnioskodawca, pilność, adres ELI (gdy jest), daty kluczowe, link do strony Sejmu, czas ostatniego pobrania.
- **Etap**: drzewo (powiązanie z etapem nadrzędnym), data, typ, nazwa, decyzja, numer druku, wynik głosowania (za, przeciw, wstrzymujący się), jeśli to głosowanie.
- **Akt prawny**: adres ELI, tytuł, status w ELI, liczba aktów wykonawczych, liczba orzeczeń TK, link do ISAP.
- **Relacja „zmienia”**: proces → akt prawny, z dniem wejścia w życie.
- **Relacja „przywołuje”**: proces → akt prawny, bez daty.
- **OSR**: proces, lata, wiersze (dochody, wydatki, saldo; budżet państwa, JST, pozostałe jednostki) w mln zł, kolumna „Łącznie”, surowy tekst sekcji jako kontekst.
- **Pozycja budżetu**: rodzaj sprawozdania (Rb-27/Rb-28), rok, miesiąc, część, dział, rozdział, paragraf, dysponent, plan, wykonanie.
- **Widoki SQL** dla budżetu: sumy miesięczne (dochody, wydatki, deficyt), dochody według źródeł, wydatki według działów.
- **Przebieg importu**: źródło, tryb (nocny/ręczny), start, koniec, liczba rekordów, lista błędów.

### Kontrakt API
- Specyfikacja OpenAPI powstaje z opisu tras w kodzie Ktor biblioteką `ktor-openapi` (`io.github.smiley4.ktoropenapi`), zmiana z 2026-12-05 (wcześniej: ręcznie pisany dokument).
- Backend wystawia spec pod `/api/openapi.json`; kopia w `openapi/openapi.json` jest wejściem do generowania klienta TypeScript i jest sprawdzana testem (musi być równa specowi z tras).
- Backend pisany ręcznie, bez generowanego szkieletu serwera.
- Klient TypeScript generowany przez `openapi-generator` w wariancie `typescript-fetch`.
- Endpointy (REST/JSON, tylko odczyt, poza wyzwalaczami importu):
  - lista procesów z filtrem: rodzaj (projekty ustaw / ustawy), status projektu, wyszukiwanie po tytule;
  - szczegóły procesu: drzewo etapów, głosowanie, akty zmieniane i przywołane, OSR;
  - budżet państwa 2026: podsumowanie, przebieg miesięczny, dochody według źródeł, wydatki według działów, najnowszy dostępny miesiąc;
  - przebiegi importu: lista ostatnich;
  - wyzwalacz importu: pełny lub dla wybranego źródła.
- Brak logowania: POC jest publicznym podglądem do odczytu. Wyzwalacze importu są dostępne tylko lokalnie.

### Frontend
- React 19, TypeScript, Vite, pnpm (przez corepack). TanStack: Query do danych, Router do nawigacji, Table do tabel; inne moduły, gdy będą potrzebne. react-hook-form jako zależność (formularze filtrów).
  - Odstępstwo w POC (2026-12-06, po przeglądzie): tabele to `Table` z astryx albo zwykła `<table>`, a filtry listy to stan w adresie strony (`useState` + parametry trasy). TanStack Table i react-hook-form wejdą, gdy pojawi się sortowanie i filtrowanie tabel albo formularz z walidacją.
- astryx (`@astryxdesign/core`) jako design system.
- **Własny motyw astryx** tworzony przez `@astryxdesign/cli` (`astryx docs theme`) na podstawie wybranej propozycji projektowej. Motyw to warstwa zmiennych CSS. Komponenty własne korzystają z tych samych zmiennych.
- Wykresy: `@astryxdesign/charts` przypięty do dokładnej wersji canary (brak stabilnego wydania). Recharts jako plan awaryjny, gdy canary okaże się niestabilny.
- Trzy ekrany: lista, szczegóły z wizualnym grafem przebiegu procesu (statusy pokazane jako graf etapów, nie kolorowe etykiety), budżet państwa 2026.
- Interfejs po polsku. Analiza AI widocznie oznaczona jako „wkrótce”, dane historyczne jako niedostępne.

### Proces projektowy UI
- Zgłoszenie dla człowieka (`ready-for-human`): autor generuje trzy propozycje kolorystyki i układu ekranów w Claude albo Google Stitch, wybiera jedną i zapisuje ją w repo w katalogu z dokumentacją projektową (zrzuty i eksport: kolory, fonty, odstępy, zaokrąglenia). To jedyne miejsce przekazania decyzji projektowych do kodu.
- Agent tworzy na tej podstawie własny motyw astryx i dostosowuje komponenty tam, gdzie motyw nie wystarcza.
- Implementacja ekranów jest zablokowana przez to zgłoszenie. Backend, import i kontrakt API na nie nie czekają.

### Kolejność prac
1. Szkielet repo (moduły backendu, aplikacja web, baza w Dockerze), migracje.
2. Importy: Sejm, ELI, Trezor.
3. Specyfikacja OpenAPI i endpointy z testem kontraktowym.
4. Projekt UI (człowiek).
5. Motyw i ekrany.

### Środowisko lokalne
- Kompozycja Dockera z PostgreSQL 19 (obraz `postgres:19`). Backend i frontend uruchamiane lokalnie (Gradle, Vite).
- Konfiguracja przez zmienne środowiskowe, plik `.env` poza repozytorium.
- Prototypy w Pythonie zostają jako punkt odniesienia i nie są rozwijane.

## Testing Decisions

- **Dobry test** sprawdza zachowanie widoczne z zewnątrz (odpowiedź API, to, co widzi użytkownik), a nie szczegóły implementacji. Refaktoryzacja wnętrza nie może psuć testów.
- **Seam 1, główny: HTTP API backendu.** Test podstawia nagrane odpowiedzi źródeł, uruchamia import przez wyzwalacz i odpytuje endpointy na prawdziwym PostgreSQL 19 w Testcontainers. Jeden test obejmuje import, zapis surowej kopii, wyprowadzenie danych domenowych, widoki SQL i API. JUnit 5.
- **Test kontraktowy na seamie 1:** każda odpowiedź endpointu jest walidowana względem dokumentu OpenAPI.
- **Punkt podstawienia: wymienny silnik klienta HTTP do źródeł.** Nagrane odpowiedzi to prawdziwe pliki z API:
  - druki 3136 (ustawa podpisana, OSR z dochodami) i 3137 (ustawa podpisana, OSR ze skutkami ujemnymi);
  - co najmniej jeden projekt bez adresu ELI z aktami przywołanymi;
  - jeden miesiąc z Trezora (Rb-27 i Rb-28, próbka);
  - odpowiedź 204 dla nieopublikowanego miesiąca.
  `pdftotext` w testach jest prawdziwy, bez podstawienia.
- **Seam 3: czysta funkcja w module `domain`**, która wylicza status projektu z drzewa etapów oraz etykietę ustawy z dat. Pokrywa przypadki rzadkie w nagraniach: weto, skierowanie do TK, ponowne uchwalenie po wecie, odrzucenie, ponowne skierowanie do komisji.
- **Ponowne wyprowadzenie danych:** test sprawdza, że przeliczenie danych domenowych z zapisanych surowych odpowiedzi daje ten sam wynik bez żadnych zapytań do źródeł (ADR-0001).
- **Seam 4, frontend: ekran jako całość w Vitest.** Strona jest renderowana z wygenerowanym klientem API i podstawionymi odpowiedziami HTTP opartymi na przykładach z OpenAPI. Testy sprawdzają listę i zakładki, filtr statusu, wyszukiwanie, graf etapów, sekcje aktów i OSR, kafle i tabele budżetu oraz oznaczenia TODO.
- **Wcześniejsze rozwiązania:** w repo nie ma jeszcze testów. Wzorcem zachowania są prototypy Pythona w `prototypes/`: parsowanie OSR, rozwiązywanie obwieszczeń do aktu bazowego, samokontrole sum budżetu. Testy powinny odtworzyć ich sprawdzone wyniki, np. OSR druku 3136: dochody +18 000 mln zł łącznie.

## Out of Scope

- **Analiza AI** rekordów: sekcja w UI oznaczona jako „wkrótce”.
- **Dane historyczne**: procesy bez aktywności w 2026, wcześniejsze kadencje, budżet sprzed 2026. Oznaczone jako TODO.
- **Pierwotny plan z ustawy budżetowej 2026**: brak w Trezor API, tylko XLSX na dane.gov.pl.
- **Finanse publiczne poza budżetem państwa** (dług, deficyt sektora GG, FUS, NFZ, BGK, samorządy, Eurostat): Spec B, na podstawie researchu w `docs/research/`.
- **Głosowania według klubów i posłów**: w POC tylko wynik głosowania nad całością.
- **Wpływ na poziomie artykułów** (które artykuły aktu zmienianego się zmieniają) i **koncepcja „prawo jak git”** (`docs/koncepcja-prawo-jak-git.md`).
- **Porównanie „prognoza OSR a wykonanie”**.
- Logowanie użytkowników, wdrożenie na serwer, aplikacja mobilna, zdalne repozytorium.
- Osobny proces-worker do importu.

## Further Notes

- Źródła i ich sprawdzone pułapki są w `CLAUDE.md`:
  - Trezor wymaga parametrów `rok`, `miesiac`, `limit` i `page`;
  - wartości w Trezorze są narastające;
  - wyszukiwarka dane.gov.pl jest zawodna;
  - teksty aktów w ELI są tylko w PDF.
- Reguły statusu w prototypie opierają się na polskich nazwach etapów i mają znaczniki `shortcut`. W Kotlinie warto oprzeć je na polu `stageType` z API (np. `PresidentSignature`, `SenatePosition`, `ToPresident`). Tam, gdzie typu brakuje, zostaje nazwa etapu.
- astryx charts nie ma stabilnego wydania. Wersję canary trzeba przypiąć dokładnie i sprawdzić przy pierwszym ekranie budżetu.
- Pierwszy pełny import obejmie kilkaset procesów z PDF-ami i ok. 1 mln wierszy budżetu na 2026. Musi przestrzegać limitów Trezora (200 zapytań na minutę, 5000 na godzinę).
- ADR-0001: surowe odpowiedzi źródeł są źródłem prawdy.
