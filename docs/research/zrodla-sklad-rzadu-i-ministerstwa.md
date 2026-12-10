# Źródła o składzie rządu, ministrach i ministerstwach (stan na 2026-12-10)

Research do #55. Wszystkie zapytania wykonano 2026-12-10: do API ELI i API Sejmu, `api.dane.gov.pl`, Wikidata (SPARQL) oraz stron gov.pl. Treść aktów odczytano z PDF przez `pdftotext -layout`. Wszystko, czego nie sprawdzono zapytaniem, ma oznaczenie **niezweryfikowane**.

## 1. Krótkie podsumowanie

- **Ministrowie (skład Rady Ministrów):** najlepszym źródłem są postanowienia Prezydenta w Monitorze Polskim, dostępne przez API ELI. Dają pełną historię z datami. Tekst jest tylko w PDF.
- **Wiceministrowie (sekretarze i podsekretarze stanu):** nie ma źródła z historią powołań, bo tych powołań nie ogłasza się w Monitorze Polskim. Dla stanu bieżącego są strony „Kierownictwo” ministerstw na gov.pl. Częściowym śladem w czasie są odpowiedzi na interpelacje w API Sejmu.
- **Ministerstwa:** zakres, utworzenie i strukturę opisują akty w Dzienniku Ustaw i Monitorze Polskim, także dostępne przez API ELI.
- **Odrzucone:** Wikidata (niepełna) i zbiory dane.gov.pl (nie ma w nich składu rządu).

## 2. Skład Rady Ministrów

| Źródło | Co daje | Ocena |
|---|---|---|
| **Monitor Polski w API ELI**: postanowienia Prezydenta | Powołania, odwołania, zmiany w składzie, dymisje, desygnowanie; data i urząd | Źródło prawdy z pełną historią. Potrzebny parser PDF |
| **gov.pl/web/gov/rada-ministrow** | Obecny skład: imię i nazwisko w mianowniku i pełna nazwa urzędu | Tylko stan bieżący; nadaje się do sprawdzania wyniku z ELI. Treść na CC BY-SA |
| Wikidata | Dla trzeciego rządu Donalda Tuska (Q123752134) przez `P39` z kwalifikatorem `P5054` tylko 5 wpisów, z niespójnymi nazwami urzędów | Odrzucone |

**Wyszukiwanie w ELI:**

```
https://api.sejm.gov.pl/eli/acts/search?publisher=MP&year=RRRR&title=Rady Ministrów&limit=500
```

Z wyników bierzemy akty, których tytuł zaczyna się od „Postanowienie Prezydenta”. Fraza „w składzie Rady Ministrów” nie wystarcza (zob. #55). Pole `textHTML` ma wartość `false`, więc treść jest tylko pod `/eli/acts/MP/{rok}/{poz}/text.pdf`.

**Akty znalezione 2026-12-10:**

| Rok | Liczba | Akty |
|---|---|---|
| 2025 | 4 | MP/2025/55 („o zmianie w składzie”), MP/2025/56 („o powołaniu w skład”), MP/2025/689, MP/2025/690 (oba 24 lipca) |
| 2026 | 4 | MP/2026/808 (sierpień), MP/2026/1165, MP/2026/1166, MP/2026/1168 (listopad) |

Dla porównania: w 2023 r. było 15 takich aktów (z #55).

**Skład według gov.pl, stan 2026-12-10:**

| Osoba | Urząd |
|---|---|
| Donald Tusk | Prezes Rady Ministrów |
| Władysław Kosiniak-Kamysz | Wiceprezes Rady Ministrów, Minister Obrony Narodowej |
| Radosław Sikorski | Wiceprezes Rady Ministrów, Minister Spraw Zagranicznych |
| Krzysztof Gawkowski | Wiceprezes Rady Ministrów, Minister Cyfryzacji |
| Andrzej Domański | Wiceprezes Rady Ministrów, Minister Finansów i Gospodarki |
| Wojciech Balczun | Minister Aktywów Państwowych |
| Agnieszka Bartol | Minister Funduszy i Polityki Regionalnej |
| Marta Cienkowska | Minister Kultury i Dziedzictwa Narodowego |
| Agnieszka Dziemianowicz-Bąk | Ministra Rodziny, Pracy i Polityki Społecznej |
| Jan Grabiec | Minister – Członek Rady Ministrów, Szef Kancelarii Prezesa Rady Ministrów, Przewodniczący Komitetu do spraw Pożytku Publicznego |
| Paulina Hennig-Kloska | Minister Klimatu i Środowiska |
| Marcin Kierwiński | Minister Spraw Wewnętrznych i Administracji |
| Dariusz Klimczak | Minister Infrastruktury |
| Marcin Kulasek | Minister Nauki i Szkolnictwa Wyższego |
| Stefan Krajewski | Minister Rolnictwa i Rozwoju Wsi |
| Miłosz Motyka | Minister Energii |
| Barbara Nowacka | Minister Edukacji |
| Jakub Rutnicki | Minister Sportu i Turystyki |
| Tomasz Siemoniak | Minister, członek Rady Ministrów, Koordynator Służb Specjalnych |
| Jolanta Sobierańska-Grenda | Minister Zdrowia |
| Waldemar Żurek | Minister Sprawiedliwości |

Strona nie podaje daty ostatniej zmiany treści.

## 3. Wiceministrowie (sekretarze i podsekretarze stanu)

Sekretarza i podsekretarza stanu powołuje i odwołuje Prezes Rady Ministrów (art. 37 ust. 3–4 ustawy o Radzie Ministrów). Ustawa o ogłaszaniu aktów normatywnych nie wymienia tych powołań wśród aktów ogłaszanych w Monitorze Polskim (art. 10).

| Źródło | Co daje | Ocena |
|---|---|---|
| **Strony „Kierownictwo” ministerstw** na gov.pl, np. `gov.pl/web/finanse/kierownictwo`, `gov.pl/web/zdrowie/kierownictwo` | Obecny skład: osoba i stanowisko (Sekretarz Stanu, Podsekretarz Stanu, Dyrektor Generalny) | Dobre dla stanu bieżącego |
| **API Sejmu, odpowiedzi na interpelacje** (`/sejm/term{N}/interpellations`, pole `replies[].from`) | Np. „Sekretarz stanu Dariusz Standerski”, data odpowiedzi, adresat w `to` (np. „minister cyfryzacji”) | Częściowe |
| Dzienniki urzędowe ministerstw (zarządzenia o zakresie czynności członków kierownictwa) | Podział zadań z nazwiskami | Każde ministerstwo ma osobny serwis, bez wspólnego API. Nie polecane |

**Uwagi do stron „Kierownictwo”:**

- Adresy nie mają jednego wzoru, np. `cyfryzacja/kierownictwo-ministerstwa`.
- Strony części ministerstw (np. Zdrowia) mają historię zmian w stylu BIP, ale widać w niej tylko daty wersji, a nie dawną treść.

**Uwagi do odpowiedzi na interpelacje:**

- Pokazują, że dana osoba pełniła funkcję w dniu odpowiedzi. Nie dają dat powołania ani odwołania.
- Pisownia jest niejednolita, np. „Sekretarz stanu Marek Gzik” obok „sekretarz stanu w Ministerstwie Nauki i Szkolnictwa Wyższego - Marek Gzik”.

## 4. Ministerstwa: zakres, istnienie i struktura

Wszystkie akty są w API ELI, z treścią tylko w PDF.

| Co | Akt i wyszukiwanie w ELI | Przykłady |
|---|---|---|
| Działy administracji rządowej | Ustawa o działach administracji rządowej, tekst jednolity: `publisher=DU&title=o działach administracji rządowej` | DU/2026/1226 (obwieszczenie Marszałka Sejmu z 2026-09-01, obowiązujący) |
| Który minister kieruje którymi działami | Rozporządzenia Prezesa RM „w sprawie szczegółowego zakresu działania Ministra …”: `publisher=DU&year=RRRR&title=szczegółowego zakresu działania` | 19 aktów w 2025 r., m.in. DU/2025/1005 (Sprawiedliwość), DU/2025/1004 (Zdrowie), DU/2025/1001 (Energia) |
| Utworzenie, przekształcenie lub zniesienie ministerstwa | Rozporządzenia Rady Ministrów: `publisher=DU&year=RRRR&title=Ministerstwa` | DU/2025/1141 (utworzenie Ministerstwa Energii), DU/2025/1140 (przekształcenie MKiŚ), DU/2025/1076 (przekształcenie MSZ) |
| Struktura wewnętrzna (departamenty) | Zarządzenia Prezesa RM „w sprawie nadania statutu Ministerstwu …” w Monitorze Polskim: `publisher=MP&year=RRRR&title=statutu Ministerstw` | MP/2025/894 (Energia), MP/2025/1064 (Rolnictwo); 2024: 32 akty, 2025: 15 |
| Lista ministerstw z adresem strony | `https://api.dane.gov.pl/1.4/institutions?q=Ministerstwo` | 19 ministerstw z identyfikatorem i adresem `gov.pl/web/<slug>` (np. MF = 13, Energia = 5899) |

Uwaga do dane.gov.pl: nazwy instytucji bywają nieaktualne. Na przykład jest „Ministerstwo Finansów”, choć minister to „Minister Finansów i Gospodarki”.

**Nazwy urzędów a nazwy ministerstw.** Urząd ministra nie zawsze odpowiada nazwie ministerstwa: „Minister Finansów i Gospodarki” kieruje „Ministerstwem Finansów”, a „Minister Edukacji” „Ministerstwem Edukacji Narodowej”. Do tego dochodzą:

- odmiana: w postanowieniach urząd stoi w dopełniaczu, na gov.pl w mianowniku;
- zmiany nazw resortów w czasie;
- urzędy bez resortu, np. „Minister – Członek Rady Ministrów”.

Tabela ujednolicenia nazw z #55 jest konieczna. Pomocny może być słownik dysponentów części budżetowych z Trezora, który już pobieramy (`/slownik/dysponenci`); nie sprawdzono tego (**niezweryfikowane**).

## 5. Rekomendacja dla #55

1. **Źródło prawdy:** postanowienia Prezydenta z Monitora Polskiego przez API ELI, od 2023 r. W 2026 r. doszły cztery akty (MP/2026/808, MP/2026/1165, MP/2026/1166, MP/2026/1168).
2. **Test stanu bieżącego:** skład odtworzony z ELI na dziś ma się zgadzać ze stroną gov.pl/web/gov/rada-ministrow (tabela w punkcie 2 to stan z 2026-12-10).
3. **Wiceministrowie zostają pominięci.** Gdyby wrócili do zakresu: stan bieżący ze stron „Kierownictwo” i obecność w danym dniu z `replies[].from` w API Sejmu. Pełnej historii powołań z tego nie odtworzymy.
4. **Ministerstwa jako osobne, późniejsze zgłoszenie:** działy, zakres działania ministrów, utworzenia i przekształcenia z ELI. Przyda się m.in. do pokazania, który resort odpowiada za projekt rządowy.

## 6. Źródła i podstawa prawna

- **Konstytucja RP** (Dz.U. 1997 nr 78 poz. 483), art. 154 i 161: powołanie Rady Ministrów i zmiany w jej składzie. **Niezweryfikowane** w tym researchu, z wiedzy ogólnej.
- **Ustawa o ogłaszaniu aktów normatywnych**, tekst jednolity Dz.U. 2019 poz. 1461, art. 10 ust. 2 pkt 4 lit. d–f: w Monitorze Polskim ogłasza się postanowienia Prezydenta o powołaniu Prezesa Rady Ministrów i Rady Ministrów, o przyjęciu dymisji i o zmianach w składzie. https://api.sejm.gov.pl/eli/acts/DU/2019/1461/text.pdf. Nie sprawdzono, czy jest nowszy tekst jednolity.
- **Ustawa o Radzie Ministrów**, tekst jednolity Dz.U. 2025 poz. 780, art. 37 ust. 3–4. https://api.sejm.gov.pl/eli/acts/DU/2025/780/text.pdf
- **Ustawa o działach administracji rządowej**, tekst jednolity Dz.U. 2026 poz. 1226. https://api.sejm.gov.pl/eli/acts/DU/2026/1226
- **Postanowienia Prezydenta RP:**
  - z 2025 r. nr 1131.2.2025 o powołaniu w skład Rady Ministrów, M.P. 2025 poz. 56: https://eli.gov.pl/eli/MP/2025/56/ogl
  - z 24.07.2025 nr 1131.28.2025 o zmianie w składzie Rady Ministrów, M.P. 2025 poz. 690: https://api.sejm.gov.pl/eli/acts/MP/2025/690
  - z listopada 2026 nr 1131.33.2026 o zmianie w składzie Rady Ministrów, M.P. 2026 poz. 1168: https://api.sejm.gov.pl/eli/acts/MP/2026/1168
- **Rozporządzenie Prezesa RM z 25.07.2025 w sprawie szczegółowego zakresu działania Ministra Sprawiedliwości**, Dz.U. 2025 poz. 1005. https://api.sejm.gov.pl/eli/acts/DU/2025/1005
- **Rozporządzenie Rady Ministrów z 18.08.2025 w sprawie utworzenia Ministerstwa Energii**, Dz.U. 2025 poz. 1141. https://api.sejm.gov.pl/eli/acts/DU/2025/1141
- **Zarządzenie nr 48 Prezesa RM z 3.09.2025 w sprawie nadania statutu Ministerstwu Energii**, M.P. 2025 poz. 894. https://api.sejm.gov.pl/eli/acts/MP/2025/894
- **Skład Rady Ministrów**, KPRM: https://www.gov.pl/web/gov/rada-ministrow
- **Zakres obowiązków członków Rady Ministrów**, KPRM: https://www.gov.pl/web/premier/zakres-obowiazkow-czlonkow-rady-ministrow2
- **Kierownictwo ministerstw:**
  - Ministerstwo Finansów: https://www.gov.pl/web/finanse/kierownictwo
  - Ministerstwo Zdrowia: https://www.gov.pl/web/zdrowie/kierownictwo
  - KPRM: https://www.gov.pl/web/premier/kierownictwo-kprm4
- **API Sejmu, interpelacje 10. kadencji:** https://api.sejm.gov.pl/sejm/term10/interpellations
- **dane.gov.pl, instytucje:** https://api.dane.gov.pl/1.4/institutions?q=Ministerstwo
- **Wikidata, trzeci rząd Donalda Tuska** (Q123752134): https://www.wikidata.org/wiki/Q123752134
