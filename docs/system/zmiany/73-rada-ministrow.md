# Rada Ministrów: skład w wybranym dniu i zmiany w składzie

Zgłoszenie #73, pull request #90.

## Co się zmieniło

Na stronie `/rzad` skład rządu można zobaczyć w dowolnym dniu od 27.11.2023, a nie tylko dziś. Osoba z kilkoma urzędami, np. wicepremier i minister, ma teraz jeden wiersz, a przy każdym urzędzie widać dzień powołania.

Tabelę „Wcześniej” zastąpiła tabela „Zmiany w składzie”. Każde powołanie i odwołanie ma w niej dzień, osobę, urząd i link do postanowienia Prezydenta w Monitorze Polskim. Koniec urzędów przy powołaniu nowego premiera jest opisany osobno, bo nie jest odwołaniem.

Kliknięcie nazwiska pokazuje urzędy tej osoby w czasie. Prowadzi tam też nazwisko przedstawiciela Rządu na stronie projektu ustawy.

## Co to daje czytelnikowi

Można sprawdzić, kto był ministrem w dniu, gdy Sejm głosował ustawę albo gdy wpłynął projekt. Do każdej zmiany w składzie jest link do aktu, z którego pochodzi.

## Nowe połączenia

API przy każdym urzędzie podaje teraz pole `endSource`, czyli postanowienie, które urząd kończy. Wcześniej znaliśmy tylko postanowienie, które urząd rozpoczyna. Wartość wylicza się przy wyprowadzaniu składu z zapisanych PDF-ów, więc po wdrożeniu pojawi się po najbliższym imporcie `government`.

## Czego nie zrobiono

- Przy ministrze, który był posłem, nie ma mandatu ani klubu. Na to czeka #66: wspólny klucz osoby i pewne łączenie osób między źródłami. Z tego samego powodu nie ma osobnej strony osoby (`/osoby/…`).
- Wiceministrów nadal nie ma, bo ich powołań nie ogłasza się w Monitorze Polskim.
