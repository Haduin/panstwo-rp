# Państwo RP

Serwis tłumaczący na zwykły język, co dzieje się w polskim prawie i finansach państwa: jakie ustawy powstają, co zmieniają i ile kosztują.

## Prawo

**Proces legislacyjny**:
Cała ścieżka jednej inicjatywy ustawodawczej od wpłynięcia do Sejmu do zakończenia, identyfikowana numerem druku sejmowego.
_Avoid_: sprawa, postępowanie

**Projekt ustawy**:
Proces legislacyjny przed podpisem Prezydenta, także po uchwaleniu przez Sejm i po wecie.
_Avoid_: propozycja, inicjatywa, draft

**Ustawa**:
Proces legislacyjny po podpisie Prezydenta; podpis jest granicą między projektem a ustawą. Ma daty podpisu, ogłoszenia i wejścia w życie, a nie status.
_Avoid_: prawo uchwalone, akt uchwalony

**Etap**:
Jedno zdarzenie w procesie legislacyjnym z datą, np. pierwsze czytanie, głosowanie, stanowisko Senatu, podpis Prezydenta; etapy tworzą przebieg procesu.
_Avoid_: krok, faza

**Status projektu**:
Miejsce, w którym projekt ustawy aktualnie jest (w Sejmie, w Senacie, uchwalony – czeka na Prezydenta, u Prezydenta, weto, skierowany do TK, odrzucony), wyliczane z ostatniego etapu. Po III czytaniu projekt jest od razu w Senacie (API Sejmu nie ma etapu przekazania); poprawki Senatu wracają go do Sejmu; „uchwalony, czeka na Prezydenta” to ustawa po Senacie, przed przekazaniem Prezydentowi (dawniej w specu „uchwalony przez Sejm”, zmienione 2026-12-06, bo API nie rozróżnia „uchwalony przez Sejm” od „w Senacie”).
_Avoid_: stan, status ustawy (ustawa nie ma statusu, ma daty)

**Wejście w życie**:
Dzień, od którego zmiana wprowadzona ustawą obowiązuje; jedna ustawa może mieć różne dni wejścia w życie dla różnych aktów zmienianych.
_Avoid_: data obowiązywania, data wdrożenia

**Akt prawny**:
Opublikowany dokument prawa (ustawa, rozporządzenie, obwieszczenie) identyfikowany adresem ELI.
_Avoid_: dokument, przepis (gdy chodzi o cały akt)

**Akt zmieniany**:
Akt prawny, który ustawa zmienia, potwierdzony w ELI razem z datą wejścia zmiany w życie.
_Avoid_: akt powiązany, akt dotknięty

**Akt przywołany**:
Akt prawny wymieniony w tekście projektu ustawy; prawdopodobnie zmieniany, ale niepotwierdzony.
_Avoid_: akt zmieniany (dopóki nie potwierdzi tego ELI)

**Analiza AI**:
Interpretacja procesu legislacyjnego wygenerowana przez model językowy na określonej wersji źródeł: co się zmienia, kogo dotyczy, jaki ma wpływ na finanse publiczne. Każda teza wskazuje przepis lub punkt OSR, na którym się opiera; kwoty pochodzą ze źródeł, nie od modelu.
_Avoid_: opinia, ocena, streszczenie (streszczenie to tylko jedna jej część)

## Finanse

**Budżet państwa**:
Dochody, wydatki i deficyt państwa ujęte w ustawie budżetowej na dany rok, wraz z ich planem i wykonaniem.
_Avoid_: finanse publiczne (to szersze pojęcie)

**Finanse publiczne**:
Cały sektor instytucji rządowych i samorządowych: budżet państwa, samorządy, fundusze (FUS, NFZ, fundusze BGK) i dług publiczny.
_Avoid_: budżet (gdy chodzi o cały sektor)

**Tytuł dochodu**:
Rodzaj dochodu budżetu wyróżniony w sprawozdaniu, np. VAT, akcyza, CIT, PIT.
_Avoid_: źródło, źródło dochodu (słowo „źródło” jest zarezerwowane dla źródła danych)

**Dochody**:
Wpływy budżetu z podatków, opłat i innych tytułów, niebędące zaciąganiem długu.
_Avoid_: przychody (w nomenklaturze MF przychody to finansowanie, głównie dług)

## Dane

**Źródło danych**:
Instytucja i jej system publikujący dane, z których korzystamy, np. API Sejmu, ELI, Trezor MF.
_Avoid_: źródło dochodu, dostawca

**Zbiór**:
Konkretny zestaw danych pobierany z jednego źródła danych, z własnym adresem i sposobem liczenia, np. sprawozdanie Rb-28 (wydatki według działów) albo OSR z PDF druku. Opis zbioru mówi czytelnikowi, skąd pochodzą dane sekcji i gdzie sam je znajdzie.
_Avoid_: dataset, tabela, źródło (gdy chodzi o jeden zestaw danych)
