# Samorządy na stronie budżetu

Zgłoszenie #79, pull request: do uzupełnienia.

## Co się zmieniło

Na stronie `/budzet`, pod budżetem państwa w latach, jest nowa sekcja „Samorządy w latach 2015–2026”. Pokazuje wszystkie gminy, powiaty i województwa razem: dochody, wydatki (bieżące i majątkowe) i wynik, rok po roku. Druga tabela mówi, skąd samorządy mają pieniądze: udział w PIT, udział w CIT, pozostałe dochody własne, subwencja ogólna i dotacje. Te pięć kolumn daje razem dochody ogółem.

Lata zamknięte to suma czterech kwartałów. Rok w toku jest liczony narastająco i podpisany kwartałami, np. „I–II kw. 2026”. Zakres lat jest taki sam jak w „Budżecie państwa w latach”, żeby oba widoki dało się czytać obok siebie. Z tabel PIT i CIT prowadzi do sekcji link.

Strona „Skąd dane” ma nowe źródło: szeregi czasowe Ministerstwa Finansów z dane.gov.pl (zbiór 4315).

## Co to daje czytelnikowi

Odpowiedź na pytanie, ile samorządy zarabiają i wydają razem. W 2025 r. miały 468,2 mld zł dochodów, z czego 173,5 mld zł z udziału w PIT. W 2015 r. udział w PIT dawał im 38,1 mld zł przy 199,0 mld zł dochodów.

## Nowe połączenia

Dane pochodzą z arkusza samorządów w szeregach MF, które pobieramy od #29. Udział w PIT jest tu dochodem samorządów, a w sekcji „PIT i CIT” kwotą przekazaną z budżetu państwa. Obie kwoty są porównywane przy każdym imporcie.

## Czego nie zrobiono

- Kwot samorządów nie dodajemy do budżetu państwa. Subwencja i dotacje to wydatki budżetu państwa, więc suma liczyłaby je dwa razy.
- Nie ma planu: arkusz MF podaje tylko wykonanie.
- Dane są kwartalne i spóźnione o ok. 4 miesiące, więc rok w toku kończy się wcześniej niż w budżecie państwa.
- Finanse pojedynczej gminy to osobne zgłoszenie (#80). Inflacji nie uwzględniamy (#87).
