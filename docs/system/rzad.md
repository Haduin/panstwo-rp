# Rada Ministrów

## Co widać

Strona `/rzad` ma dwie części:

- Skład dziś: urząd, osoba i data objęcia. Najpierw premier i wicepremierzy, potem pozostałe urzędy alfabetycznie. Jedna osoba może mieć kilka wierszy, gdy łączy funkcje. Gdy ktoś objął urząd przed 2023 r., w kolumnie „Od” widać „przed 2023”.
- Wcześniej: kto i do kiedy pełnił urząd.

Dane obejmują okres od 2023 r. i nie zawierają wiceministrów.

## Skąd są dane

Postanowienia Prezydenta o powołaniu i odwołaniu członków rządu, publikowane w Monitorze Polskim. Znajdujemy je przez API ELI i odczytujemy z PDF. Odświeżane co noc, tylko nowe postanowienia.

## Jak to się łączy

Na stronie projektu rządowego skład rządu z dnia wpłynięcia projektu wskazuje osobę, która przedstawia stanowisko rządu ([Ustawy](ustawy.md)).

## Czego nie ma i dlaczego

- Osobę rozpoznajemy po imieniu i nazwisku, więc dwie osoby o tym samym nazwisku i imieniu zostałyby połączone.
- Urząd objęty przed 2023 r., na którym od tego czasu nic się nie zmieniło, nie jest widoczny.
