# Jak działa Państwo RP

Ten katalog opisuje, co serwis robi dziś (stan gałęzi `main`), skąd bierze dane i jak te dane się ze sobą łączą. Szczegóły techniczne są w kodzie i w pull requestach.

Serwis jest w wersji próbnej. Obejmuje 10. kadencję Sejmu i budżet państwa z lat 2015–2026.

## Obszary

| Strona | Co opisuje | Adres w serwisie |
|---|---|---|
| [Ustawy i projekty](ustawy.md) | lista projektów i ustaw, przebieg prac, akty zmieniane, prognoza kosztów z OSR | `/`, `/ustawy/{nr druku}` |
| [Głosowania](glosowania.md) | głosowania Sejmu, wyniki według klubów, głosy posłów | `/glosowania` |
| [Rada Ministrów](rzad.md) | skład rządu w wybranym dniu, zmiany w składzie, urzędy osoby | `/rzad` |
| [Budżet państwa](budzet.md) | wykonanie budżetu w roku, historia od 2015 r., przekazy do funduszy i samorządów | `/budzet` |
| [Finanse publiczne](finanse-publiczne.md) | samorządy, NFZ, fundusze ZUS, KRUS i BGK, kwartalnie | na razie tylko API |
| [Pobieranie danych](pobieranie-danych.md) | skąd i jak często przychodzą dane, co się dzieje przy awarii źródła | `/zrodla`, `/stan` |

## Jak dane się łączą

| Źródło | Co z niego bierzemy | Gdzie to widać |
|---|---|---|
| API Sejmu | projekty ustaw, etapy prac, druki (PDF i DOCX), głosowania, posłowie, kluby | lista i strona ustawy, głosowania |
| PDF druku z API Sejmu | tabela OSR „Wpływ na sektor finansów publicznych”, pismo przewodnie | strona ustawy: prognoza kosztów, przedstawiciel rządu |
| API ELI (Dziennik Ustaw, Monitor Polski) | ustawy ogłoszone, akty przez nie zmieniane, postanowienia o składzie rządu | strona ustawy: „Na co wpływa”; Rada Ministrów |
| Trezor API Ministerstwa Finansów | sprawozdania Rb-27 (dochody) i Rb-28 (wydatki) budżetu państwa | budżet |
| dane.gov.pl, szeregi czasowe MF (zbiór 4315) | kwartalne dochody, wydatki i wynik samorządów, NFZ i funduszy | na razie tylko API |

Połączenia między ekranami:

- Strona ustawy prowadzi do strony głosowania nad całością, a strona głosowania ustawowego wraca do ustawy.
- Przedstawiciel rządu przy projekcie pochodzi ze składu Rady Ministrów w dniu, w którym projekt wpłynął do Sejmu.
- Budżet i ustawy nie są jeszcze połączone: prognoza z OSR nie prowadzi do wykonania budżetu.

## Historia zmian

Każde zgłoszenie, które zmienia działanie serwisu, ma krótką notkę w katalogu [`zmiany/`](zmiany/). Notka mówi, co się zmieniło, co to daje czytelnikowi, jakie dane doszły i czego jeszcze nie ma. Strony obszarów opisują stan bieżący.
