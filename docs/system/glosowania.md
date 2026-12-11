# Głosowania

## Co widać

Lista (`/glosowania`) pokazuje głosowania Sejmu 10. kadencji od najnowszych, pogrupowane według posiedzeń i dni. Można szukać w temacie i tytule, wybrać posiedzenie albo pokazać tylko głosowania nad ustawami. Przy każdym głosowaniu jest jego numer, godzina i pasek wyniku. Głosowania na liście kandydatów (np. wybory do organów) mają tylko opis.

Strona głosowania (`/glosowania/{posiedzenie}/{numer}`):

- rodzaj głosowania, wymagana większość i liczba potrzebnych głosów, ilu posłów głosowało, a ilu nie;
- Wynik i układ sali w półkolu. Układ jest umowny, bo Sejm nie podaje, kto gdzie siedzi;
- Według klubów: klub liczony według przynależności posła w dniu głosowania;
- Inaczej niż większość klubu: posłowie, którzy zagłosowali inaczej niż większość ich klubu. Pomijamy remisy w klubie, kluby z mniej niż trzema obecnymi i posłów niezrzeszonych;
- Głosy imienne z filtrami według klubu, głosu i nazwiska.

Głosowanie nad ustawą ma link do strony tej ustawy.

## Skąd są dane

API Sejmu: głosowania, posłowie, kluby (ze składami) i komisje. Pobierane co noc, tylko nowe głosowania.

## Jak to się łączy

- Strona ustawy pokazuje głosowanie nad całością i prowadzi tutaj ([Ustawy](ustawy.md)).
- Ten sam skład klubów służy do wnioskodawców projektów poselskich.

## Czego nie ma i dlaczego

- Komisje i kluby są w bazie, ale nie mają jeszcze własnych stron.
- Raz pobrane głosowanie nie jest pobierane ponownie, więc późniejsza korekta po stronie Sejmu do nas nie trafi.
- Nazwy rodzajów większości są odczytane z nazw pól API Sejmu, bez sprawdzenia w regulaminie Sejmu.
