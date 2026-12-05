# Brief funkcjonalny UI: Państwo RP (POC, faza 1)

Wsad do narzędzi projektowych (Google Stitch, Claude) w celu wygenerowania **trzech propozycji** kolorystyki i układu. Opisuje, co aplikacja będzie umiała po zakończeniu fazy 1 (zgłoszenia 01–13 w `.scratch/poc-ustawy-budzet-2026/`).

---

## 1. Czym jest produkt

**Państwo RP** to serwis webowy, który tłumaczy na zwykły język, co dzieje się w polskim prawie i finansach państwa. W fazie 1 pokazuje:
- **ustawy**: jakie projekty ustaw są w toku w Sejmie, które ustawy podpisał Prezydent, przez jakie etapy przeszły, co zmieniają i ile mają kosztować według rządu;
- **budżet państwa na 2026 rok**: plan i bieżące wykonanie dochodów, wydatków i deficytu.

**Odbiorca:** obywatel bez wiedzy prawniczej, a także dziennikarz i student. Ma zrozumieć sytuację w 30 sekund i móc zejść do szczegółów.

**Ton:** rzetelny, spokojny, neutralny politycznie. Bez barw partyjnych, bez czerwono-zielonego „dobrze/źle” przy ocenach politycznych. Dane urzędowe z odwołaniem do źródła. Bliżej serwisu publicznego, np. GOV.UK, niż medium informacyjnego.

**Język interfejsu:** polski.

**Urządzenia:** najpierw desktop, ale układ musi być responsywny, bo później powstanie aplikacja mobilna.

---

## 2. Ekrany

Aplikacja ma **3 ekrany** i wspólną nawigację: *Ustawy* (lista) i *Budżet 2026*. Szczegóły ustawy otwiera się z listy.

### Ekran 1: Lista ustaw

**Cel:** zobaczyć, co dzieje się w prawie w 2026 roku.

Elementy:
- **Dwie zakładki:**
  - **Projekty ustaw**: w toku, przed podpisem Prezydenta, także zawetowane;
  - **Ustawy**: podpisane przez Prezydenta.
- **Wyszukiwarka** po tytule.
- **Filtr statusu** (tylko w zakładce Projekty ustaw), z liczbą rekordów przy każdym statusie: *w Sejmie*, *uchwalony przez Sejm*, *w Senacie*, *u Prezydenta*, *weto*, *skierowany do TK*, *odrzucony*.
- **Karta lub wiersz rekordu:**
  - numer druku (np. „druk 3136”);
  - tytuł, często długi, do ok. 250 znaków, więc trzeba zaprojektować przycinanie;
  - wnioskodawca: *rządowy*, *poselski*, *senacki*, *prezydencki*, *obywatelski*, *komisyjny*;
  - najważniejsze daty: wpłynięcie, uchwalenie, podpis;
  - dla projektu: **status** jako miniatura postępu (gdzie jest na ścieżce Sejm → Senat → Prezydent), nie sama kolorowa etykieta;
  - dla ustawy: etykieta **„obowiązuje”** albo **„czeka na wejście w życie (od 1.01.2027)”**.
- Stany: ładowanie, brak wyników, błąd.

Skala: kilkaset rekordów rocznie. Potrzebne stronicowanie albo przewijanie.

### Ekran 2: Szczegóły ustawy lub projektu ustawy

**Cel:** zrozumieć jedną ustawę: jak powstawała, co zmienia, ile kosztuje.

Sekcje, w kolejności ważności:

1. **Nagłówek:** tytuł, numer druku, wnioskodawca, status lub etykieta wejścia w życie, a dla ustawy także „Dz.U. 2026 poz. 1540, ogłoszona 23.11.2026”. Linki do strony Sejmu i do ISAP.
2. **Graf przebiegu procesu legislacyjnego.** To najważniejszy element wizualny ekranu: **graf lub oś etapów**, a nie lista kolorowych etykiet.
   - Każdy etap ma nazwę i datę. Zaznaczone jest miejsce, w którym projekt jest teraz.
   - Proces bywa nieliniowy: ponowne skierowanie do komisji, powrót z Senatu do Sejmu, weto i ponowne głosowanie. Graf musi pokazać rozgałęzienia i powroty.
   - Przy etapie głosowania widać wynik (za, przeciw, wstrzymujący się).
3. **Wynik głosowania nad całością:** za, przeciw, wstrzymujący się, np. jako pasek proporcji.
4. **Na co wpływa (akty zmieniane):** lista ustaw, które ta ustawa zmienia. Przy każdej:
   - dzień wejścia w życie;
   - **zasięg**: liczba aktów wykonawczych i orzeczeń TK, które pokazują, jak szeroko zmiana się rozchodzi;
   - link do ISAP.
5. **Akty przywołane** (tylko dla projektów jeszcze nieogłoszonych): ustawy wymienione w tekście projektu. Muszą być **wizualnie odróżnione od aktów zmienianych** i opisane jako „niepotwierdzone: przywołane w tekście projektu”.
6. **Wpływ na budżet (OSR):** tabela prognozy rządu na 10 lat w mln zł z wierszami *Dochody*, *Wydatki*, *Saldo* oraz kolumną *Łącznie*.
   - Wyraźny dopisek: „prognoza rządu z projektu ustawy, nie wykonanie”.
   - Wartości dodatnie i ujemne muszą być czytelne bez polegania wyłącznie na kolorze.
   - Stan pusty: „OSR niedostępny (projekt nierządowy albo brak oceny skutków)”.
   - Możliwa sekcja rozwijana z oryginalnym tekstem OSR.
7. **Analiza AI:** placeholder z oznaczeniem **„wkrótce”**. W przyszłości będzie tu streszczenie prostym językiem, kogo ustawa dotyczy i jakie ma skutki, z oznaczeniem „treść wygenerowana automatycznie”. Projekt musi przewidzieć, jak treść AI będzie wizualnie oddzielona od danych urzędowych.
8. **Stopka rekordu:** „dane pobrane: 05.12.2026 03:12”, źródła.

### Ekran 3: Budżet państwa 2026

**Cel:** zrozumieć stan budżetu państwa w tym roku.

Elementy:
- **Trzy kafle:** *Dochody*, *Wydatki*, *Deficyt*. Każdy pokazuje wykonanie, plan i procent wykonania planu, np. „438,8 mld zł z 632,8 mld zł (69%)”.
  - Dopisek: „plan po zmianach”.
  - Dopisek: „dane do końca września 2026”, bo wykonanie jest częściowe.
- **Wykres wykonania narastająco miesiąc po miesiącu** (I–XII): dochody i wydatki narastająco na tle planu rocznego. Miesiące bez danych są widoczne jako przyszłe.
- **Dochody według źródeł:** VAT, akcyza, CIT, PIT, podatek od gier, pozostałe podatki, dochody niepodatkowe, środki z UE. Plan i wykonanie, np. jako słupki poziome.
- **Wydatki według działów:** ok. 30 działów, m.in. obowiązkowe ubezpieczenia społeczne, obrona narodowa, obsługa długu publicznego, rodzina, ochrona zdrowia, szkolnictwo wyższe i nauka. Pokazujemy 15 największych i „pozostałe”, plan i wykonanie.
- Każdy wykres ma **dokładne wartości po najechaniu** i **tabelę danych** (rozwijaną albo przełącznik wykres/tabela).
- Notka: „dane historyczne (porównanie z latami 2015–2025): wkrótce”.

---

## 3. Przykładowe dane do makiet (prawdziwe)

**Ustawa: druk 3136**
- Tytuł: „Ustawa o zmianie ustawy o podatku akcyzowym oraz ustawy o świadczeniach opieki zdrowotnej finansowanych ze środków publicznych”, wnioskodawca: rządowy.
- Etapy:

| Data | Etap |
|---|---|
| 24.09.2026 | projekt wpłynął do Sejmu |
| 28.09.2026 | skierowano do I czytania |
| 08.10.2026 | I czytanie (głosowanie nad wnioskiem o odrzucenie) |
| 21.10.2026 | praca w komisji (sprawozdanie) |
| 21.10.2026 | II czytanie, ponownie skierowano do komisji |
| 22.10.2026 | praca w komisji po II czytaniu |
| 22.10.2026 | III czytanie, uchwalono (głosowanie nad całością) |
| 27.10.2026 | stanowisko Senatu: bez poprawek |
| 28.10.2026 | przekazano Prezydentowi |
| 18.11.2026 | Prezydent podpisał |

- Ogłoszenie: Dz.U. 2026 poz. 1540, 23.11.2026.
- Zmienia:
  - ustawę o podatku akcyzowym: wchodzi w życie 1.01.2027, 374 akty wykonawcze, 1 orzeczenie TK;
  - ustawę o świadczeniach opieki zdrowotnej: wchodzi w życie 1.01.2027, 887 aktów wykonawczych.
- OSR (mln zł), lata 2027–2036: dochody ogółem +1800 rocznie, łącznie +18 000. W tym budżet państwa +400 rocznie (łącznie +4 000), NFZ +1400 rocznie (łącznie +14 000). Wydatki: brak. Saldo: +18 000.

**Ustawa: druk 3137** (zmiana PIT i CIT, rządowa, podpisana 27.11.2026)
- Zmienia 3 ustawy podatkowe, wejście w życie 1.01.2027.
- OSR, lata 2026–2036: dochody od 0 do −33 rocznie, **łącznie −284 mln zł** (przykład wartości ujemnych).

**Projekt ustawy w toku**
- Przykład: druk 3245 (VAT), status *u Prezydenta*.
- Akty przywołane: ustawa o podatku od towarów i usług.
- Brak aktów zmienianych, bo projekt jeszcze nie jest ogłoszony.

**Budżet: skala liczb.** To dane 2025 z prawdziwego sprawozdania, do makiety 2026.
- Plan: dochody 632,8 mld zł, wydatki 921,6 mld zł, deficyt 288,8 mld zł.
- Wykonanie 2025: dochody 594,5, wydatki 870,2, deficyt 275,7 mld zł.
- Dochody 2025 (mld zł): VAT 321,6, akcyza 92,5, CIT 63,7, PIT 28,8, dochody niepodatkowe 62,1.
- Największe wydatki 2025 (mld zł): ubezpieczenia społeczne 162,8, obrona narodowa 108,9, obsługa długu 107,5, rodzina 103,1, różne rozliczenia 88,8, administracja publiczna 52,9, ochrona zdrowia 48,6.

---

## 4. Zasady projektowe (stałe)

- **Fakty oddzielone od interpretacji:**
  - dane urzędowe (głosowania, kwoty, daty) wyglądają inaczej niż prognozy (OSR);
  - przyszła treść AI ma jeszcze inny, trzeci wygląd.
- **Neutralność:** brak kolorów i symboli kojarzonych z partiami. Wyniki głosowań i kwoty to dane, nie oceny.
- **Status nigdy wyłącznie kolorem.** Zawsze kształt, ikona albo tekst, czyli graf lub postęp. Dotyczy też wykresów: legenda i etykiety obok koloru.
- **Dostępność:**
  - kontrast co najmniej WCAG AA;
  - obsługa klawiaturą i widoczny fokus;
  - graf przebiegu czytelny także jako lista dla czytników ekranu.
- **Długie polskie tytuły i nazwy** (np. „Ustawa z dnia 27 sierpnia 2004 r. o świadczeniach opieki zdrowotnej finansowanych ze środków publicznych”) muszą się mieścić.
- **Liczby po polsku:** „438,8 mld zł”, spacja jako separator tysięcy, przecinek dziesiętny, daty „23.11.2026”.
- **Źródło przy danych:** każda sekcja ma dyskretny link „źródło: Sejm / ELI / Ministerstwo Finansów”.

---

## 5. Czego oczekujemy od narzędzia

1. **Trzy wyraźnie różne propozycje**, każda z trzema ekranami (lista, szczegóły ustawy druk 3136, budżet 2026). Różnice dotyczą kolorystyki, typografii i charakteru (np. urzędowo-spokojny, redakcyjny, nowoczesny dashboard), a nie tylko odcieni.
2. **Dla każdej propozycji zestaw tokenów do eksportu:**
   - kolory: tło, powierzchnie, tekst główny i drugorzędny, akcent, obramowania, stany (informacja, ostrzeżenie, sukces, błąd);
   - **paleta wykresów**: min. 4 kolory serii rozróżnialne dla daltonistów, plus wariant dla planu i dla wykonania;
   - typografia: fonty nagłówków i tekstu, skala rozmiarów;
   - odstępy, zaokrąglenia, cienie.
3. **Stany:** ładowanie, pusty wynik, brak OSR, „Analiza AI: wkrótce”, dane częściowe w budżecie.
4. **Wariant ciemny:** opcjonalny, mile widziany.

Tokeny zostaną przeniesione do motywu biblioteki komponentów **astryx** (`@astryxdesign/core`, motyw jako warstwa zmiennych CSS). Projekt powinien więc opierać się na typowych komponentach: karty, tabele, zakładki, filtry, kafle statystyk, wykresy liniowe i słupkowe, oś czasu.

---

## 6. Poza zakresem fazy 1 (nie projektować, najwyżej zaznaczyć miejsce)

- Treść analizy AI (tylko placeholder „wkrótce”).
- Dane historyczne i porównania lat (tylko notka „wkrótce”).
- Finanse publiczne poza budżetem państwa: dług, deficyt sektora, ZUS, NFZ, samorządy (faza 2).
- Logowanie, konta, powiadomienia, aplikacja mobilna.
