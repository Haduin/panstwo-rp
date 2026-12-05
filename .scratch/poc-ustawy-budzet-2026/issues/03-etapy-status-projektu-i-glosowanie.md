# 03: Etapy, status projektu i głosowanie

**What to build:** Lista rozróżnia projekty ustaw i ustawy (granicą jest podpis Prezydenta) i pozwala filtrować projekty po statusie projektu. Nowy endpoint szczegółów zwraca pełne drzewo etapów procesu legislacyjnego z datami oraz wynik głosowania nad całością, czyli dane potrzebne do wizualnego grafu przebiegu.

**Blocked by:** 02 (Lista procesów legislacyjnych 2026 z importu Sejmu)

**Status:** done (2026-12-05), PR do `main`

- [x] Pełne drzewo etapów zapisane z powiązaniem do etapu nadrzędnego: data, typ, nazwa, decyzja, numer druku, wynik głosowania (za, przeciw, wstrzymujący się).
- [x] Status projektu (w Sejmie, uchwalony przez Sejm, w Senacie, u Prezydenta, weto, skierowany do TK, odrzucony) wyliczany w module `domain` z drzewa etapów, przede wszystkim z typu etapu z API (np. podpis Prezydenta), a nazwa etapu tylko tam, gdzie typu brak.
- [x] Projekt zawetowany zostaje projektem ustawy ze statusem „weto”; ustawa nie ma statusu.
- [x] Testy czystej funkcji statusu (seam 3): weto, skierowanie do TK, ponowne uchwalenie po wecie, odrzucenie, ponowne skierowanie do komisji.
- [x] Lista: podział projekty ustaw / ustawy, filtr statusu projektu.
- [x] Endpoint szczegółów: dane procesu, drzewo etapów, wynik głosowania nad całością; opisany w OpenAPI, test kontraktowy.
- [x] Test na seamie HTTP API na nagranych drukach 3136 i 3137 (oba: ustawy podpisane) oraz co najmniej jednym projekcie w toku.
