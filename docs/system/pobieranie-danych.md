# Pobieranie danych

## Co widać

- Skąd dane (`/zrodla`): dla API Sejmu, API ELI i Trezor API instytucja, adres, zasady pobierania, data ostatniego pobrania i opis każdego zbioru. Pod sekcjami serwisu jest przycisk „Źródło danych”, który prowadzi do tego opisu i do konkretnego zasobu u źródła.
- Stan usługi (`/stan`, link w stopce): czy aplikacja i baza danych działają.

## Jak działa pobieranie

- Codziennie ok. 3:00 serwis pobiera po kolei: posłów i głosowania, procesy legislacyjne, akty z ELI, skład rządu, budżet, szeregi czasowe MF z dane.gov.pl i inflację z GUS BDL.
- Pobierane jest tylko to, co się zmieniło: procesy ze zmianą od początku roku, nowe głosowania, akty, których jeszcze nie mamy, nowe postanowienia o składzie rządu, nowe miesiące budżetu, nowa publikacja szeregów MF. Inflację z GUS pobieramy co noc w całości, bo to tylko dwa zapytania.
- Każdą odpowiedź źródła zapisujemy w niezmienionej postaci, z datą pobrania i adresem. Wszystko, co widać w serwisie, liczymy z tej kopii, więc da się to odtworzyć, nawet gdy źródło się zmieni.
- Błąd jednego źródła nie zatrzymuje pozostałych.

## Gdy źródło odmawia

Serwer Sejmu (ten sam dla API Sejmu i ELI) blokował nas przy zbyt częstych zapytaniach. Dlatego pytamy go najwyżej raz na sekundę, a Trezor co 0,75 s. Gdy serwer odmówi, przerywamy pobieranie z tego serwera i czekamy godzinę (albo tyle, ile serwer każe).

## Czego nie ma i dlaczego

- Nie ma ekranu z historią pobrań; jest tylko w API.
- Plakietka „wersja próbna” na górze strony wymienia tylko API Sejmu i ELI, choć budżet pochodzi z Ministerstwa Finansów.
