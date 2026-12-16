# Tabela OSR: poprawne kwoty w starszych i nietypowych układach

Zgłoszenia #51 i #76, pull request #91.

## Co się zmieniło

Tabela „Wpływ na budżet według rządu (OSR)” na stronie ustawy pokazuje teraz poprawne kwoty dla druków, które wcześniej się psuły:

- **Tabele w tysiącach złotych** (np. druki 127, 128, 142) są przeliczane na miliony. Wcześniej kwota 4 000 000 tys. zł była czytana jako trzy liczby: 4, 0 i 0.
- **Kwota tylko w roku 0** trafia do roku 0. Wcześniej, gdy pozostałe kolumny lat były puste, przesuwała się do kolejnych lat.
- **Myślnik w miejscu zera i kropka jako separator tysięcy** („4.354,0”) są czytane poprawnie (druk 2178).
- **Wiersz rozbity w PDF na kilka linii**, z kwotami nad i pod nazwą, jest składany w jeden. Tak samo nazwa jednostki zapisana w dwóch liniach, np. „Fundusz Rekompensat Pośrednich Kosztów Emisji”.
- **Druga, pomocnicza tabela z „Dodatkowych informacji”** nie trafia już do tabeli skutków (druk 2178).
- **Lata kalendarzowe** są brane z nagłówka także wtedy, gdy kolumna 0 to rok albo gdy lata stoją jedna pod drugą.
- **Pusta kolumna „Łącznie”**: podajemy sumę lat.

## Co to daje czytelnikowi

Skutki dla budżetu nie są już zawyżone tysiąc razy ani przypisane do złego roku. Te same liczby trafią później do analizy AI jako fakty.

## Czego nie zrobiono

- Część druków ma w PDF komórkę rozbitą na kilka linii albo kolumny przesunięte na drugiej stronie. Wtedy kwoty dalej trafiają do złych lat. Sprawdziliśmy losową próbkę 45 rządowych druków obecnej kadencji. Poprawną tabelę ma teraz 19 druków, wcześniej 17. Wierszy z błędem jest 89, wcześniej 106. Import zapisuje przy takich drukach ostrzeżenie, ale tabela i tak trafia na stronę.
- Żeby poprawki objęły dane w bazie, trzeba przeliczyć zapisane druki: `source=sejm&term=10&year=<rok>&rederive=true` dla lat 2023–2026.
