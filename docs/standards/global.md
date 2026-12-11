# Zasady ogólne

### Język: treść po polsku, kod po angielsku

**Rób:** nazwy w kodzie (klasy, funkcje, kolumny, ścieżki API) po angielsku; komunikaty dla użytkownika, opisy w OpenAPI, KDoc i komentarze po polsku; terminy domenowe według `GLOSSARY.md`.
**Unikaj:** mieszania języków w jednej nazwie (`fetchDruk`) i synonimów spoza słownika.
**Dlaczego:** interfejs i treści są polskie, a kod ma być czytelny dla narzędzi i bibliotek.

### Komentarz tylko o tym, „dlaczego”

**Rób:** jedna linia przy decyzji, której kod nie pokazuje (np. `connectionTimeout = 5_000 // health check ma odpowiedzieć 503 szybko`).
**Unikaj:** komentarzy powtarzających kod i komentarzy-nagłówków.
**Dlaczego:** komentarz „co” starzeje się szybciej niż kod.

### Świadomy skrót oznaczony `shortcut:`

**Rób:** `// shortcut: <ograniczenie>, <kiedy to zmienić>` przy każdym uproszczeniu ze znanym limitem.
**Unikaj:** ukrytych uproszczeń i TODO bez warunku.
**Dlaczego:** `/ponytail-debt` zbiera te komentarze w listę długu.

### Najmniejsza kompletna zmiana

**Rób:** użyj tego, co już jest w repo (np. `RawFetcher`, `escapeLike`, `Problem`), potem biblioteki standardowej i zainstalowanych zależności.
**Unikaj:** abstrakcji, opcji i konfiguracji „na zapas”; nowej zależności dla kilku linii.
**Dlaczego:** POC ma rosnąć zgłoszeniami, nie warstwami.

### Kadencja i rok jako parametry

**Rób:** `term` i `year` przekazywane z wywołania (domyślne wartości tylko na brzegu, np. w trasie).
**Unikaj:** `term10` lub bieżącego roku wpisanych na sztywno w logice.
**Dlaczego:** porównania sięgają wcześniejszych kadencji.

### Jedno zgłoszenie, jeden branch, jeden PR

**Rób:** `feature/NN-<slug>` od `main` (nazwa od numeru issue), scalenie przez PR merge commitem (squash jest wyłączony w ustawieniach repo i w rulesecie `main`); historię zgłoszeń czytaj przez `git log --first-parent main`.
**Unikaj:** commitów prosto do `main`; squasha i rebase'a przy scalaniu.
**Dlaczego:** każda zmiana ma ślad i przegląd, a merge commit zostawia oryginalne commity, więc PR-y ze stosu (zbudowane na nieskalonej gałęzi) scalają się bez konfliktów.

### Zgłoszenie dopisuje dokumentację systemu dla człowieka

**Rób:** w tym samym PR dodaj notkę `docs/system/zmiany/<nr>-<slug>.md` (co się zmieniło, co to daje czytelnikowi, nowe połączenia danych, czego nie zrobiono, link do PR; po scaleniu jej nie zmieniasz) i popraw stronę obszaru w `docs/system/` tak, żeby opisywała stan po zmianie. Tekst przepuść przez skill `humanizer`. Zmiana bez wpływu na działanie systemu (refaktor, testy, sama dokumentacja) notki nie potrzebuje.
**Unikaj:** nazw klas, tabel i plików oraz opisu implementacji w tej dokumentacji; wpisów do jednego wspólnego pliku zmian.
**Dlaczego:** człowiek ma się dowiedzieć, co system dziś robi i jak łączą się dane, bez czytania kodu; osobne notki nie dają konfliktów między równoległymi gałęziami.
