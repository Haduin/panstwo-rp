# Rozbudowa: sektor finansów publicznych poza budżetem państwa (stan na 2026-12-07)

Research do pytania: jak pokazać pieniądze publiczne, które nie przechodzą przez budżet państwa (NFZ, FUS, KRUS, fundusze BGK, samorządy), i co z tego da się zbudować na obecnym kodzie. Uzupełnia [`zrodla-finansow-publicznych-2026.md`](zrodla-finansow-publicznych-2026.md) (dalej: **research z 2026-12-05**). Tamtych ustaleń tu nie powtarzam, tylko się do nich odwołuję (np. „R05 §3.6”).

Zapytania wykonano 2026-12-07 przez `curl` z nagłówkiem `User-Agent: panstwo-rp-research/0.1`. Oznaczenia:
- **[sprawdzone]**: wynik z prawdziwej odpowiedzi (kod HTTP, liczby z pobranego pliku).
- **[z dokumentu]**: przeczytane w pobranym tekście ustawy lub PDF, bez osobnej weryfikacji liczb.
- **niezweryfikowane**: wiedza ogólna albo wniosek, bez potwierdzenia zapytaniem.

Kwoty z arkusza MF „szeregi czasowe” (dane.gov.pl, zbiór 4315, plik z 2026-11-02) to sumy czterech kwartałów 2025 r. policzone lokalnie z pobranego XLSX.

## 1. Podsumowanie

- **Budżet państwa to mniej niż połowa sektora.** Eurostat (`gov_10a_main`, 2025) podaje wydatki sektora GG 1 991,2 mld zł. Suma podsektorów to 2 403,1 mld zł: centralny 1 109,8, samorządowy 579,4, fundusze zabezpieczenia społecznego 713,9. Różnica 411,9 mld zł to przepływy wewnątrz sektora. Pokazuje, jak duże jest ryzyko podwójnego liczenia przy prostym sumowaniu **[sprawdzone]**.
- **NFZ żyje głównie ze składki, a nie z budżetu.** W 2025 r. przychody NFZ wyniosły 213,7 mld zł, z czego 170,2 mld zł ze składek (80%) (MF, szeregi czasowe). Dotacja podmiotowa z budżetu dla NFZ (cz. 46, rozdz. 85136, § 2570) to w planie 2026 r. 33,6 mld zł, a wykonanie I–IX 27,6 mld zł (Trezor) **[sprawdzone]**. Podstawa prawna: art. 116 i art. 131c–131d ustawy o świadczeniach (ELI `DU/2025/1461`).
- **Przepływy budżet → fundusze są już w naszej bazie.** `budget_item` z Trezora zawiera dotacje dla FUS (rozdz. 75303), FER/KRUS (75305), FEP (75310) i NFZ (85136). Widok SQL na istniejących danych pokaże stronę „wypływ z budżetu” bez nowego importu (wysiłek S).
- **Strona „u odbiorcy” (NFZ, FUS, FER, FP, JST, 6 funduszy BGK) jest w jednym pliku MF** (zbiór 4315, kwartalnie od 2009 r., XLSX, CC0). To najtańsze źródło całego obrazu sektora. Wymaga parsera XLSX w JVM.
- **Fundusze BGK:** w uzasadnieniu projektu budżetu na 2027 r. (druk Sejmu 3150, PDF) jest tabela planów 20 funduszy: wpływy 134,7 mld zł, w tym 15,7 mld zł z budżetu, wydatki 166,7 mld zł. Od 2026 r. obowiązek wynika z art. 142 ust. 1 pkt 12 UFP. Kwartalna realizacja planów jest na BIP BGK, ale tylko w PDF **[sprawdzone]**. Druki Sejmu pobieramy już w `import-sejm`.
- **Pilne ryzyko w obecnym kodzie:** od 2027-01-01 Trezor ma **nową klasyfikację paragrafów**: 733 nowe kody, a stare (np. 014 VAT, 001 PIT) mają `aktywny_do = 2026-12-31`. VAT to w nowej klasyfikacji `101`. Widok `budget_revenue_by_source` (stałe prefiksy paragrafów) przestanie działać dla roku 2027 **[sprawdzone w słowniku Trezora]**.
- **Dług:** państwowy dług publiczny (PDP, art. 72–73 UFP) to dług po konsolidacji w sektorze, ale bez funduszy BGK. Dług EDP (Eurostat) jest wyższy: 2 598,3 wobec 2 147,8 mld zł na koniec II kw. 2026 (R05 §3.7). Tę różnicę warto pokazać, bo właśnie ona tłumaczy, „gdzie jest reszta długu”.
- **NFZ ma publiczne API umów** (`api.nfz.gov.pl/app-umw-api`, JSON, kwota umowy na świadczeniodawcę) **[sprawdzone]**. Planu ani wykonania finansowego NFZ w API nie ma.
- **Rekomendacja (kolejność):** (1) poprawka klasyfikacji 2027 w module budżetu, (2) widok transferów z budżetu na istniejących danych, (3) import szeregów MF i Eurostatu jako „warstwa sektora”, (4) dług PDP i EDP, (5) dokumenty budżetowe z druków Sejmu (plany funduszy BGK, sprawozdanie, analiza NIK) jako kontekst dla AI, (6) ekran „Finanse publiczne” z mapą przepływów.

## 2. Co jest dziś w systemie

### 2.1. Źródła i moduły

| Moduł | Źródło | Co pobiera | Stan |
|---|---|---|---|
| `import-core` | (brak) | `SourceClient`/`JdkSourceClient` (User-Agent, odstęp per host), `RawFetcher` (zapis do `raw_response` przed parsowaniem, ADR 0001), `PdfText` (`pdftotext -layout`) | gotowe, bez ponowień i 429 (`backend/import-core/README.md`) |
| `import-sejm` | API Sejmu | lista i szczegóły procesów (przyrostowo po `changeDate`), PDF druku rządowego z OSR, druk z załącznikami i `*-ustawa.docx` | gotowe; `OsrParser` czyta pkt 6 OSR |
| `import-eli` | API ELI | akt ustawy, akty zmieniane, akty przywołane w projekcie, teksty jednolite | gotowe |
| `import-budget` | Trezor API MF | Rb-27, Rb-28 (miesięcznie, narastająco), słowniki działów i dysponentów | gotowe, tylko budżet państwa (`backend/import-budget/README.md`, „Ograniczenia”) |

Harmonogram: co noc o 3:00, `source=all`: Sejm, potem ELI, potem budżet. Rok z `IMPORT_YEAR`, kadencja z `IMPORT_TERM` (commit `2facd61`).

### 2.2. Dane w bazie (migracje `V1`–`V7`)

- `raw_response`, `import_run`, `import_error`: surowe kopie i przebiegi.
- Procesy legislacyjne, etapy, status, głosowanie nad całością, akty ELI, akty zmieniane i przywołane (`V2`–`V5`).
- OSR (`V6`): wiersze dochody/wydatki/saldo × odbiorca (budżet państwa, JST, „pozostałe jednostki”), lata, „Łącznie”.
- Budżet (`V7__budget.sql`): `budget_item` (raport, rok, miesiąc, dysponent, `aggregate`, część, dział, rozdział, paragraf, `plan`, `executed`) oraz widoki `budget_monthly_total`, `budget_revenue_by_source` (VAT/akcyza/CIT/PIT/inne po prefiksach paragrafów), `budget_division_name`, `budget_expenditure_by_division`.

### 2.3. API i ekrany

- Endpointy (`openapi/openapi.json`): `GET /api/health`, `GET /api/processes`, `GET /api/processes/{term}/{number}`, `GET /api/budget/{year}`, `GET|POST /api/import-runs`.
- Ekrany (`web/src/routes.tsx`): `/` (lista procesów), `/ustawy/$printNumber` (szczegóły z grafem przebiegu i OSR), `/budzet` (budżet państwa: podsumowanie, przebieg miesięczny, dochody według źródeł, wydatki według działów), `/stan`.

### 2.4. Zaplanowane, niezrobione

- Spec POC (`.scratch/poc-ustawy-budzet-2026/spec.md`, „Out of Scope”): analiza AI; **finanse publiczne poza budżetem państwa (dług, deficyt GG, FUS, NFZ, BGK, samorządy, Eurostat) jako „Spec B”**; głosowania według klubów; wpływ na poziomie artykułów; „prawo jak git”.
- `CLAUDE.md`, TODO: analiza AI rekordu; zmiany na poziomie artykułów; projekty bez DOCX; statusy weto/TK; porównanie „prognoza OSR a wykonanie”; powiązanie druku z ustawą uchwaloną; dochody JST z udziałów w PIT/CIT; miesięczne szacunki z gov.pl; podział projektu budżetu na działy.
- Otwarte issues (`gh issue list`, 2026-12-07): #24 (IMPORT_TERM, w toku), #19 (dokumentacja użytkownika), #16 (standardy frontu), #15 (graf przebiegu z powrotami). Żadne nie dotyczy sektora finansów publicznych.
- Słownik (`GLOSSARY.md`) ma pojęcia „Budżet państwa” i „Finanse publiczne”, ale nie ma: państwowy fundusz celowy, fundusze BGK, dotacja, konsolidacja, PDP, dług EDP.

## 3. Sektor finansów publicznych: co jest poza budżetem państwa

### 3.1. Definicja prawna

Ustawa o finansach publicznych, tekst jednolity: obwieszczenie z 2 października 2026 r., `https://api.sejm.gov.pl/eli/acts/DU/2026/1447` (PDF; `textHTML: false`) **[sprawdzone]**. Akt bazowy: `DU/2009/1240`.

- **Art. 9**: sektor tworzą m.in. organy władzy publicznej (pkt 1), JST i ich związki (pkt 2), jednostki budżetowe (3), agencje wykonawcze (5), instytucje gospodarki budżetowej (6), **państwowe fundusze celowe (7)**, **ZUS i zarządzane przez niego fundusze oraz KRUS i jej fundusze (8)**, **NFZ (9)**, SPZOZ (10), uczelnie publiczne (11), PAN (12), instytucje kultury (13), inne państwowe lub samorządowe osoby prawne (14), Bankowy Fundusz Gwarancyjny (15). Spółki prawa handlowego i banki (w tym BGK jako bank) są wyłączone (pkt 14).
- **Art. 29**: państwowy fundusz celowy nie ma osobowości prawnej. To wyodrębniony rachunek bankowy, a jego podstawą jest roczny plan finansowy. Fundusz, którego jedynym źródłem przychodów jest dotacja z budżetu, nie jest funduszem celowym (ust. 4).
- **Art. 122 ust. 1 pkt 1**: w załącznikach do ustawy budżetowej są plany finansowe agencji wykonawczych, IGB, państwowych funduszy celowych i państwowych osób prawnych z art. 9 pkt 8 i 14. NFZ (pkt 9) **nie** jest w tej liście: jego plan zatwierdza minister zdrowia w porozumieniu z MF (art. 121 ust. 4 ustawy o świadczeniach).
- **Art. 142 ust. 1 pkt 12**: uzasadnienie projektu ustawy budżetowej zawiera plany lub projekty planów **funduszy BGK** („utworzonych, powierzonych lub przekazanych Bankowi Gospodarstwa Krajowego na podstawie odrębnych ustaw”). Przepis dodała ustawa z 27 lutego 2026 r. (Dz. U. poz. 426), co potwierdza uzasadnienie druku 3150, s. 321 **[z dokumentu]**.
- **Art. 182 ust. 3 pkt 2a i ust. 4 pkt 6b**: sprawozdanie z wykonania ustawy budżetowej zawiera wykonanie planów z art. 122 ust. 1 pkt 1 i informację o wykonaniu planów funduszy BGK.
- **Art. 72–73**: państwowy dług publiczny liczy się nominalnie, **po wyeliminowaniu wzajemnych zobowiązań** jednostek sektora (art. 73 ust. 1). Fundusze BGK nie są jednostkami sektora z art. 9, więc ich dług nie wchodzi do PDP. To wniosek z definicji. Że to on wyjaśnia różnicę PDP–EDP, jest **niezweryfikowane** liczbowo w tym researchu.
- **Art. 112aa**: stabilizująca reguła wydatkowa obejmuje także fundusze BGK. Prawo traktuje więc te fundusze jako część „wydatków państwa”, choć nie ma ich w budżecie.

### 3.2. Podmioty poza budżetem państwa

Skala: sumy 2025 z arkusza MF „szeregi czasowe” (zbiór 4315), mln zł, chyba że podano inaczej **[sprawdzone, plik pobrany]**.

| Podmiot | Czym jest (podstawa) | Skala 2025 | Finansowanie | Dane maszynowe |
|---|---|---|---|---|
| **NFZ** | osoba prawna, art. 9 pkt 9 UFP; przychody: art. 116 ustawy o świadczeniach (`DU/2025/1461`); składka 9%: art. 79 | przychody 213 660; koszty 212 142, w tym świadczenia 200 180; wynik +1 518 | składki 170 187 (80%); „pozostałe z działalności” 40 293 (w tym dotacje z budżetu; rozbicie **niezweryfikowane**); dotacja podmiotowa z budżetu (art. 131d) | kwartalnie: MF 4315 (XLSX) **[sprawdzone]**; plan: XLSX na BIP NFZ za 2021–2025 (np. `ostateczny_plan_finansowy_nfz_na_rok_2025.xlsx` → 200, 166 kB) **[sprawdzone]**, za 2026 tylko zarządzenia (R05 §3.14); umowy ze świadczeniodawcami: API **[sprawdzone, §4]** |
| **FUS** (ZUS) | państwowy fundusz celowy, art. 51 ustawy o systemie ubezpieczeń społecznych (`DU/2026/1474`) | przychody 458 211; koszty 460 140, w tym świadczenia 445 214; wynik −1 929 | składki 377 205 (82%); dotacje z budżetu 64 371 (14%) (art. 52 ust. 1 pkt 8, art. 53) | kwartalnie: MF 4315; miesięcznie kasowo: GFS (R05 §3.4); ZUS: PDF (R05 §3.13) |
| **FER** (KRUS) | fundusz zarządzany przez Prezesa KRUS, art. 9 pkt 8 UFP | przychody 29 889; koszty 29 743 | dotacje z budżetu 26 717 (89%); składki 2 012 | kwartalnie: MF 4315 |
| **FP** (Fundusz Pracy) | państwowy fundusz celowy (w ustawie budżetowej „Fundusz Pracy oraz Fundusz Solidarnościowy” w zał. 11–14) | przychody 13 460; wydatki 10 664 | składki 10 252 | kwartalnie: MF 4315 |
| **Fundusze BGK** (20 funduszy i instrumentów) | fundusze „utworzone, powierzone lub przekazane BGK” (art. 112aa, 142 UFP); poza art. 9 | FWSZ: wpływy 54 401 (z długu 40 912), wydatki 57 823; KFD: wpływy 25 445, wydatki 22 089; FPC-19: wpływy 51 678 (z długu 27 735), wydatki 65 484 (raty długu 29 096) | głównie dług (obligacje BGK) i wpłaty z budżetu; plan 2027: wpływy 134 669 mln, w tym z budżetu 15 697 mln (druk 3150, s. 322) **[z dokumentu]** | kwartalnie 6 największych: MF 4315 **[sprawdzone]**; 20 funduszy: BIP BGK, kwartalne PDF (np. `…/FWSZ_Informacja_o_realizacj_planu_finansowego_III_kwarta%C5%82_2026.pdf`) **[sprawdzone]**; plan: tabela w PDF uzasadnienia projektu budżetu |
| **JST** | art. 9 pkt 2 UFP | dochody 468,2 mld; wydatki 466,4 mld; udział w PIT 173,5 mld, w CIT 28,2 mld; dotacje celowe 78,8 mld; subwencja 50,8 mld | dochody własne (w tym udziały w PIT/CIT), dotacje i subwencja z budżetu | kwartalnie: MF 4315 (mld zł); szczegółowo Rb-27S/Rb-28S (R05 §3.5); udziały PIT/CIT (R05 §3.8) |
| Agencje wykonawcze, IGB, państwowe fundusze celowe, państwowe osoby prawne (art. 9 pkt 5–8, 14) | np. ARiMR, RARS, PARP, NFOŚiGW, Fundusz Solidarnościowy, FRD | plany w zał. 11–14 do ustawy budżetowej 2026 | przychody własne i dotacje | ustawa budżetowa 2026, zał. 11–14 jako `.xls` (BIFF) w ZIP z dane.gov.pl 1179 **[sprawdzone: pliki istnieją; zał. 13 ma nagłówek „PLANY FINANSOWE PAŃSTWOWYCH FUNDUSZY CELOWYCH”]**; dokładne przypisanie zał. 11, 12 i 14 do kategorii **niezweryfikowane** |
| SPZOZ, uczelnie, instytucje kultury, PAN | art. 9 pkt 10–13 | **niezweryfikowane** | głównie z NFZ, dotacji i przychodów własnych | brak zbiorczego źródła maszynowego w tym researchu |

Dla porównania budżet państwa 2025 (ten sam arkusz): dochody 594 524, wydatki 870 191, w tym **„dotacje i subwencje” 358 974**, wynik −275 666 mln zł. Ponad 40% wydatków budżetu to przekazania innym jednostkom.

### 3.3. Przepływy pieniędzy

```
podatki (VAT, akcyza, CIT, PIT…) ──► budżet państwa ──► dotacja ──► FUS, FER (KRUS), FEP
                                          │           ──► dotacja podmiotowa ──► NFZ
                                          │           ──► subwencja, dotacje ──► JST
                                          │           ──► wpłaty ──► fundusze BGK (np. FWSZ)
składki społeczne ───────────────────────────────────────────► FUS, FP
składka zdrowotna ───────────────────────────────────────────► NFZ ──► SPZOZ, świadczeniodawcy (umowy)
PIT, CIT (udziały) ──────────────────────────────────────────► JST
obligacje BGK, kredyty ──────────────────────────────────────► fundusze BGK (poza budżetem i poza PDP)
```

Strona „wypływ z budżetu” w Trezorze (Rb-28, I–IX 2026, mld zł, `…/sprawozdania-RB28?rok=2026&miesiac=9&czesc=…&dzial=…`) **[sprawdzone]**:

| Odbiorca | Część / rozdział / paragraf | Plan po zmianach | Wykonanie I–IX |
|---|---|---|---|
| FUS | 73 / 75303 / 2430 (§ 243 „dotacja z budżetu dla państwowego funduszu celowego”) | 85,75 | 47,69 |
| FER (KRUS) | 72 / 75305 / 2430 | 27,56 | 20,60 |
| Fundusz Emerytur Pomostowych | 73 / 75310 / 2430 | 2,37 | 1,63 |
| Świadczenia zlecone ZUS i KRUS | 73 / 75313 / 3120 | 27,86 | 27,02 |
| NFZ | 46 / 85136 / 2570 (§ 257 „dotacja podmiotowa dla pozostałych jednostek SFP”) | 33,60 | 27,60 |

Uwagi do tabeli:
- Dla NFZ (cz. 46) każda pozycja występuje dwa razy: u dysponenta nadrzędnego i podległego (2 × 33,6 = 67,2 w surowej sumie). Obecny kod już to obsługuje flagą `aggregate` (`TrezorImport.kt`, `V7__budget.sql`).
- Część środków przechodzi przez kilka jednostek. Przykład: FER w 2025 r. wydał 1 774 mln zł na „składki na ubezpieczenie zdrowotne z dotacji” (MF 4315), więc pieniądz z budżetu trafia do FER, a potem do NFZ. Przy sumowaniu „ile państwo wydaje na zdrowie” ta kwota policzyłaby się dwa razy.
- Rozdziału 85156 („Składki na ubezpieczenie zdrowotne… dla osób nieobjętych obowiązkiem”) nie znaleziono w Rb-28 2026 M09 dla działu 851 (25 stron pobranych w całości). Gdzie budżet płaci składki zdrowotne za osoby uprawnione: **niezweryfikowane**.

### 3.4. Konsolidacja i podwójne liczenie

- **Eurostat** (`gov_10a_main?geo=PL&unit=MIO_NAC&na_item=TE&sector=S13|S1311|S1313|S1314`, `updated 2026-10-21`) **[sprawdzone]**, wydatki ogółem 2025, mln zł: S13 1 991 233; S1311 1 109 820; S1313 579 357; S1314 713 914. Suma podsektorów 2 403 091, czyli 411 858 więcej niż sektor po konsolidacji. Do którego podsektora ESA należy NFZ: **niezweryfikowane** (zwykle S1314, potwierdzić w metadanych).
- **Zasada dla systemu:** pokazujemy (a) dane podmiotu „brutto” z wyraźną etykietą, a w agregatach (b) tylko wartości skonsolidowane ze źródła, które konsoliduje (Eurostat GG, PDP). Nie sumujemy sami BP + FUS + NFZ + JST.
- **Ujęcia nie są porównywalne wprost:** budżet państwa jest kasowy, w klasyfikacji budżetowej. Plany funduszy są memoriałowe („przychody/koszty”). GFS jest kasowy (przepływy pieniężne), a ESA memoriałowy. To samo zastrzeżenie zrobiono dla GFS w R05 §3.4.

### 3.5. Dług: krajowy a unijny

| Miara | Definicja | Źródło danych | Ostatnia wartość |
|---|---|---|---|
| Zadłużenie Skarbu Państwa (ZSP) | dług SP (art. 38 pkt 1 lit. b UFP) | MF, miesięcznie, XLSX (R05 §3.7) | 2 269,4 mld zł, IX 2026 (R05) |
| Państwowy dług publiczny (PDP) | art. 72–73 UFP, skonsolidowany w sektorze z art. 9 | MF, kwartalnie, XLSX (dane.gov.pl 849) | 2 147,8 mld zł, II kw. 2026 (R05) |
| Dług EDP (GG, ESA) | metodyka UE, obejmuje m.in. fundusze BGK (**niezweryfikowane** w źródle) | MF 849, Eurostat `gov_10q_ggdebt` | 2 598,3 mld zł = 64,5% PKB, II kw. 2026 (R05) |

Pełna „Strategia zarządzania długiem sektora finansów publicznych” jest załącznikiem do druku 3150 (`3150-strategia zarządzania długiem.pdf` → 200) **[sprawdzone]**. Wieloletni Plan Finansowy Państwa: najnowszy na <https://www.gov.pl/web/finanse/wieloletni-plan-finansowy-panstwa> to „na lata 2024–2027” (strona zmieniona 27.09.2024) **[sprawdzone]**. Czy zastąpił go średniookresowy plan budżetowo-strukturalny UE: **niezweryfikowane**.

## 4. Źródła sprawdzone w tym researchu (nowe względem R05)

| Źródło | Zapytanie | Wynik | Format | Uwagi |
|---|---|---|---|---|
| ELI, UFP | `GET https://api.sejm.gov.pl/eli/acts/DU/2009/1240` | 200; „Inf. o tekście jednolitym” do `DU/2026/1447` | JSON | tekst: `…/DU/2026/1447/text.pdf` → 200, 2,86 MB; `text.html` → 200, 0 B (`textHTML: false`) |
| ELI, ustawa o świadczeniach | `…/DU/2004/2135` → t.j. `DU/2025/1461` | 200 | JSON + PDF | art. 79, 97, 116, 118, 121, 131c, 131d |
| ELI, ustawa o s.u.s. | `…/DU/1998/887` → t.j. `DU/2026/1474` | 200 | JSON + PDF | art. 51–54 (FUS) |
| Trezor, Rb-28 z filtrem | `…/sprawozdania-RB28?rok=2026&miesiac=9&dzial=753&limit=500&page=1` | 200, `dc:count` 735 | JSON | filtry `czesc` i `dzial` działają |
| Trezor, filtr `rozdzial` | `…&rozdzial=85156` (z `dzial=851` i bez) | **204** | (brak) | filtr po rozdziale nie zwraca danych (pułapka; przyczyna **niezweryfikowana**) |
| Trezor, słowniki | `/slownik/paragrafy?limit=500&page=1..3`, `/slownik/rozdzialy?…page=1..2` | 200 (dalej 204) | JSON | **733 paragrafy z `aktywny_od 2027-01-01`**; np. VAT `101`, akcyza `105–107`; stare `001`, `002`, `014` kończą się 2026-12-31; 12 nowych rozdziałów od 2027 |
| MF szeregi czasowe (4315) | `…/media/resources/20261102/Szeregi_czasowe__finanse_publiczne.xlsx` | 200, 135 kB | XLSX | arkusze BP, JST, FUS, FER, FP, NFZ, BGK; kolumny „I kw. 2009” … „II kw. 2026” |
| Ustawa budżetowa 2026, załączniki (1179) | `…/20260325/ZA%C5%81%C4%84CZNIKI_UB_NA_2026.zip` | 200, 1,78 MB | ZIP: zał. 1–18, **część .xls (BIFF)** | plany jednostek z art. 122 w zał. 11–14 (.xls) |
| Eurostat, podsektory GG | `…/data/gov_10a_main?geo=PL&unit=MIO_NAC&sector=S13&sector=S1311&sector=S1313&sector=S1314&na_item=TE&lastTimePeriod=1` | 200, 2025 | JSON-stat | §3.4 |
| Eurostat, COFOG | `…/data/gov_10a_exp?geo=PL&unit=PC_GDP&sector=S13&na_item=TE&cofog99=TOTAL&cofog99=GF02&cofog99=GF07&cofog99=GF10&time=2024` | 200 | JSON-stat | PL 2024, % PKB: ogółem 49,4; obrona 2,9; zdrowie 6,1 (UE27: 7,3); ochrona socjalna 18,3. Dla 2025 brak wartości (`lastTimePeriod=1` zwraca pusty `value`) |
| API Sejmu, druki | `GET https://api.sejm.gov.pl/sejm/term10/prints?limit=5000` | 200, 3706 druków | JSON | druk 2629 „Sprawozdanie z wykonania budżetu państwa … 2025” (`2629.pdf`); 2681 „Analiza wykonania budżetu państwa…” (NIK, `2681.pdf`); 3150 „Rządowy projekt ustawy budżetowej na rok 2027” (6 załączników: ustawa DOCX, uzasadnienie PDF 28 MB / 618 s., strategia zarządzania długiem, układ zadaniowy) |
| BIP BGK | `https://www.bgk.pl/bip/fundusze/` → strony „informacja o realizacji planu finansowego” dla 20 funduszy | 200 | HTML + PDF | np. FWSZ za I, II, III kw. 2026 (PDF). R05 §3.15 tej strony nie znalazł |
| NFZ, API umów | `https://api.nfz.gov.pl/app-umw-api/agreements?year=2026&branch=07&page=1&limit=1&format=json&api-version=1.2` | 200, `count` 4720 (oddział 07) | JSON | pola: `service-name`, `amount`, `provider-name`, `provider-nip`, `provider-regon`, `year`, `branch`. Inne API NFZ (linki ze strony głównej): `app-stat-api-jgp`, `-ra`, `-pl`, `-ch`, kolejki `app-itl-api-pcus` |
| NFZ na dane.gov.pl | `/1.4/institutions/32/datasets` | 200, 393 zbiory | (różne) | statystyki świadczeń; zbiorów o finansach NFZ nie znaleziono wśród 50 najnowszych |
| e-Zamówienia (BZP) | `https://ezamowienia.gov.pl/mo-board/api/v1/notice?NoticeType=TenderResultNotice&PublicationDateFrom=2026-12-01&PublicationDateTo=2026-12-02&PageSize=1` | 200 | JSON | pola: zamawiający (nazwa, NIP, województwo), CPV, przedmiot, `htmlBody` (wartość umowy tylko w HTML; parsowanie **niezweryfikowane**) |
| MF, sprawozdania roczne | `https://www.gov.pl/web/finanse/sprawozdania-roczne` | 200 | HTML + PDF | „Sprawozdanie roczne za 2025 rok” |

Niesprawdzone, a warte sprawdzenia: Eurostat `gov_10a_taxag` (podatki i składki według podsektorów), API TED (zamówienia powyżej progów UE), dane KPO i listy projektów UE (wyszukiwarka dane.gov.pl nie dała trafnych wyników, jak opisano w R05 §3.10), spółki Skarbu Państwa.

## 5. Propozycje

### 5.1. Rozbudowa w obecnym kodzie

| # | Co | Moduł / zmiana | Zależy od | Wysiłek |
|---|---|---|---|---|
| A1 | **Klasyfikacja budżetowa 2027.** Import słowników `paragrafy` i `rozdzialy` (jak dziś działy), mapowanie „źródło dochodu” zależne od roku (2026: `014`→VAT; 2027: `101`→VAT itd.) zamiast stałych prefiksów w `budget_revenue_by_source`; nazwy działów i rozdziałów z `aktywny_od/do` | `import-budget` (`TrezorImport.fetch`: dwa słowniki więcej), nowa migracja z tabelą mapowania `budget_revenue_source_map(year_from, year_to, paragraph_prefix, chapter, source)`; test na nagraniu 2027, gdy się pojawi | `TrezorImport`, `RawFetcher` | S–M |
| A2 | **Transfery z budżetu państwa** (wypływ): widok `budget_transfer` na `budget_item` z listą (rozdział, paragraf) → odbiorca (FUS 75303, FER 75305, FEP 75310, NFZ 85136/§257, świadczenia zlecone 75313, subwencja i dotacje dla JST). Endpoint `GET /api/budget/{year}/transfers`, sekcja na ekranie `/budzet` „Komu budżet przekazuje pieniądze” | migracja SQL + `Budget` w `persistence` + `BudgetRoutes` | `budget_item`, flaga `aggregate`, A1 dla 2027 | S |
| A3 | **Szeregi czasowe MF (4315):** nowe źródło `mf-series`; pobranie przez dane.gov.pl API (wykrywanie po `data_date`), zapis XLSX w `raw_response`, `derive` do tabeli `public_finance_series(entity, item, unit, period, value, raw_response_id)` (rekord = podmiot × pozycja × kwartał). Endpoint `GET /api/public-finance/entities/{entity}` | nowy moduł `import-public-finance` (albo pakiet w `import-budget`); parser XLSX: Apache POI (nowa zależność) albo odczyt ZIP+XML jak dziś dla DOCX | `RawFetcher` (pliki trafiają do `body_bytes`), wzorzec z `import-sejm` (DOCX) | M |
| A4 | **Eurostat GG:** `gov_10a_main` (podsektory), `gov_10q_ggdebt`, `gov_10dd_edpt1`, `gov_10a_exp` (COFOG). JSON przez `requireJson`, mapowanie JSON-stat, przechowywanie z `updated` (rewizje) | ten sam moduł co A3 | `RawFetcher` | S–M |
| A5 | **Dług PDP / EDP / ZSP** (MF 849 i 2862, XLSX) i wykres różnicy | moduł z A3 | A3 (parser XLSX) | M |
| A6 | **Dokumenty budżetowe z druków Sejmu:** rozpoznanie druków po tytule („Rządowy projekt ustawy budżetowej”, „Sprawozdanie z wykonania budżetu państwa”, „Analiza wykonania budżetu państwa”), zapis PDF i tekstu (`PdfText`). Najpierw jako kontekst dla AI i linki; potem parser tabeli funduszy BGK z uzasadnienia (wzór: `OsrParser`) | `import-sejm` (nowa lista druków po `/prints`, poza procesami) | `SejmImport`, `PdfText` | S (pobranie), M (tabela BGK) |
| A7 | **OSR: odbiorca skutku** — wiersze „JST” i „pozostałe jednostki” (np. NFZ, FUS) już są w `Osr`. Ujednolicić etykiety do słownika podmiotów z §3.2 i pokazać w szczegółach ustawy link „zobacz finanse NFZ/FUS/JST” | `domain` (`Osr`), front `DetailScreen` | A3 | S |
| A8 | **Słownik pojęć**: państwowy fundusz celowy, fundusze BGK, dotacja (podmiotowa, celowa), subwencja, konsolidacja, PDP, dług EDP, sektor GG (ESA) | `GLOSSARY.md` | (brak) | S |
| A9 | **JST szczegółowo** (Rb-27S/Rb-28S, R05 §3.5), np. dochody z udziałów w PIT/CIT per gmina | moduł z A3, strumieniowe parsowanie CSV 64 MB | A3 | M–L |

Pułapki techniczne dla A3–A6: pliki XLSX/ZIP do kilkudziesięciu MB w `raw_response.body_bytes` (ADR 0001 dopuszcza późniejsze przeniesienie poza bazę); `.xls` (BIFF) w załącznikach ustawy budżetowej wymaga Apache POI HSSF; zmiana URL zasobu przy każdej publikacji (brać z API dane.gov.pl, R05 §3.4).

### 5.2. Nowe funkcje

| # | Funkcja | Wartość dla użytkownika | Dane (czytelność maszynowa) | Wysiłek | Ryzyka |
|---|---|---|---|---|---|
| B1 | **Ekran „Finanse publiczne”**: budżet państwa obok FUS, NFZ, FER, FP, JST, funduszy BGK (przychody, koszty, wynik, udział dotacji z budżetu) | odpowiedź na „czy NFZ jest w budżecie?”; skala każdego podmiotu | A3 (XLSX, kwartalnie, opóźnienie ok. 4 mies.), A2 | M | mieszanie ujęć (kasowe i memoriałowe); trzeba podpisać ujęcie przy każdej liczbie |
| B2 | **Mapa przepływów (Sankey)**: podatki i składki → BP / FUS / NFZ / JST / fundusze BGK → główne wydatki | jeden obraz „skąd i dokąd płyną pieniądze” | A2 + A3 (roczne sumy); kwoty transferów z Trezora | M–L | **podwójne liczenie**: węzły pośrednie muszą przekazywać dalej, a nie dodawać; skala opisana jako „brutto”, z sumą skonsolidowaną z Eurostatu obok |
| B3 | **Dług publiczny: trzy miary** (ZSP, PDP, EDP) z wyjaśnieniem różnic i udziałem funduszy BGK | jedna z najczęściej mylonych liczb w debacie | A5 + Eurostat (A4) | M | neutralność: pokazujemy definicje i liczby, bez ocen „ukrywania długu”; źródła różnic tylko z dokumentów MF |
| B4 | **Fundusze BGK**: plan (uzasadnienie projektu budżetu) a wykonanie (kwartalnie) dla FWSZ, KFD, FPC-19 i innych | dotąd najmniej przejrzysta część finansów państwa | plan: PDF druku Sejmu (A6); wykonanie: 6 funduszy w A3 (XLSX), 20 funduszy w PDF na BIP BGK | M (6 funduszy), L (20, parsowanie PDF) | część opisowa planu FWSZ ma klauzulę „zastrzeżone” (druk 3150, przypis 45): dostępna jest tylko część jawna |
| B5 | **NFZ**: plan i wykonanie, a do tego umowy według świadczeniodawców i województw | „ile NFZ płaci szpitalowi X / w moim województwie” | plan XLSX (BIP, do 2025), wykonanie A3; **umowy: API JSON [sprawdzone]** | M | umowa to nie wypłata (kwota umowna); wśród świadczeniodawców są praktyki lekarskie osób fizycznych (imię i nazwisko w `provider-name`), więc trzeba zdecydować, czy pokazujemy je z nazwy |
| B6 | **Na mieszkańca**: wydatki sektora i funduszy w przeliczeniu na osobę | przystępna skala | A3/A4 + ludność z GUS BDL (API, R05 §3.12) | S po B1 | dobór mianownika (ludność, podatnicy) opisany przy liczbie |
| B7 | **Polska na tle UE (COFOG)**: wydatki według funkcji w % PKB | kontekst bez ocen, np. zdrowie 6,1% PKB wobec 7,3% w UE27 (2024) | Eurostat `gov_10a_exp` **[sprawdzone]**, rocznie, opóźnienie ok. 10 mies. | S–M | różnice metodologiczne krajów; dane `p` rewidowane |
| B8 | **Ustawa → fundusz**: rekord ustawy pokazuje, którego podmiotu dotyczy skutek z OSR (budżet, JST, NFZ, FUS), a później porównanie z wykonaniem tego podmiotu | realizuje cel 3 z `CLAUDE.md` („jak faktycznie zadziałały”) poza budżetem państwa | OSR (jest), A3 | M | przypisanie skutku do konkretnej zmiany przy wielu czynnikach: pokazywać obok siebie, bez twierdzenia o przyczynowości |
| B9 | **Kontekst dla analizy AI**: sprawozdanie z wykonania budżetu, analiza NIK, opinie Rady Fiskalnej (WP REST, R05 §3.17), plany funduszy BGK | analizy AI z odwołaniem do oficjalnych dokumentów | PDF druków Sejmu (A6), JSON Rady Fiskalnej | S (pobranie), M (cięcie na fragmenty z numerem strony) | zgodnie z zasadami AI w `CLAUDE.md`: każda teza z odwołaniem do strony i dokumentu |
| B10 | **Zamówienia publiczne** (BZP): kto i co kupuje za publiczne pieniądze, np. szpitale, JST | przejrzystość wydatków na poziomie umów | API e-Zamówień **[sprawdzone]**, wartości tylko w `htmlBody` | L | wolumen, jakość danych, wartości w HTML; zamówienia powyżej progów UE są w TED (**niezweryfikowane**) |
| B11 | **Reguła wydatkowa (art. 112aa)**: kwota limitu a plan | czy państwo mieści się we własnej regule | tylko PDF (uzasadnienie, sprawozdanie art. 182 ust. 4 pkt 6) | M | wzór złożony, dane PDF; raczej tekst niż wykres |
| B12 | Później: KPO i fundusze UE, spółki Skarbu Państwa, powiadomienia o nowych danych | (brak opisu) | **niezweryfikowane** | (nie oceniono) | (nie oceniono) |

### 5.3. Kolejność (warstwa danych, potem AI, potem interfejs)

1. **A1** (klasyfikacja 2027): przed pierwszymi danymi Trezora za 2027 r. Rb-27 za styczeń pojawi się w Trezorze około 40 dni po miesiącu (R05 §2), czyli w lutym–marcu 2027.
2. **A2 + A8**: transfery z budżetu na istniejących danych i słownik pojęć. Najszybszy efekt dla pytania o NFZ.
3. **A3 + A4**: warstwa sektora (szeregi MF, Eurostat). Jeden nowy moduł, jeden parser XLSX.
4. **A5** (dług) i **A6** (dokumenty budżetowe z druków Sejmu jako surowe kopie).
5. **AI (B9, B8)**: kontekst z dokumentów i powiązanie OSR z podmiotami.
6. **Interfejs**: B1 (ekran „Finanse publiczne”), potem B3 (dług), B2 (Sankey), B4 (fundusze BGK), B7 (UE). Każdy ekran z przeglądem Impeccable i Taste Skill (zasady frontu w `CLAUDE.md`).
7. Później: A9 (JST szczegółowo), B5 (umowy NFZ), B10 (zamówienia), B12.

Propozycja dla trackera: jedno issue „Spec B: sektor finansów publicznych” z podzadaniami A1–A5 jako osobnymi issues; A1 z etykietą `ready-for-agent`, bo nie wymaga decyzji projektowych.

## 6. Rzeczy niezweryfikowane

- Rozbicie „pozostałych z działalności” NFZ (40,3 mld zł w 2025 r.) na dotację z budżetu i inne pozycje.
- Gdzie w Rb-28 2026 budżet płaci składki zdrowotne za osoby uprawnione (rozdział 85156 nie wystąpił w dziale 851 za M09).
- Dlaczego filtr `rozdzial` w Trezorze zwraca 204.
- Czy NFZ należy w ESA do podsektora S1314.
- Że różnica PDP–EDP wynika głównie z funduszy BGK (wniosek z definicji art. 9 i art. 73 UFP, bez rozbicia liczbowego).
- Dokładne przypisanie zał. 11, 12 i 14 do ustawy budżetowej 2026 (agencje wykonawcze, IGB, państwowe osoby prawne); potwierdzono tylko zał. 13 (państwowe fundusze celowe).
- Nazwa i data rozporządzenia, które wprowadza nową klasyfikację budżetową od 2027 r. (zmianę widać tylko w słownikach Trezora).
- Czy WPFP zastąpił średniookresowy plan budżetowo-strukturalny UE.
- Parsowanie wartości umów z `htmlBody` w API e-Zamówień; API TED; źródła KPO; spółki Skarbu Państwa.
- Licencje: BIP BGK, API NFZ, API e-Zamówień (nie sprawdzano).
