# Źródła bieżących danych o finansach publicznych (stan na 2026-12-05)

Research do sekcji „agregator finansów publicznych”. Każde zapytanie wykonano 2026-12-05 przez `curl` z nagłówkiem `User-Agent: panstwo-rp-research/0.1`. Kody HTTP i fragmenty odpowiedzi skopiowano z prawdziwych odpowiedzi. Wszystko, czego nie sprawdzono zapytaniem, ma oznaczenie **niezweryfikowane**.

## 1. Krótkie podsumowanie

Bieżące dane o finansach państwa za 2026 r. da się pobierać automatycznie i w większości bez scrapingu PDF. Najcenniejsze jest **Trezor API Ministerstwa Finansów** (`trezor-api.mf.gov.pl`). To REST/JSON bez klucza z miesięcznymi sprawozdaniami Rb-27 (dochody) i Rb-28 (wydatki: plan, zaangażowanie, wykonanie) budżetu państwa. 5 grudnia 2026 r. są w nim dane do września 2026 r. włącznie. Drugie źródło to **API dane.gov.pl**: MF publikuje tam bieżące pliki XLSX/CSV. Są wśród nich miesięczne sprawozdania operatywne za 2026 r. (plan ustawy budżetowej i wykonanie, I–IX 2026), miesięczne dane GFS (budżet państwa, fundusze ubezpieczeń społecznych, szczebel centralny), zadłużenie Skarbu Państwa, dług publiczny i EDP, kwartalne szeregi czasowe (BP, JST, FUS, FER, FP, NFZ, fundusze BGK) oraz kwartalne sprawozdania Rb-27S/Rb-28S wszystkich JST. Trzecie to **Eurostat API** (JSON/SDMX, bez klucza): deficyt i dług sektora GG według ESA, w ujęciu kwartalnym i rocznym. GUS (BDL, DBW) ma dane o finansach publicznych tylko rocznie, najnowszy rok to 2025, więc do bieżącego śledzenia 2026 r. się nie nadaje. ZUS, NFZ, BGK, NIK i Rada Fiskalna publikują głównie PDF-y i komunikaty. Ich dane liczbowe (FUS, NFZ, fundusze BGK) w ujęciu kwartalnym są już w szeregach czasowych MF. Najświeższe dane (szacunek wykonania budżetu za I–X 2026, zadłużenie SP za IX 2026) są tylko w PDF lub w treści HTML na gov.pl. Opóźnienie plików strukturalnych wynosi od około 40 dni (operatywne, Trezor) do około 3–4 miesięcy (kwartalne).

## 2. Tabela rankingowa

Kolejność według sposobu dostępu: API, potem pliki strukturalne, na końcu PDF/scraping. Ocena przydatności do automatycznego pobierania: 5 = najlepsza.

| # | Źródło | Dane | Częstotliwość i opóźnienie | Format / dostęp | Klucz | Licencja | Ocena |
|---|---|---|---|---|---|---|---|
| 1 | **MF: Trezor API** | Rb-27 (dochody BP), Rb-28 (wydatki BP: plan, zaangażowanie, wykonanie) wg dysponenta, części, działu, rozdziału i paragrafu; słowniki klasyfikacji; Rb-50; plany finansowe | miesięcznie, narastająco; dane do M09.2026 dostępne 2026-12-05 (M10 jeszcze nie) | REST, JSON/XML/CSV, stronicowanie (limit ≤ 500) | nie; limit 200/min i 5000/h na IP | niezweryfikowane (dataset 2659 na dane.gov.pl ma CC0 1.0) | 5 |
| 2 | **Eurostat API** | dług GG (`gov_10q_ggdebt`), deficyt/dług EDP roczny (`gov_10dd_edpt1`), kwartalne rachunki niefinansowe GG (`gov_10q_ggnfa`) | kwartalnie / rocznie (notyfikacje EDP kwiecień i październik); Q2 2026 dostępny | REST JSON-stat 2.0 oraz SDMX 2.1 (CSV) | nie | ponowne wykorzystanie dozwolone z podaniem źródła; treść redakcyjna na CC BY 4.0 | 5 |
| 3 | **dane.gov.pl API: MF, sprawozdania operatywne** (dataset 1076) | wykonanie budżetu państwa I–IX 2026: zestawienie ogólne, dochody (VAT, akcyza, CIT, PIT…), wydatki wg działów i części, wraz z kwotami z ustawy budżetowej 2026 | miesięcznie, około 35–40 dni po miesiącu | API JSON (metadane) + ZIP z XLSX (około 12 MB) | nie | CC0 1.0 | 4 |
| 4 | **dane.gov.pl: MF, dane GFS miesięczne** (1606 PL / 1640 EN) | przepływy pieniężne: budżet państwa, fundusze ubezpieczeń społecznych, skonsolidowany szczebel centralny | miesięcznie, około 53 dni (IX 2026 opublikowano 2026-11-23) | XLS/XLSX | nie | CC0 1.0 | 4 |
| 5 | **dane.gov.pl: MF, Sprawozdania budżetowe JST** (872) | Rb-27S, Rb-28S, RbNDS, Rb-30S wszystkich JST (rekord na paragraf) | kwartalnie, około 50 dni (III kw. 2026 opublikowano 2026-11-19) | CSV (Rb-27S około 64 MB), ZIP | nie | CC BY 4.0 | 4 |
| 6 | **dane.gov.pl: MF, finanse publiczne, szeregi czasowe** (4315) i **Informacja kwartalna** (1002) | kwartalnie: BP, JST, FUS, FER, FP, NFZ, fundusze BGK (KFD, FPC‑19, FWSZ…); aneks: sektor GG wg ESA (dochody, wydatki) | kwartalnie, około 4 miesięcy (II kw. 2026 opublikowano 2026-11-02) | XLSX (+ PDF komentarza) | nie | CC0 1.0 | 4 |
| 7 | **dane.gov.pl / gov.pl: MF, zadłużenie SP i dług publiczny** (2862, 849) | ZSP miesięcznie wg instrumentów, walut, podmiotów i zapadalności; PDP i dług EDP kwartalnie | ZSP miesięcznie (gov.pl: IX 2026; dane.gov.pl: VIII 2026); dług publiczny kwartalnie (II kw. 2026) | XLSX | nie | CC0 1.0 (ZSP), CC BY 4.0 (dług publiczny) | 4 |
| 8 | **dane.gov.pl: MF, udziały JST w PIT/CIT** (3313, 1878) | wpływy z udziałów JST w PIT i CIT | kwartalnie, około 1 miesiąca (do 2026-09-30, opublikowano 2026-10-28) | XLSX | nie | CC0 1.0 | 4 |
| 9 | **dane.gov.pl: MF, część tabelaryczna ustaw budżetowych** (1179) | załączniki ustawy budżetowej 2026 (dochody, wydatki, plany funduszy…) | rocznie (UB 2026 opublikowano 2026-03-25) | ZIP z XLS/XLSX | nie | CC0 1.0 | 3 |
| 10 | **GUS: BDL API** | finanse JST (dochody, wydatki gmin, powiatów, województw) | rocznie; najnowszy rok 2025 | REST JSON/XML | opcjonalny (`X-ClientId` daje wyższe limity) | CC BY 4.0 | 2 (nie pokazuje 2026) |
| 11 | **GUS: DBW API** | dochody, wydatki i wynik BP, PDP, dług SP (rocznie) | rocznie; najnowszy rok 2025 | REST JSON | nie (niezweryfikowane limity) | niezweryfikowane | 2 |
| 12 | **MF: gov.pl, szacunkowe wykonanie budżetu** | szacunek dochodów, wydatków i deficytu BP (I–X 2026) | miesięcznie, około 16 dni | PDF + liczby w HTML strony | nie | niezweryfikowane | 2 |
| 13 | **MF: gov.pl, ZSP / dług publiczny (strony)** | jak w poz. 7, ale wcześniej niż na dane.gov.pl | miesięcznie / kwartalnie; zapowiedź kolejnej publikacji na stronie | HTML + PDF + XLSX (załącznik z UUID) | nie | niezweryfikowane | 3 |
| 14 | **ZUS: BIP** | informacja o wykonaniu planu finansowego FUS | kwartalnie, duże opóźnienie (najnowsza: I kw. 2026, opublikowana 2026-07-01) | PDF | nie | niezweryfikowane | 1 |
| 15 | **NFZ: BIP** | plan finansowy NFZ 2026 i jego zmiany (zarządzenia Prezesa), roczne sprawozdanie finansowe | przy każdej zmianie planu / rocznie | HTML + załączniki (PDF/XLSX; za 2026 r. tylko jako zarządzenia) | nie | niezweryfikowane | 1 |
| 16 | **Rada Fiskalna** | opinie, komunikaty, working papers (bez szeregów danych) | nieregularnie | WordPress REST API (`/wp-json/wp/v2/posts`) + PDF | nie | niezweryfikowane | 1 (jako źródło tekstów) |
| 17 | **NIK** | Analiza wykonania budżetu państwa (rocznie, za 2025) | rocznie | PDF | nie | niezweryfikowane | 1 |
| 18 | **BGK** | brak strukturalnych danych o funduszach na stronie; raport zintegrowany | rocznie | HTML/PDF | nie | niezweryfikowane | 1 |
| 19 | **NBP API** | tylko kursy walut i cena złota, brak danych fiskalnych | dziennie | REST JSON | nie | niezweryfikowane | pomocnicze (przeliczenia walut) |

## 3. Źródła: szczegóły, sprawdzone URL-e, pułapki

### 3.1. MF: Trezor API (`trezor-api.mf.gov.pl`)

- **Instytucja:** Ministerstwo Finansów, Departament Budżetu Państwa. Specyfikacja OpenAPI: <https://trezor-api.mf.gov.pl/api-dev/Trezor%20API%20v1/dev.json>, Swagger UI: <https://trezor-api.mf.gov.pl/dev/index.html>. Dokumentacja jest też podlinkowana z dane.gov.pl, dataset 2659 „Dane z Informatycznego Systemu Obsługi Budżetu Państwa Trezor 3” (<https://api.dane.gov.pl/1.4/datasets/2659/resources>, licencja CC0 1.0 według metadanych datasetu).
- **Zasoby** (ze specyfikacji): `/api/v1/sprawozdania-RB27`, `/sprawozdania-RB28`, `/sprawozdania-RB50`, `/plany-finansowe-dochody`, `/plany-finansowe-wydatki`, `/ustawa-budzetowa-dochody|wydatki|rezerwy`, `/slownik/czesci|dzialy|rozdzialy|paragrafy|dysponenci|jednostki-budzetowe|grupy-ekonomiczne|zrodla-finansowania`, `/api/version`. Parametry: `rok`, `miesiac`, `czesc`, `dzial`, `rozdzial`, `paragraf`, `id_dysp`, `limit` (1–500), `page`, `sort`, `format=json|xml|csv`.
- **Limity** (opis w specyfikacji i nagłówki odpowiedzi): 200 zapytań na minutę i 5000 na godzinę na IP. Nagłówki: `x-rate-limit-limit: 1h`, `x-rate-limit-remaining: 4996`.
- **Sprawdzone zapytania:**
  - `GET https://trezor-api.mf.gov.pl/api/version` → **200**: `{"apiversion":[{"version":"1.1.2",…,"datemod":"2026-08-17",…}]}`
  - `GET https://trezor-api.mf.gov.pl/api/v1/sprawozdania-RB28?rok=2026&miesiac=9&limit=2&page=1` → **200**, `dc:count` = 118677 pozycji, `okres_sprawozdawczy":"M09.2026"`.
  - To samo dla `miesiac=10` → **204** (brak danych na 2026-12-05).
  - `GET …/sprawozdania-RB27?rok=2026&miesiac=9&limit=1&page=1` → **200**, 25807 pozycji.
  - `GET …/sprawozdania-RB28?rok=2026&miesiac=9&limit=3&page=1&format=csv` → **200**:
    ```
    rok,miesiąc,okres_sprawozdawczy,id_dysp,część,symbol,dział,rozdział,paragraf,grupa,plan,zaangażowanie,wykonanie,…
    2026,9,M09.2026,26395,37,,755,75512,3020,3,6525,"1632,25","1632,25",0,0,0,0,
    ```
  - Narastanie potwierdzone: `…/sprawozdania-RB28?rok=2025&id_dysp=13441&rozdzial=75101&paragraf=2010&limit=20&page=1&sort=miesiac` zwraca wykonanie M01 5404 → M02 10860 → … → M11 59964 → `Y01.2025` 65147,47.
- **Pułapki:**
  - Bez `limit` i `page` API zwraca **400** `API-ERR-00024 „Brak podanych parametrów”`, mimo że specyfikacja podaje dla nich wartości domyślne.
  - Brak danych to **204 bez treści**, a nie pusta lista.
  - Wartości są **narastające od początku roku**; miesiąc liczy się jako różnica. Okres roczny ma kod `Y01.RRRR`, a nie `M12`.
  - Dane są na poziomie dysponentów (około 119 tys. wierszy Rb-28 na miesiąc). Pełne pobranie miesiąca to około 240 zapytań po 500 wierszy, czyli mieści się w limicie godzinowym. Lepiej filtrować po `czesc`/`dzial` albo pobierać przyrostowo tylko nowy miesiąc.
  - Kwoty w zł z groszami. W CSV separatorem dziesiętnym jest przecinek w cudzysłowie, a pierwsza linia to `sep =,`.
  - Pole `uwagi` może zawierać „[Niestandardowa ścieżka przekazania]” (opis w `/api/version`); przy sumowaniu może to dawać ryzyko podwójnego liczenia (**niezweryfikowane**).
  - **Endpointy `ustawa-budzetowa-*` są nieaktualne:** dla 2026 i 2027 każda wersja zwraca 204, a dla 2025 są tylko wersje projektowe („Rządowy projekt…” 3497 pozycji, „Projekt… – Rada dialogu społecznego” 3487); „Ustawa budżetowa” zwraca 204. Plan na 2026 brać z kolumny `plan` w Rb-28/Rb-27 (plan po zmianach) albo ze sprawozdania operatywnego (3.3).
  - `plany-finansowe-wydatki?rok=2026` → 204.

### 3.2. Eurostat API

- **Instytucja:** Eurostat (Komisja Europejska). Dane GG według ESA 2010, przekazywane przez GUS i MF.
- **Sprawdzone zapytania:**
  - `GET https://ec.europa.eu/eurostat/api/dissemination/statistics/1.0/data/gov_10q_ggdebt?geo=PL&unit=PC_GDP&sector=S13&na_item=GD&lastTimePeriod=3` → **200** JSON-stat: `"label":"Quarterly government debt","updated":"2026-11-12T23:00:00+0100"`, okresy 2025-Q4, 2026-Q1, 2026-Q2 = 59,7 / 61,6 / 64,5% PKB, status `p` (dane tymczasowe).
  - `GET …/data/gov_10dd_edpt1?geo=PL&unit=PC_GDP&sector=S13&na_item=B9&lastTimePeriod=3` → **200**: `"updated":"2026-10-21T11:00:00+0200"`, deficyt 2023/2024/2025 = −5,2 / −6,4 / −7,2% PKB.
  - `GET …/data/gov_10q_ggnfa?geo=PL&unit=PC_GDP&sector=S13&na_item=B9&s_adj=NSA&lastTimePeriod=3` → **200**: 2025-Q4 −11,4, 2026-Q1 −1,2, 2026-Q2 −7,2% PKB.
  - SDMX 2.1 CSV: `GET https://ec.europa.eu/eurostat/api/dissemination/sdmx/2.1/data/gov_10q_ggdebt/Q.GD.S13.PC_GDP.PL?lastNObservations=1&format=SDMX-CSV` → **200**: `ESTAT:GOV_10Q_GGDEBT(1.0),12/11/26 23:00:00,Q,GD,S13,PC_GDP,PL,2026-Q2,64.5,p,`
- **Licencja:** <https://ec.europa.eu/eurostat/help/copyright-notice>: „reuse of statistical data … for commercial or non-commercial purposes is authorised provided the source is acknowledged”; treść redakcyjna na CC BY 4.0.
- **Pułapki:** wartości z flagą `p` (tymczasowe) są rewidowane, więc trzeba przechowywać wersję według pola `updated`. JSON-stat ma płaski indeks `value` i trzeba go mapować przez `dimension.*.category.index`. Kwartały bez wyrównania sezonowego (NSA) mają silną sezonowość. Dane kwartalne mają opóźnienie około 4 miesięcy.

### 3.3. dane.gov.pl: MF, sprawozdania operatywne z wykonania budżetu państwa (dataset 1076)

- **Metadane:** <https://api.dane.gov.pl/1.4/datasets/1076>, zasoby: <https://api.dane.gov.pl/1.4/datasets/1076/resources?sort=-data_date> → **200**. Najnowszy zasób: „Sprawozdania operatywne za 2026 rok”, zip, `data_date 2026-11-09`.
- **Plik:** `https://api.dane.gov.pl/media/resources/20261109/Sprawozdania_operatywne_za_2026_rok.zip` → **200**, `Content-Length: 11892698`. W środku 9 plików XLSX, od „Sprawozdanie operatywne za I 2026.xlsx” do „… za I-IX 2026.xlsx” (ten ostatni z datą 2026-11-05).
- **Zawartość (I–IX 2026), arkusz „TABLICA 2”:** `Dochody | 632848215 | 415550720 | 647200000 | 438818836` (2025 ustawa / 2025 wykonanie I–IX / 2026 ustawa / 2026 wykonanie I–IX, tys. zł); `Wydatki … 918940000 | 611027556`; `Deficyt … -271740000 | -172208720`. „TABLICA 3” rozbija dochody na VAT, akcyzę, CIT, PIT itd. Arkusze z wykazu: działy (Tab. 7), części (Tab. 8), budżety wojewodów.
- **Ta sama publikacja na gov.pl** (wcześniej): <https://www.gov.pl/web/finanse/sprawozdania-miesieczne-2026> → **200**: „dochody wyniosły 438.818.836 tys.zł, wydatki wyniosły 611.027.556 tys.zł, deficyt wyniósł 172.208.720 tys.zł” oraz załącznik `20261105_Sprawozdanie_operatywne_za_styczen_-_wrzesien_2026.xlsx` (`/attachment/1b66a224-…`).
- **Licencja:** CC0 1.0 (metadane datasetu).
- **Pułapki:**
  - Pole `modified` na poziomie datasetu w listingu instytucji pokazywało 2024-09-11, mimo że zasób zaktualizowano 2026-11-09. Świeżość trzeba sprawdzać po `data_date`/`modified` **zasobu**.
  - ZIP za bieżący rok jest **podmieniany** co miesiąc (rośnie), a pliki I i I–II wgrano z opóźnieniem (oba z datą 2026-04-16).
  - Arkusz ma układ do druku (wielopoziomowe nagłówki, arkusze z wykresami, wskaźniki jako ułamki). Do parsowania trzeba szukać tablic po etykietach, nie po współrzędnych.
  - Kwoty w tys. zł z ułamkami.
  - Ten sam problem przesuwania się kolumn co w zbiorze 163 jest prawdopodobny między latami (**niezweryfikowane**).

### 3.4. dane.gov.pl: MF, dane GFS miesięczne (datasety 1606 PL i 1640 EN)

- <https://api.dane.gov.pl/1.4/datasets/1606/resources> → **200**. 5 zasobów z `data_date 2026-11-23`: „Operacje finansowe budżetu państwa” (xls), „… szczebla centralnego” (xlsx), „… skonsolidowanego szczebla centralnego” (xls), „… funduszy ubezpieczeń społecznych” (xls).
- `https://api.dane.gov.pl/media/resources/20261123/20261123_operacje_finansowe_bud%C5%BCetu_pa%C5%84stwa.xls` → **200**, 240640 B. Po konwersji do CSV: `Typ przepływu ,Wyszczególnienie,Jednostka,Styczeń 2026,…,Wrzesień 2026` / `…Wpływy pieniężne z działalności operacyjnej  Podatki,mln zł,51728,19669,…,47378`.
- Plik „szczebla centralnego” (xlsx) ma arkusze „Dane narastające” i „Dane miesięczne” od 2007 r. dla podmiotów: Budżet Państwa, Fundusze ubezpieczeń społecznych, Skonsolidowany szczebel centralny.
- **Licencja:** CC0 1.0.
- **Pułapki:** ujęcie kasowe GFS (przepływy pieniężne), więc wartości nie są wprost porównywalne z ustawą budżetową. Część plików to stary format `.xls`, który w JVM wymaga Apache POI (HSSF). Nazwy plików zawierają datę publikacji, więc URL zmienia się co miesiąc i trzeba go brać z API.

### 3.5. dane.gov.pl: MF, sprawozdania budżetowe JST (dataset 872)

- <https://api.dane.gov.pl/1.4/datasets/872/resources?sort=-data_date> → **200**, 279 zasobów. Najnowsze z 2026-11-19: „Dane o dochodach JST (Rb27s) za III kwartały 2026 r.” (CSV), Rb28s (CSV), RbNDS (ZIP), Rb30s (CSV).
- `https://api.dane.gov.pl/media/resources/20261119/Rb27S.csv` → **200**, `Content-Length: 63750027`. Pierwsze linie (pobrane przez `Range`):
  ```
  REGON;WK;PK;GK;GT;PT;KODMSWIA;ROK;KWARTAL;DAT_SKW;WERSJA;DZIAL;ROZDZIAL;PAR;PAR4;R1;R2;…;NAZWAJST
  931934644;02;00;00;0;0;;26;3;2026-10-21;0;010;01004;064;0;0,00;185772,74;…;dolnośląskie
  ```
- Starszy kanał „Dostęp do bazy danych systemu BeSTi@” (dataset 1490) kończy się na III kw. 2020.
- **Licencja:** CC BY 4.0.
- **Pułapki:** pliki są duże (dziesiątki MB na kwartał). Dane są narastające. Separator `;`, przecinek dziesiętny, kod JST rozbity na WK/PK/GK/GT. Plik w UTF-8 (próba cp1250 psuła znaki).
- **Uzupełnienie 2026-12-11 [sprawdzone]:**
  - Historia od III kw. 2016 (brak Rb-27S za III kw. 2020). Do 2022 ZIP po 5–7 MB, potem CSV: Rb-27S IV kw. 2025 to 67 MB (459 tys. wierszy, 3011 REGON-ów, jedna wersja na REGON), Rb-28S III kw. 2026 to 190,6 MB.
  - Narastająco (rozporządzenie MF z 29.01.2025, Dz.U. 2025 poz. 133, § 18 ust. 1), więc plik za IV kw. to wynik roku każdej JST. Miesięczne Rb-27S (ZIP) są na <https://www.gov.pl/web/finanse/bazy-danych8>.
  - Kolumny według MF „Struktura sprawozdań v10.5” (<https://www.gov.pl/attachment/47cd8c80-0e14-41ec-8c13-0d7f21003630>). **Rb-27S:** R1 plan, R2 należności, R3 potrącenia, R4 dochody wykonane, R10 należności pozostałe ogółem, R5 w tym zaległości netto, R6 nadpłaty, R7 skutki obniżenia górnych stawek, R8 skutki ulg i zwolnień, R11Z umorzenia, R11R raty i odroczenia; R9 (wygaszone w 2021) i R11 (wygaszone w 2006) to zera. Kontrola R2 − R4 = R10 − R6 zgadza się w 99,9% wierszy. **Rb-28S:** R1 plan, R10 zaangażowanie, R4 wydatki wykonane, R11 zobowiązania ogółem, R12U/R12B zobowiązania wymagalne z lat ubiegłych / roku bieżącego, R13 fundusz sołecki, R9 wydatki niewygasające.
  - Kod jednostki: WK województwo, PK powiat, GK gmina, GT typ gminy (1 miejska, 2 wiejska, 3 miejsko-wiejska, Z związek); WK+PK+GK+GT = TERYT. PT: 0 województwo, 1 powiat, 2 miasto na prawach powiatu, 6–9 związki. Słownik: MF „Słownik JST 2025” (<https://www.gov.pl/attachment/737c9fd5-8f45-4424-8f8d-9fd5a2e656fe>), 2413 gmin, 66 miast na prawach powiatu, 314 powiatów, 16 województw, 265 związków. `NAZWAJST` nie wystarcza jako klucz (trzy różne „BOLESŁAWIEC”, brak typu).
  - GUS BDL daje te same kwoty rocznie per JST od 1995: `https://bdl.stat.gov.pl/api/v1/data/by-unit/011212001011?var-id=76046&var-id=76037&format=json` (76046 udział w PIT, 76043 w CIT, 76037 dochody gmin). Identyfikator BDL ma 12 znaków (TERYT = znaki 3–4 i 8–12). Limit `data` 10 000 zapytań na 7 dni, `units/search` 1000 na 12 h.

### 3.6. dane.gov.pl: MF, szeregi czasowe finansów publicznych (4315) i Informacja kwartalna (1002)

- `https://api.dane.gov.pl/media/resources/20261102/Szeregi_czasowe__finanse_publiczne.xlsx` → **200**, 135323 B. Arkusze: BP, JST, FUS, FER, FP, NFZ, BGK („największe fundusze BGK (KFD, FK, RFRD, FPC-19, FPOM, FWSZ) (wpływy i wydatki)”). Przykłady ostatnich kolumn (IV kw. 2025 | I kw. 2026 | II kw. 2026):
  - `budżet państwa | Dochody | 178973.66 | 125289.69 | 153416.23` (mln zł)
  - `Narodowy Fundusz Zdrowia | Przychody | 56046.79 | 57098.44 | 55479.09`
  - `Krajowy Fundusz Drogowy | Wpływy: | 5960.96 | 6426.51 | 4541.74`
- `https://api.dane.gov.pl/media/resources/20261102/Aneks_statystyczny_II_kw_2026.xlsx` → **200**. Tab. 2: „SEKTOR INSTYTUCJI RZĄDOWYCH I SAMORZĄDOWYCH (wg. ESA 2010) – dane kwartalne”, `Dochody | mld zł | … | 445.662 | 444.004` (I i II kw. 2026). Tab. 5: COFOG rocznie (do 2024). Tab. 6–7: BP kwartalnie i narastająco.
- PDF komentarza: `…/20261102/Informacja_kwartalna_II_kw_2026.pdf`.
- **Licencja:** CC0 1.0.
- **Pułapki:** okresy są nagłówkami kolumn („I kw. 2026”), a tabela jest szeroka, więc trzeba ją obrócić. Jednostki różnią się między arkuszami (BP w mln zł, JST w mld zł). Wartości „b.d.” mieszają się z liczbami. Opóźnienie około 4 miesięcy. Dla funduszy BGK to jedyne znalezione źródło strukturalne.

### 3.7. MF: zadłużenie Skarbu Państwa i dług publiczny (2862, 849, gov.pl)

- dane.gov.pl: `https://api.dane.gov.pl/media/resources/20261020/Zadluzenie_Skarbu_Panstwa.xlsx` → **200**, 1,57 MB. Ostatnia kolumna to 2026-08-31 (serial Excela 46265): `Zadłużenie Skarbu Państwa | … | 2249051.00` mln zł. Arkusze: wg instrumentów, podmiotów, walut, faktyczna zapadalność, duration.
- gov.pl (wcześniej niż dane.gov.pl): <https://www.gov.pl/web/finanse/szeregiczasowe> → **200**, załącznik `/attachment/e39c6944-7355-47d1-9e3b-c8e1321abda8` (Zadluzenie_Skarbu_Panstwa.xlsx). Ostatnia kolumna 2026-09-30: **2269418,0** mln zł. Zgadza się z <https://www.gov.pl/web/finanse/zadluzenie-skarbu-panstwa>: „Zadłużenie Skarbu Państwa (SP) na koniec września 2026 r. wyniosło 2.269.418,0 mln zł … Kolejny numer ukaże się 21 grudnia 2026 r.”
- Dług publiczny: `https://api.dane.gov.pl/media/resources/20260910/Dlug_publiczny_Public_debt.xlsx` → **200**. Ostatni wiersz 2026-06-30: `Dług EDP 2598.3 mld zł`, PDP 2147.8, 64.5 (% PKB). Strona <https://www.gov.pl/web/finanse/zadluzenie-sektora-finansow-publicznych>: „Dług … (dług EDP) … na koniec II kwartału 2026 r. 2 598,3 mld zł … Kolejny numer ukaże się 10 grudnia 2026 r.”
- **Licencja:** ZSP CC0 1.0, dług publiczny CC BY 4.0 (metadane dane.gov.pl). Dla załączników gov.pl licencja **niezweryfikowana**.
- **Pułapki:** daty to numery seryjne Excela. Arkusz ZSP ma daty w wierszu, a pozycje w kolumnie A. Na gov.pl URL załącznika to UUID, który może się zmieniać przy podmianie (**niezweryfikowane**), więc trzeba parsować stronę `szeregiczasowe`. Nieistniejące adresy gov.pl zwracają **200 z przekierowaniem na stronę główną** zamiast 404 (sprawdzone na `/web/finanse/szeregi-czasowe` i `/web/rada-fiskalna`), więc trzeba sprawdzać `url_effective` i tytuł strony.

### 3.8. dane.gov.pl: MF, udziały JST w PIT i CIT (3313, 1878)

- <https://api.dane.gov.pl/1.4/datasets/3313/resources?sort=-data_date> → **200**. Najnowszy zasób: „Informacja o udziałach JST w podatku PIT w okresie 1.01.–…”, xlsx, `data_date 2026-09-30`, opublikowany 2026-10-28. CIT (1878) analogicznie.
- **Znaczenie:** wypełnia lukę z CLAUDE.md („Dochody samorządów (udziały w PIT/CIT)”).
- **Zawartość [sprawdzone 2026-12-11]:** jeden arkusz, około 2,8 tys. wierszy, wiersz = jedna JST. Kolumny: rodzaj (GMI/POW/WOJ/ZJS), TERYT (gmina 7 cyfr, powiat 4, województwo 2), kod województwa, nazwa, dział, rozdział, paragraf, należności, dochody wykonane, przekazane, zaległości netto, nadpłaty. Kwoty w zł, narastająco. Rozdziały 75621 gminy, 75622 powiaty, 75640 miasta na prawach powiatu (od 2025), 75623 województwa, 75634 metropolia; § 0010 PIT, § 0020 CIT.
- **Historia:** PIT od I kw. 2023 (15 zasobów), CIT od IV kw. 2019 (2019 – I kw. 2020 to CSV w cp1250, wiersz na urząd skarbowy, kody bez zer wiodących).
- **Zgodność:** IV kw. 2025 identyczny z Rb-27S i BDL co do grosza (Bolesławiec, gmina miejska: 134 076 096,50 zł). Suma gmin w PIT 2025: 79,593 mld zł, tyle samo co rozdział 75621 w Rb-27 budżetu państwa (ze znakiem minus).
- **W Rb-27 budżetu państwa (Trezor)** te same rozdziały są ujemnymi dochodami, sumami krajowymi według szczebla, za 2015–2026; w `budget_item` są już zapisane (#64). Plan w tych rozdziałach wynosi 0 we wszystkich latach, więc planu brutto ani planu udziałów nie ma; plan PIT (75691 § 1600) jest netto. Rozdziały 75656 (1,5% dla OPP) i 75657 (ulga na dzieci) też mają § 001x z kwotą ujemną, ale nie są udziałami JST (PIT 2025: wpływy brutto 202,8 mld zł, udziały −174,1 mld zł, netto 28,8 mld zł). Arkusz JST zbioru 4315 ma osobne pozycje udziałów w PIT i CIT, ale bez metropolii (75634); po jej odjęciu zgadza się z Rb-27 do 0,012 mld zł w 26 okresach 2015 – III kw. 2026 (#29, samokontrola).
- Strony gov.pl: `/web/finanse/udzial-jst-we-wplywach-z-pit`, `/web/finanse/dochody-budzetowe-na-rzecz-jst-i-udzialy-jst-w-podatku-cit` (linki z <https://www.gov.pl/web/finanse/budzet-panstwa>; samych stron nie pobierano).
- **Licencja:** CC0 1.0.

### 3.9. dane.gov.pl: MF, część tabelaryczna ustaw budżetowych (1179) i inne zbiory MF

- `https://api.dane.gov.pl/media/resources/20260325/ZA%C5%81%C4%84CZNIKI_UB_NA_2026.zip` → **200**, 1,78 MB, w środku `zal 1/…xlsx`, `zal 2/…`, `zal 3.xls` … `zal 18.xls`. To ustawa budżetowa na 2026 r. z 9 stycznia 2026 r. (Dz.U. poz. 62, według <https://www.gov.pl/web/finanse/budzet-na-2026>). Który załącznik zawiera plany państwowych funduszy celowych i funduszy BGK: **niezweryfikowane**.
- Inne zbiory MF (z `https://api.dane.gov.pl/1.4/institutions/13/datasets?per_page=100&sort=-modified` → **200**, 84 zbiory):
  - 2635/1499: „Dane fiskalne na potrzeby nadzoru budżetowego UE” (miesięczne/kwartalne). Ostatni zasób obejmuje 2025-12 i IV kw. 2025, więc to raczej publikacja roczna z danymi miesięcznymi.
  - 1057 „Wpływy budżetowe” (półrocznie, ostatnio za 2025 r.).
  - 3843 „Kwoty gwarancji i poręczeń…”: ostatnia aktualizacja 2024-10, nieaktualny.
  - 896 „Wieloletni Plan Finansowy Państwa”: 0 zasobów.

### 3.10. dane.gov.pl: API ogólnie

- Dokumentacja: <https://api.dane.gov.pl/doc> → **200**. Wyszukiwanie: `https://api.dane.gov.pl/1.4/datasets?q=…` → **200** (`application/vnd.api+json`).
- **Pułapki:**
  - Wyszukiwanie pełnotekstowe jest bardzo nieprecyzyjne: zapytanie „wykonanie budżetu państwa” zwraca oferty deweloperów i dane banków. Należy iść przez instytucję: `/1.4/institutions/13/datasets` (MF), 20 (ZUS), 32 (NFZ), 34 (GUS).
  - Część zbiorów o nazwach „Dług i gotówka samorządów…” (43792) czy „Obligacje oszczędnościowe…” (42204) publikuje **prywatna firma** (instytucja 7887), a nie MF. Zawsze trzeba sprawdzać `relationships.institution`.
  - Nagłówków limitu zapytań nie zaobserwowano.

### 3.11. MF: szacunkowe wykonanie budżetu (PDF/HTML)

- <https://www.gov.pl/web/finanse/szacunek-2026> → **200**: „W okresie styczeń – październik 2026 roku szacunkowe wykonanie budżetu państwa wyniosło: dochody – 501.675,2 mln zł, wydatki – 696.887,8 mln zł, deficyt – 195.212,6 mln zł”. Załącznik `20261116_dane_szacunkowe_za_X_2026.pdf`.
- **Ocena:** to najświeższa liczba (około 16 dni po miesiącu). Trzy kwoty główne da się wziąć regexem z HTML strony zamiast z PDF. Pozostałe szczegóły są tylko w PDF.
- **Pułapka:** to szacunek, który potem zastępuje sprawozdanie operatywne. W bazie trzeba go oznaczać jako `estimate`.

### 3.12. GUS: BDL API i DBW API

- BDL: `GET https://bdl.stat.gov.pl/api/v1/subjects?format=json&page-size=5` → **200**. Temat K27 „FINANSE PUBLICZNE” obejmuje tylko budżety JST (G423, G195, G199, G425…).
  - `GET https://bdl.stat.gov.pl/api/v1/data/by-variable/76037?unit-level=0&format=json&year=2024&year=2025&year=2026` → **200**: `"name":"POLSKA","values":[{"year":"2024","val":340071338207.80},{"year":"2025","val":368939530023.19}]` (dochody gmin łącznie z miastami na prawach powiatu; brak roku 2026).
  - Nagłówki: `X-Rate-Limit-Limit: 7d`, `X-Rate-Limit-Remaining: 9999`.
  - Strona <https://api.stat.gov.pl/Home/BdlApi>: klucz opcjonalny („Użytkownicy potrzebujący większych limitów mogą się zarejestrować … Klucz API należy podawać … jako nagłówek HTTP o nazwie X-ClientId”); licencja „Creative Commons by 4.0”.
- DBW: specyfikacja `https://api-dbw.stat.gov.pl/apidocs/pl/dbw.json?lang=pl` → **200**. Obszar 30 „Budżet państwa” zawiera zmienne 152 (dochody BP), 153 (wydatki), 154 (wynik), 1556 (PDP), 1557 (dług SP)…
  - `GET https://api-dbw.stat.gov.pl/api/1.1.0/variable/variable-data-section?id-zmienna=152&id-przekroj=1117&id-rok=2025&id-okres=282&ile-na-stronie=3&numer-strony=0&lang=pl` → **200** (okres 282 = „dane roczne”). Dla `id-rok=2026` → **404**.
- **Ocena:** dobre do historii i do mierzenia skutków ustaw (CLAUDE.md, cel 3), nie do bieżącego roku. Kwartalnych danych GG w BDL/DBW nie znaleziono (**niezweryfikowane**); w praktyce pokrywa je Eurostat i aneks MF.
- **Pułapka DBW:** filtr `variable-section-periods` ignoruje zmienną. Trzeba pobrać całą listę (`ile-na-stronie=5000`, 2 strony) i przefiltrować lokalnie.

### 3.13. ZUS (FUS)

- <https://bip.zus.pl/finanse-zus-i-fus/sprawozdania-okresowe/sprawozdania-finansowe-fus> → **200**. Jedyny bieżący plik: „Informacja o wykonaniu planu finansowego Funduszu Ubezpieczeń Społecznych za okres od stycznia do marca 2026 r.”, PDF 182 kB, udostępniony 01.07.2026.
- <https://www.zus.pl/baza-wiedzy/statystyka/wazniejsze-informacje-z-zakresu-ubezpieczen-spolecznych-fundusz-ubezpieczen-spolecznych> → **200**: PDF roczny („Rok 2025”).
- Portal Statystyczny ZUS <https://psz.zus.pl/> → **200**: kategorie świadczeń, ubezpieczonych i płatników, bez finansów FUS. Na dane.gov.pl (instytucja 20) są głównie dane o świadczeniach; zbiory o finansach FUS (np. 2032, 2486) są archiwalne.
- **Ocena:** finanse FUS kwartalnie lepiej brać z arkusza FUS w szeregach czasowych MF (3.6, dane do II kw. 2026), a miesięcznie z GFS „fundusze ubezpieczeń społecznych” (3.4).
- **Pułapka:** zgadywane URL-e na zus.pl dają 404 (np. `/baza-wiedzy/statystyka/sytuacja-finansowa-fus`).

### 3.14. NFZ

- <https://www.nfz.gov.pl/bip/finanse-nfz/> → **200**. „Plan finansowy NFZ na 2026 r.” z listą zmian: zarządzenia 107/2026/DEF (05.10.2026), 86/2026/DEF (31.07.2026), 84/2026/DEF, 73/2026/DEF… Linki prowadzą do `nfz.gov.pl/zarzadzenia-prezesa/...` i `baw.nfz.gov.pl/NFZ/document/...`. Plany za lata 2023–2025 są jako XLSX (np. `/gfx/nfz/userfiles/_public/bip/finanse_nfz/2025/ostateczny_plan_finansowy_nfz_na_rok_2025.xlsx`). Sprawozdanie roczne za 2025 jest w PDF.
- `https://api.nfz.gov.pl/` → **200** („API NFZ”). Według dotychczasowej wiedzy to API kolejek i umów, nie finansów (**niezweryfikowane**, nie przeglądano endpointów).
- **Ocena:** plan NFZ trzeba pobierać z zarządzeń (format załącznika do zarządzenia 107/2026/DEF **niezweryfikowany**). Wykonanie kwartalne jest w szeregach MF (arkusz NFZ).

### 3.15. BGK

- <https://www.bgk.pl/fundusze/> i <https://www.bgk.pl/fundusz-wsparcia-sil-zbrojnych/> → **200**. Strony opisowe, bez plików z danymi finansowymi funduszy; jest link do raportu zintegrowanego `https://raportzintegrowany.bgk.pl/2025/` (rocznie). Zgadnięte adresy `/o-nas/relacje-inwestorskie/` i `/krajowy-fundusz-drogowy/` → 404.
- **Ocena:** fundusze BGK (KFD, FPC-19, FWSZ i inne) brać z arkusza BGK w szeregach MF (3.6, kwartalnie), a plany z załączników ustawy budżetowej (3.9). Bezpośredniego źródła BGK nie znaleziono.

### 3.16. NIK

- <https://www.nik.gov.pl/kontrole/analiza-budzetu-panstwa/> → **200**. „Analiza wykonania budżetu państwa i założeń polityki pieniężnej w 2025 r.” oraz „Mapa wydatków sektora publicznego w 2025 roku” (PDF/obraz, plik np. `/plik/id,32310.pdf`).
- **Ocena:** rocznie, PDF. Przydatne jako kontekst do „porównania w czasie” (CLAUDE.md), nie jako dane bieżące.

### 3.17. Rada Fiskalna

- Istnieje w 2026 r.: <https://www.radafiskalna.gov.pl/> → **200**, „Rada Fiskalna – niezależna instytucja oceniająca politykę budżetową”. Publikacje to opinie (np. „Opinia Rady Fiskalnej o projekcie ustawy budżetowej na rok 2027 z dnia 27 sierpnia 2026 roku”), komunikaty po posiedzeniach (14 października 2026) i working papers.
- WordPress REST: `GET https://www.radafiskalna.gov.pl/wp-json/wp/v2/posts?per_page=3&_fields=date,title,link` → **200**: `[{"date":"2026-11-17T16:30:00",…"Some unpleasant fiscal arithmetics of the expenditure rules for Poland (BRF Working Paper 01/2026)"},{"date":"2026-10-14T17:02:40",…"Komunikat po posiedzeniu Rady Fiskalnej w dniu 14 października 2026 roku"}…]`
- **Ocena:** nie publikuje szeregów danych. Feed WP nadaje się do automatycznego zbierania opinii i komunikatów jako kontekstu dla analizy AI.

### 3.18. NBP API

- `GET https://api.nbp.pl/api/exchangerates/rates/a/eur/last/1/?format=json` → **200**: `{"table":"A","currency":"euro","code":"EUR","rates":[{"no":"236/A/NBP/2026","effectiveDate":"2026-12-04","mid":4.4490}]}`. `…/cenyzlota?format=json` → **200**.
- **Ocena:** brak danych fiskalnych w API. Przydatne tylko do przeliczeń (dług w walutach, porównania z Eurostatem w EUR).

## 4. Rekomendacja na start POC

1. **Trezor API (MF)** jako szkielet bieżącego wykonania budżetu państwa. To jedyne prawdziwe REST API z danymi 2026 r. w pełnej klasyfikacji budżetowej (część, dział, rozdział, paragraf) i z planem po zmianach. Synchronizacja przyrostowa jest prosta: co dzień sprawdzać `miesiac=N+1`; odpowiedź 204 oznacza brak nowych danych. Pasuje do zadań cyklicznych w Ktorze bez parsowania plików.
2. **dane.gov.pl API, zbiory MF: 1076 (operatywne), 4315 (szeregi czasowe), 2862/849 (dług), 872 (JST)**. Jedno API metadanych i stałe ID zbiorów dla wielu tematów. Wykrywanie zmian przez `data_date`/`modified` zasobu. Operatywne dają gotowe agregaty (dochody według podatków, wydatki według działów, kwota z ustawy budżetowej 2026) do kontroli sum z Trezora. Szeregi dają FUS, NFZ, fundusze BGK i JST w jednym pliku. Licencje CC0/CC BY 4.0.
3. **Eurostat API** dla wskaźników sektora GG (deficyt i dług w % PKB, porównywalne z UE). Stabilne, udokumentowane, bez klucza.
4. (Opcjonalnie) **gov.pl `szacunek-2026` i `zadluzenie-skarbu-panstwa`**: scraping trzech liczb z HTML, żeby mieć szacunek około 3 tygodnie przed sprawozdaniem operatywnym i zadłużenie SP wcześniej niż na dane.gov.pl. Oznaczać jako dane wstępne.

**Czego te źródła nie pokrywają (luki):**

- **Plan budżetu 2026 w API:** endpointy `ustawa-budzetowa-*` w Trezorze kończą się na projekcie 2025. Pierwotny plan 2026 jest w XLSX (dane.gov.pl 1179, sprawozdanie operatywne); plan po zmianach w Rb-28 (`plan`).
- **Miesięczne dane FUS i NFZ w ujęciu planu finansowego:** jest tylko kasowe GFS dla funduszy ubezpieczeń społecznych (miesięcznie) i kwartalne szeregi MF. Plan NFZ 2026 jest wyłącznie w zarządzeniach Prezesa NFZ.
- **Fundusze BGK:** tylko kwartalnie z MF (6 największych funduszy), bez planu w strukturze maszynowej poza załącznikami ustawy budżetowej. Brak bieżących danych o długu tych funduszy poza agregatem PDP/EDP.
- **Sektor GG (ESA) w trakcie roku:** tylko kwartalnie, z opóźnieniem około 4 miesięcy (Eurostat, aneks MF). Miesięcznego deficytu GG nie ma.
- **Najświeższy miesiąc** (szacunek) jest tylko w PDF/HTML. Brak tam działów i podatków.
- **Wpływy podatkowe według podatków miesięcznie** są w operatywnych (XLSX), ale nie w Trezorze w formie gotowej (wymaga agregacji paragrafów Rb-27).
- **JST:** tylko kwartalnie (Rb-27S/28S), duże pliki CSV.
- **NIK, Rada Fiskalna:** tekst, bez danych.

## 5. Rzeczy niezweryfikowane

- Licencja samego Trezor API (na stronie API brak zapisu; CC0 wynika z metadanych dane.gov.pl, dataset 2659).
- Licencja / warunki ponownego wykorzystania załączników na gov.pl (strony MF z regulaminem nie dały się otworzyć: nieistniejące adresy przekierowują na stronę główną).
- Dokładny dzień publikacji kolejnych miesięcy w Trezor API (zaobserwowano tylko stan: M09 jest, M10 nie ma na 2026-12-05).
- Czy pole `uwagi` „[Niestandardowa ścieżka przekazania]” w Trezorze może powodować podwójne liczenie przy sumowaniu.
- Stabilność URL-i załączników gov.pl (UUID) po podmianie pliku.
- Który załącznik ustawy budżetowej 2026 zawiera plany funduszy celowych i BGK.
- Format załącznika z planem NFZ 2026 (zarządzenie 107/2026/DEF).
- Zakres endpointów `api.nfz.gov.pl` (założono, że nie ma finansów).
- Limity zapytań DBW GUS i dane.gov.pl (nie zaobserwowano nagłówków).
- Istnienie kwartalnych danych GG w BDL/DBW (nie znaleziono).
- Czy kolumny w sprawozdaniach operatywnych przesuwają się między latami (jak w zbiorze 163).
- Dane NBP o należnościach i zobowiązaniach sektora GG w statystyce monetarnej (nie sprawdzano).
