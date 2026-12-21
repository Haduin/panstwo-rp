# Ustawy i projekty ustaw

## Co widać

Lista (`/`) ma dwie zakładki: „Projekty ustaw” i „Ustawy”. Projekty można zawęzić według statusu: w Sejmie, w Senacie, uchwalony i czeka na Prezydenta, u Prezydenta, weto, skierowany do Trybunału Konstytucyjnego, odrzucony. Ustawy statusu nie mają, tylko daty uchwalenia i podpisu. Jest wyszukiwarka po tytułach. Przy każdej pozycji widać numer druku, kto złożył projekt (rząd, posłowie, Senat, Prezydent, obywatele, komisja), daty i pasek kroków Sejm → Senat → Prezydent. Ustawa ogłoszona ma etykietę „obowiązuje” albo „czeka na wejście w życie”.

Strona ustawy lub projektu (`/ustawy/{nr druku}`) zaczyna się od statusu, dat i linków do strony druku w Sejmie i tekstu w ISAP. Dalej, zależnie od rodzaju projektu:

- Wnioskodawcy projektu poselskiego: liczba podpisów, kto reprezentuje wnioskodawców i pełna lista podpisanych. Druk, który jest tylko skanem, podpisów nie pokazuje.
- Przedstawiciel rządu przy projekcie rządowym: urząd z pisma przewodniego i osoba, która w dniu wpłynięcia projektu kierowała tym urzędem, z linkiem do postanowienia w Monitorze Polskim.
- Przebieg prac: etapy w Sejmie, Senacie, u Prezydenta i w Dzienniku Ustaw, z zaznaczonym miejscem „tu jest teraz”, powrotami do komisji, sprawozdaniami komisji i wynikami głosowań.
- Głosowanie nad całością: wynik trzeciego czytania, wynik według klubów i głosy imienne, z linkiem do pełnej strony głosowania.
- Na co wpływa: dla ustawy ogłoszonej lista ustaw, które zmienia, z datą wejścia zmiany w życie i liczbą aktów wykonawczych oraz orzeczeń TK zmienianej ustawy. Dla projektu zamiast tego „akty przywołane” w tekście, oznaczone jako niepotwierdzone, bo projekt może akt tylko wspominać, a nie zmieniać.
- Wpływ na budżet według rządu (OSR): tabela z oceny skutków regulacji, w mln zł na 10 lat, oznaczona jako prognoza. Druki z tabelą w tys. zł są przeliczane na mln zł. Gdy druk nie wypełnił kolumny „Łącznie”, pokazujemy w niej sumę lat. Tabela jest tylko dla projektów rządowych; gdy OSR nie ma tabeli, strona to mówi.
- Analiza AI: na razie tylko zapowiedź.

## Skąd są dane

- Lista, etapy i daty: API Sejmu, procesy legislacyjne 10. kadencji z aktywnością w bieżącym roku.
- Tabela OSR i pismo przewodnie: PDF druku z API Sejmu. Akty przywołane: plik DOCX z tekstem projektu.
- Akty zmieniane i data wejścia w życie: API ELI, po ogłoszeniu ustawy w Dzienniku Ustaw.
- Odświeżanie: co noc, tylko to, co zmieniło się od ostatniego pobrania (zobacz [Pobieranie danych](pobieranie-danych.md)).

## Jak to się łączy

- Głosowanie nad całością prowadzi do strony głosowania ([Głosowania](glosowania.md)).
- Przedstawiciel rządu pochodzi ze składu [Rady Ministrów](rzad.md).
- Prognoza z OSR nie jest jeszcze zestawiona z wykonaniem [budżetu](budzet.md).

## Czego nie ma i dlaczego

- Po poprawkach Senatu, gdy ustawa wraca do Sejmu, status pokazuje „w Sejmie”. Projekt wycofany ma status „odrzucony”.
- Parser OSR myli się, gdy tabela w PDF ma komórkę rozbitą na kilka linii albo przesunięte kolumny. Część rządowych druków ma przez to kwoty w złych latach. Import zapisuje wtedy ostrzeżenie, ale tabela i tak trafia na stronę.
- Liczba aktów wykonawczych i orzeczeń TK zmienianej ustawy jest z dnia pierwszego pobrania i potem się nie odświeża. Tak samo PDF i DOCX druku.
- Akty przywołane obejmują tylko Dziennik Ustaw i pomijają kolejne pozycje wymienione po „i”.
- Projekty, które mają tylko PDF (część poselskich), nie mają listy aktów przywołanych.
