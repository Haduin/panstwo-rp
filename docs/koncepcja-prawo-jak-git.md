# Koncepcja: „Aktualne prawo” kompilowane jak historia gita

Status: pomysł na późniejszą fazę (po MVP rekordów ustaw). Zapisane 2026-12-04.
Pierwszy eksperyment: **jedna konkretna ustawa** (kandydat: ustawa o VAT, `DU/2004/535`).

## Pomysł (autor projektu)

Na podstawie Konstytucji i wszystkich ustaw **skompilować aktualne prawo**: wziąć akty i, nakładając kolejne różnice (nowelizacje), wygenerować obecną wersję. Tak jak w gicie: każdy commit to nowe prawo, a aktualna wersja leży na gałęzi.

Pierwotna intuicja: Konstytucja jako korzeń, a ustawy jako gałęzie drzewa.

## Uzupełnienia i propozycje (z dyskusji)

### 1. Graf zamiast drzewa
Drzewo nie pasuje, co sprawdziliśmy w danych ELI:
- Konstytucja ma w ELI tylko 2 akty zmieniające. Ma też 3526 „aktów wykonawczych”, ale to postanowienia i akty organów, a nie zwykłe ustawy. Ustawy formalnie nie wskazują, z którego artykułu Konstytucji wynikają.
- Powiązania są typu wiele-do-wielu: jedna nowelizacja zmienia kilkanaście ustaw (np. druk 3281: 15), a jedna ustawa ma setki nowelizacji.
- Drzewo nie ma czasu, a zmiana prawa to właśnie czas.

Hierarchię źródeł prawa (Konstytucja > ustawy > rozporządzenia) trzymamy jako **atrybut węzła**, a nie jako kształt struktury.

**Węzły:** akt (ELI, np. `DU/2009/11`), jednostka redakcyjna (art./ust./pkt), wersja jednostki (treść od–do).

**Krawędzie:**

| Krawędź | Źródło |
|---|---|
| ZMIENIA (z datą wejścia w życie) | ELI `references["Akty zmienione"]` |
| WYKONUJE (rozporządzenie → ustawa) | ELI „Akty wykonawcze”, „Podstawa prawna” |
| ODSYŁA DO | ELI „Odesłania” |
| UCHYLA | ELI „Akty uchylone” |
| ORZEKA O (TK → akt) | ELI „Orzeczenie TK” |
| TEKST JEDNOLITY DLA | ELI „Tekst jednolity dla aktu” |
| DOTYCZY art. X Konstytucji | brak w danych: z wyroków TK albo analiza AI z cytatem |

**Konstytucja jako warstwa odniesienia, nie rodzic:** każdy jej artykuł to węzeł (np. art. 64, prawo własności), a ustawy łączą się z nim krawędzią DOTYCZY. Wynik dla użytkownika: „ta ustawa dotyka prawa własności (art. 64) i zasady równości (art. 32)”.

Wzorce, na których się opieramy (bez pełnej implementacji): ELI (model dzieło → wersja → postać), Akoma Ntoso (struktura tekstu: artykuły, ustępy).

### 2. Mapowanie git → prawo

| Git | Prawo |
|---|---|
| repozytorium | system prawa |
| plik | ustawa (artykuły to sekcje) |
| commit | nowelizacja (autor = wnioskodawca, opis = tytuł, data = wejście w życie) |
| tag / release | tekst jednolity (obwieszczenie Marszałka) |
| `git blame` | która nowelizacja wprowadziła dane brzmienie |
| `git log` | historia zmian ustawy |
| checkout na dzień X | „jak brzmiało prawo w dniu X” |
| revert | wyrok TK uchylający przepis |
| amend / fixup | sprostowanie w Dz.U. |

**Gałęzie (spójne z MVP):**
- `main`: prawo obowiązujące dziś.
- `develop`: podpisane i opublikowane, ale jeszcze nie w mocy (vacatio legis).
- feature branch / **pull request**: **projekt ustawy**. Głosowania w Sejmie i poprawki Senatu to review, **podpis Prezydenta to merge**, weto to zamknięty PR.
- Rekord ustawy z MVP (`ustawy/ustawy.py`) staje się **widokiem PR-a**: diff artykułów oraz koszt dla budżetu z OSR.

### 3. Start od ostatniego tekstu jednolitego, nie od początku
Odtwarzanie od 1918 roku jest niepraktyczne: stare akty są w skanach, a długi łańcuch łatek kumuluje błędy. Zamiast tego:
1. Bierzemy **ostatni tekst jednolity** ustawy (migawka, odpowiednik tagu).
2. ELI przy obwieszczeniu ma `references["Nowelizacje po tekście jednolitym"]`. Sprawdzone: VAT, tekst jednolity `DU/2026/1263` z 1.09.2026, jedna nowelizacja po nim (`DU/2026/1446`).
3. Nakładamy tylko te nowelizacje i dostajemy aktualne prawo.

**Test automatyczny (wyrocznia):** tekst jednolity n + nowelizacje między nimi = tekst jednolity n+1. Tak sprawdzamy poprawność „kompilatora prawa” na danych historycznych, bez ręcznej weryfikacji.

### 4. Prototyp na zwykłym gicie
- Jedna ustawa = jeden plik Markdown, artykuły jako nagłówki.
- Jedna nowelizacja = jeden commit z datą wejścia w życie (`GIT_AUTHOR_DATE`/`GIT_COMMITTER_DATE`), commity w kolejności dat wejścia w życie.
- `git log`, `diff`, `blame` i porównanie dat dostajemy za darmo.
- Metadane (głosowania, OSR, status, krawędzie grafu) trzymamy obok w bazie.
- Docelowo, w Kotlinie: własny model wersji w PostgreSQL (tabele: akty, jednostki, wersje `od`/`do`, krawędzie; zapytania rekurencyjne). Bazę grafową (Neo4j) dodajemy dopiero, gdy zapytania grafowe staną się trudne.

## Trudne miejsca (gdzie analogia zgrzyta)
- **Dwie daty:** ogłoszenie i wejście w życie, a różne artykuły jednej nowelizacji wchodzą w różnych terminach. Jedna nowelizacja to często kilka commitów.
- **Nowelizacja nowelizacji:** zmiana przepisu, który jeszcze nie wszedł w życie (rebase commitu czekającego na `develop`).
- **Wyroki TK:** przepis traci moc bez zmiany tekstu, więc to flaga „nieobowiązujący”, a nie edycja.
- **Przepisy przejściowe:** stare i nowe brzmienie działają równolegle dla różnych spraw.
- **Odesłania:** zmiana jednej ustawy zmienia znaczenie innej bez zmiany jej tekstu (tu pomaga graf).

## Ograniczenia danych (sprawdzone)
- ELI nie udostępnia tekstów w HTML: rocznik 2025 Dz.U. ma 0 z 1900 aktów z `textHTML`, wszystko w PDF. Teksty trzeba wyciągać z PDF (`pdftotext -layout`) i dzielić na artykuły.
- Nie sprawdzone: jak regularne są formuły zmian („otrzymuje brzmienie”, „dodaje się”, „uchyla się”, „wyrazy X zastępuje się wyrazami Y”). To największe ryzyko.

## Plan eksperymentu (jedna ustawa)
1. Pobrać ostatni i przedostatni tekst jednolity ustawy o VAT (PDF z ELI) oraz nowelizacje między nimi.
2. Podzielić teksty jednolite na artykuły, ustępy i punkty, zapisać jako Markdown.
3. Napisać parser formuł zmian z nowelizacji, wyprowadzić z nich operacje na jednostkach (zastąp, dodaj, uchyl).
4. Zbudować repozytorium git: commit 0 = przedostatni tekst jednolity, kolejne commity = nowelizacje w kolejności wejścia w życie.
5. Test: wynik ma się zgadzać z ostatnim tekstem jednolitym. Raport rozbieżności to lista przypadków do obsłużenia.
6. Po udanym teście: nałożyć nowelizacje po ostatnim tekście jednolitym, co daje „aktualne prawo” i `develop` z przyszłymi zmianami.

Później: graf aktów z ELI (zaczynając od Konstytucji i obowiązujących ustaw) i krawędzie DOTYCZY do artykułów Konstytucji.
