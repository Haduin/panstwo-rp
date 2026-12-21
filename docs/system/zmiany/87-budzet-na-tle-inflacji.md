# Budżet państwa w cenach stałych

Zgłoszenie #87, pull request #89.

## Co się zmieniło

Wykres „Budżet państwa w latach” ma przełącznik „Nominalnie” / „W cenach 2025 r.”. Po przełączeniu słupki pokazują dochody i wydatki przeliczone na ceny z 2025 r. Dymek przy każdym roku podaje kwotę nominalną, kwotę w cenach 2025 r., inflację w tym roku i realną zmianę rok do roku. Tabela pod wykresem ma trzy nowe kolumny: inflację oraz dochody i wydatki w cenach 2025 r.

Przeliczamy wskaźnikiem cen towarów i usług konsumpcyjnych (CPI) z Głównego Urzędu Statystycznego. To ceny w koszyku gospodarstw domowych, a nie deflator PKB. Rok bazowy to ostatni rok, dla którego GUS podał średnią roczną, teraz 2025. Dla 2026 r. średniej rocznej jeszcze nie ma, więc bierzemy średnią z kwartałów: 102,4 w I kw. i 102,9 w II kw. dają 2,7%. Pod wykresem jest to napisane.

Strona „Skąd dane” ma nowe źródło: Bank Danych Lokalnych GUS.

## Co to daje czytelnikowi

Porównanie lat bez złudzenia, które daje inflacja. Dochody z 2015 r. (289,1 mld zł) to w cenach 2025 r. 452,9 mld zł, bo ceny wzrosły od tamtej pory o ok. 57%. Najwięcej w latach 2022 i 2023 (14,4% i 11,4%).

## Nowe połączenia

CPI pobieramy co noc z GUS BDL dwoma zapytaniami: listą zmiennych kwartalnych i danymi dla Polski. Szereg przychodzi razem z historią budżetu, więc strona nie pyta o nic dodatkowego.

## Czego nie zrobiono

- W cenach stałych jest tylko wykres i tabela „Budżet państwa w latach”. Tabele PIT i CIT, działów i samorządów zostają nominalne.
- Realnej zmiany rok do roku nie liczymy dla roku w toku, bo jego kwoty są tylko do jakiegoś miesiąca.
- Nie ma wyboru roku bazowego ani deflatora PKB.
