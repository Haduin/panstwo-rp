# Finanse publiczne poza budżetem państwa

Budżet państwa to mniej niż połowa pieniędzy publicznych. Osobno działają samorządy, NFZ, fundusze ZUS i KRUS (FUS, FER), Fundusz Pracy i fundusze w BGK. Ta część serwisu zbiera ich dochody, wydatki i wynik.

## Co widać

Na stronie `/budzet` jest sekcja „Samorządy w latach”: dochody, wydatki i wynik wszystkich samorządów razem oraz skąd pochodzą ich dochody. Lata zamknięte to suma kwartałów, a rok w toku jest liczony narastająco i podpisany kwartałami („I–II kw. 2026”). Zakres lat jest ten sam co w budżecie państwa. NFZ, fundusze ZUS i KRUS, Fundusz Pracy i fundusze BGK są w bazie i w API, ale jeszcze nie na ekranie.

## Skąd są dane

Szeregi czasowe Ministerstwa Finansów „Finanse publiczne” z dane.gov.pl (zbiór 4315): jeden arkusz kalkulacyjny z kwartalnymi danymi od 2008 r. dla budżetu państwa, samorządów (JST), FUS, FER, Funduszu Pracy, NFZ i największych funduszy BGK. Plik jest publikowany ok. 4 miesiące po końcu kwartału. Sprawdzamy go co noc i pobieramy tylko wtedy, gdy MF opublikuje nową wersję.

Kwoty dotyczą jednego kwartału, nie są liczone od początku roku. Rok to suma czterech kwartałów. Jednostki różnią się między arkuszami (budżet państwa w mln zł, samorządy w mld zł), a „b.d.” oznacza brak danych, nie zero.

Dla samorządów arkusz podaje dochody ogółem i własne, udziały w PIT i CIT, dotacje, subwencję ogólną, wydatki bieżące i majątkowe (w tym wynagrodzenia) oraz wynik. Dochody ogółem to dochody własne, subwencja i trzy rodzaje dotacji (celowe, rozwojowe i na programy z udziałem środków UE). Na ekranie te dotacje są w jednej kolumnie. Pozostałe dochody własne to dochody własne bez udziałów w PIT i CIT.

## Jak to się łączy

- Udziały samorządów w PIT i CIT widać po obu stronach: w budżecie państwa jako kwota przekazana ([Budżet państwa](budzet.md)), a tutaj jako dochód samorządów. Przy każdym imporcie porównujemy obie kwoty. Od 2015 r. różnią się najwyżej o 12 mln zł; w 2025 r. to 173,45 mld zł z PIT po obu stronach. MF nie wlicza tu metropolii śląskiej, więc porównanie też jej nie liczy.
- Kwot z różnych podmiotów nie sumujemy. Dotacja z budżetu państwa do NFZ czy samorządu jest wydatkiem budżetu i dochodem odbiorcy, więc suma liczyłaby te same pieniądze dwa razy.

## Czego nie ma i dlaczego

- Nie ma ekranu dla NFZ, funduszy ZUS i KRUS, Funduszu Pracy ani funduszy BGK.
- Dane są kwartalne i spóźnione o ok. 4 miesiące. Bieżące miesiące widać tylko dla budżetu państwa.
- Finanse pojedynczej gminy czy powiatu to osobne źródła i osobne zgłoszenie (#80).
- Liczby z arkuszy innych niż NFZ i JST nie były jeszcze ręcznie porównane z publikacją MF.
