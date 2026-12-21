# Rada Ministrów

## Co widać

Strona `/rzad` ma trzy części:

- Skład w wybranym dniu. Domyślnie dziś, a polem „Dzień” można cofnąć się do 27.11.2023. Tego dnia premier został powołany w pierwszym pobranym postanowieniu, więc od tej daty skład jest pełny. Każda osoba ma jeden wiersz ze wszystkimi swoimi urzędami i dniem powołania na każdy. Najpierw premier i wicepremierzy, potem ministrowie alfabetycznie według urzędu. Wybrany dzień trafia do adresu strony (`/rzad?day=2025-01-01`), więc widok da się komuś wysłać.
- Zmiany w składzie: powołania i odwołania od najnowszych, z linkiem do postanowienia w Monitorze Polskim. Gdy Prezydent powołuje nowego premiera, urzędy dotychczasowego składu kończą się tego samego dnia. Taki wiersz ma opis „Koniec urzędu (nowy rząd)”, a nie „Odwołanie”.
- Urzędy jednej osoby: po kliknięciu nazwiska (`/rzad?person=…`) na górze strony pojawiają się wszystkie jej urzędy od 2023 r. z datami „od” i „do”.

Dane obejmują okres od 2023 r. i nie zawierają wiceministrów.

## Skąd są dane

Postanowienia Prezydenta o powołaniu i odwołaniu członków rządu, publikowane w Monitorze Polskim. Znajdujemy je przez API ELI i odczytujemy z PDF. Odświeżane co noc, tylko nowe postanowienia. Przy każdym urzędzie zapisujemy postanowienie, które go rozpoczyna, i to, które go kończy.

## Jak to się łączy

Na stronie projektu rządowego skład rządu z dnia wpłynięcia projektu wskazuje osobę, która przedstawia stanowisko rządu ([Ustawy](ustawy.md)). Nazwisko tej osoby prowadzi do jej urzędów na stronie `/rzad`.

## Czego nie ma i dlaczego

- Osobę rozpoznajemy po imieniu i nazwisku, więc dwie osoby o tym samym nazwisku i imieniu zostałyby połączone.
- Urząd objęty przed 2023 r., na którym od tego czasu nic się nie zmieniło, nie jest widoczny. Dlatego dni przed 27.11.2023 nie da się wybrać.
- Przy ministrze nie ma jeszcze mandatu posła ani osobnej strony osoby. Do tego potrzebny jest wspólny klucz osoby i pewne łączenie ministra z posłem (#66).
