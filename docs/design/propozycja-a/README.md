# Wybrana propozycja UI: A (urzędowo-spokojna)

Decyzja z 2026-12-05 (zgłoszenie 09). To jedyne źródło decyzji projektowych dla frontu w fazie 1.

## Dlaczego A

Wybór wizualny autora projektu: ten kierunek po prostu najbardziej mu się podoba. Propozycje B (redakcyjna) i C (dashboard) odrzucone. Wszystkie trzy wygenerowano w Claude Design z [briefu funkcjonalnego](../brief-funkcjonalny.md).

## Co jest w katalogu

- `zrzuty/`: pięć ekranów w szerokości 1280 px:
  - `01-lista-projekty.png`: lista, zakładka *Projekty ustaw*;
  - `02-lista-ustawy.png`: lista, zakładka *Ustawy*;
  - `03-szczegoly-3136.png`: szczegóły druku 3136;
  - `04-budzet-2026.png`: budżet państwa 2026;
  - `05-tokeny-i-stany.png`: tokeny i stany (ładowanie, pusty wynik, błąd, brak OSR, wartości ujemne OSR, „Analiza AI: wkrótce”, dane częściowe).
- `tokeny.css`: tokeny do motywu astryx (kolory jasne i ciemne, paleta wykresów, typografia, odstępy, kształt).
- `zrodla/`: źródła makiet z eksportu Claude Design. Podgląd: `python3 -I -m http.server` w tym katalogu i otwarcie `Main.dc.html` (lista), `A-Ustawa.dc.html`, `A-Budzet.dc.html` albo `A-Tokeny.dc.html`.

Dane w makietach są częściowo przykładowe: liczby głosów, wartości miesięczne 2026, rekordy listy poza drukami 3136, 3137 i 3245. Każdy ekran ma o tym dopisek.

## Co ma zostać

- Charakter serwisu publicznego: jeden krój (Source Sans 3), duży tekst bazowy (19 px), ostre krawędzie (zaokrąglenie 0), brak cieni. Hierarchię budują obramowania i pas 8 px u góry kafli.
- Jedyny kolor akcentu to granat. Żółty służy wyłącznie do fokusu (żółta obwódka plus ciemny pierścień).
- Trzy warstwy treści o różnym wyglądzie: fakt (ramka ciągła), prognoza OSR (ramka przerywana, ciepłe tło, etykieta „PROGNOZA”), treść AI (ramka kropkowana, fiolet).
- Status nigdy wyłącznie kolorem: znaczniki ✓ ● ○ ■ i tekst. Serie na wykresach mają znaczniki kształtu. Kwoty OSR mają znak +/− i opis.
- Graf przebiegu procesu jako pionowa oś czasu (`<ol>`), grupowana po instytucjach (Sejm, Senat, Prezydent, Dziennik Ustaw). Powrót do wcześniejszego etapu to wcięcie z opisem „↩ powrót do komisji…”. Etap obecny ma etykietę „TU JEST TERAZ”, a etap przyszły kropkę przerywaną.
- Przy każdej sekcji dyskretny link „źródło: …”, na końcu rekordu „Dane pobrane: …”.

## Czego unikać

- Zaokrągleń, cieni, gradientów i drugiego koloru akcentu.
- Czerwono-zielonego „dobrze/źle” przy danych politycznych.
- Kolorowych etykiet zamiast grafu i postępu.

## Znane miejsca do poprawy przy implementacji

- Tabela OSR (10 lat i kolumna „Łącznie”) nie mieści się w kolumnie treści obok bocznego spisu „Na tej stronie”. Potrzebne jest przewijanie poziome z widocznym sygnałem albo szerszy układ sekcji.
- Makiety sprawdzono tylko w szerokości 1280 px. Układ na telefonie trzeba zaprojektować i sprawdzić przy implementacji (zob. regułę jakości frontu w `CLAUDE.md`).
