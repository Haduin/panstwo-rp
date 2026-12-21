# Budżet państwa

## Co widać

Strona `/budzet` pokazuje budżet państwa w bieżącym roku (2026) i w latach 2015–2026.

- Baner mówi, do którego miesiąca są dane. Plan to plan po zmianach w trakcie roku.
- Kafelki: dochody, wydatki, deficyt lub nadwyżka, w mld zł i jako procent planu.
- Wykonanie narastająco, miesiąc po miesiącu: wykres z linią planu. Dla części miesięcy (w 2026 r. styczeń–marzec) Ministerstwo Finansów nie podaje planu i wykres to zaznacza.
- Dochody według tytułów: VAT, akcyza, CIT, PIT i pozostałe. PIT i CIT są tu po przekazaniu udziałów samorządom.
- PIT i CIT: ile trafia do samorządów. Przy każdym z tych podatków trzy kwoty: wszystkie wpływy, część przekazana gminom, powiatom i województwom oraz to, co zostaje w budżecie państwa, z planem dla tej ostatniej kwoty. W roku w toku reszta może być ujemna, bo zwroty z rozliczeń rocznych obniżają wpływy.
- Wydatki według działów: 15 największych działów i reszta razem.
- Komu budżet przekazuje pieniądze: dotacje do FUS (ZUS), KRUS, funduszu emerytur pomostowych, NFZ, świadczenia zlecone oraz subwencja i dotacje dla samorządów. Nota przypomina, że NFZ i ZUS utrzymują się głównie ze składek, nie z budżetu.
- Budżet państwa w latach 2015–2026: wykres i tabela dochodów, wydatków, wyniku i planu oraz VAT i akcyzy. Rok w toku jest wyróżniony, bo nie jest zamknięty. Przełącznik pokazuje kwoty nominalne albo w cenach 2025 r., a dymek i tabela podają też inflację w każdym roku.
- PIT i CIT w latach 2015–2026: te same trzy kwoty co wyżej, rok po roku. W 2025 r. z PIT wpłynęło 202,8 mld zł, samorządy dostały 174,1 mld zł, a w budżecie państwa zostało 28,8 mld zł.
- Wydatki według działów w latach: „–” oznacza, że dział nie miał wydatków albo jeszcze nie istniał.
- Samorządy w latach 2015–2026: wszystkie gminy, powiaty i województwa razem, czyli dochody, wydatki i wynik oraz źródła dochodów (udziały w PIT i CIT, pozostałe dochody własne, subwencja, dotacje). Opis w [Finansach publicznych](finanse-publiczne.md).

## Skąd są dane

Trezor API Ministerstwa Finansów: sprawozdania Rb-27 (dochody) i Rb-28 (wydatki) budżetu państwa, kasowo i narastająco od początku roku. Bieżący rok odświeża się co noc, gdy MF opublikuje nowy miesiąc (z opóźnieniem ok. 40 dni). Lata 2015–2025 to sprawozdania za grudzień każdego roku, pobrane raz.

Inflacja: wskaźnik cen towarów i usług konsumpcyjnych (CPI) z Banku Danych Lokalnych GUS, odświeżany co noc. Do 2025 r. to średnia roczna, dla roku w toku średnia z dostępnych kwartałów.

## Jak to się łączy

- Udziały samorządów w PIT i CIT pochodzą z tego samego sprawozdania Rb-27 co reszta dochodów: budżet państwa księguje je jako pomniejszenie swoich dochodów. Od 2025 r. udział samorządów w PIT jest dużo większy. Do udziałów nie liczymy 1,5% dla organizacji pożytku publicznego ani ulgi na dzieci; te kwoty zostają we wpływach PIT.
- Od 2027 r. Ministerstwo Finansów zmienia kody, pod którymi księguje podatki. Serwis przypisuje VAT, akcyzę, CIT, PIT i udziały samorządów według kodów obowiązujących w danym roku, więc lata przed zmianą i po niej można porównywać. Nazwy działów też są z danego roku.
- Plan jest tylko dla kwoty, która zostaje w budżecie państwa. Ministerstwo Finansów nie podaje planu wpływów ani planu udziałów.
- Przekazy do funduszy i samorządów to strona „wypływu” z budżetu. Ile te jednostki mają łącznie, budżet państwa nie pokazuje.
- Budżet nie jest jeszcze połączony z ustawami: prognoza z OSR nie prowadzi do wykonania.
- Kwoty w cenach stałych liczymy wskaźnikiem cen konsumpcyjnych, nie deflatorem PKB. Pokazują, ile pieniądze z danego roku byłyby warte przy cenach z 2025 r.

## Czego nie ma i dlaczego

- Raz pobrany miesiąc nie jest pobierany ponownie, więc późniejsze korekty MF do nas nie trafiają.
- Przypisanie przekazów do funduszy i samorządów opiera się na klasyfikacji budżetowej 2026. Od 2027 r. te same kody znaczą co innego, więc bez poprawki sekcja za 2027 r. pokaże złe kwoty.
- Przypisanie podatków od 2027 r. opiera się na opisach kodów w słowniku Ministerstwa. Na prawdziwych danych sprawdzimy je, gdy wyjdzie pierwsze sprawozdanie za 2027 r. (luty lub marzec 2027).
- Finanse samorządów są pokazane razem, bez podziału na gminy. Nie ma finansów NFZ, ZUS ani długu publicznego.
- W cenach stałych jest tylko „Budżet państwa w latach”. PIT i CIT, działy i samorządy pokazujemy nominalnie.

## Ostatnie zmiany

- [Nowe kody podatków od 2027 r.](zmiany/27-klasyfikacja-2027.md) (#27)
- [Budżet państwa w cenach stałych](zmiany/87-budzet-na-tle-inflacji.md) (#87)
- [Samorządy na stronie budżetu](zmiany/79-sekcja-samorzady.md) (#79)
- [PIT i CIT: ile wpływa, a ile zostaje państwu](zmiany/64-pit-cit-brutto.md) (#64)
