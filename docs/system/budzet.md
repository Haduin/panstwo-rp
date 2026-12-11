# Budżet państwa

## Co widać

Strona `/budzet` pokazuje budżet państwa w bieżącym roku (2026) i w latach 2015–2026.

- Baner mówi, do którego miesiąca są dane. Plan to plan po zmianach w trakcie roku.
- Kafelki: dochody, wydatki, deficyt lub nadwyżka, w mld zł i jako procent planu.
- Wykonanie narastająco, miesiąc po miesiącu: wykres z linią planu. Dla części miesięcy (w 2026 r. styczeń–marzec) Ministerstwo Finansów nie podaje planu i wykres to zaznacza.
- Dochody według tytułów: VAT, akcyza, CIT, PIT i pozostałe.
- Wydatki według działów: 15 największych działów i reszta razem.
- Komu budżet przekazuje pieniądze: dotacje do FUS (ZUS), KRUS, funduszu emerytur pomostowych, NFZ, świadczenia zlecone oraz subwencja i dotacje dla samorządów. Nota przypomina, że NFZ i ZUS utrzymują się głównie ze składek, nie z budżetu.
- Budżet państwa w latach 2015–2026: wykres i tabela dochodów, wydatków, wyniku i planu oraz VAT, akcyzy, CIT i PIT. Rok w toku jest wyróżniony, bo nie jest zamknięty. Kwoty są nominalne, bez inflacji.
- Wydatki według działów w latach: „–” oznacza, że dział nie miał wydatków albo jeszcze nie istniał.

## Skąd są dane

Trezor API Ministerstwa Finansów: sprawozdania Rb-27 (dochody) i Rb-28 (wydatki) budżetu państwa, kasowo i narastająco od początku roku. Bieżący rok odświeża się co noc, gdy MF opublikuje nowy miesiąc (z opóźnieniem ok. 40 dni). Lata 2015–2025 to sprawozdania za grudzień każdego roku, pobrane raz.

## Jak to się łączy

- Kwoty PIT i CIT to to, co zostaje w budżecie państwa. Część wpływów z tych podatków trafia do gmin, powiatów i województw i w budżecie państwa jej nie ma; od 2025 r. udział samorządów w PIT jest dużo większy.
- Przekazy do funduszy i samorządów to strona „wypływu” z budżetu. Ile te jednostki mają łącznie, budżet państwa nie pokazuje.
- Budżet nie jest jeszcze połączony z ustawami: prognoza z OSR nie prowadzi do wykonania.

## Czego nie ma i dlaczego

- Raz pobrany miesiąc nie jest pobierany ponownie, więc późniejsze korekty MF do nas nie trafiają.
- Przypisanie przekazów do funduszy i samorządów opiera się na klasyfikacji budżetowej 2026. Od 2027 r. wymaga sprawdzenia.
- Nie ma finansów samorządów, NFZ, ZUS ani długu publicznego.
