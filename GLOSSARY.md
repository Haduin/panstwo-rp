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

## Ludzie

**Osoba**:
Człowiek, którego dotyczą dane (poseł, a później senator, minister), z własnym kluczem w systemie. Do czasu łączenia osób między źródłami (#66) jeden mandat posła w kadencji to jedna osoba.
_Avoid_: polityk, użytkownik

**Rola**:
Funkcja osoby w czasie: rodzaj (np. mandat posła), kadencja, daty od–do i identyfikator w źródle. Ta sama osoba może mieć wiele ról.
_Avoid_: stanowisko (gdy chodzi o mandat), urząd

**Mandat posła**:
Rola posła w jednej kadencji Sejmu, z ID nadanym przez API Sejmu w tej kadencji (ta sama osoba ma w innej kadencji inne ID).
_Avoid_: poseł jako osoba

**Urząd w Radzie Ministrów**:
Rola osoby jako członka rządu (Prezes, Wiceprezes, minister kierujący działem, minister – członek Rady Ministrów, przewodniczący komitetu) od powołania do odwołania, według postanowień Prezydenta w Monitorze Polskim. Dzień odwołania to już dzień następcy.
_Avoid_: stanowisko ministra, teka

**Przedstawiciel Rządu**:
Urząd, który pismo przewodnie projektu rządowego upoważnia do przedstawiania stanowiska Rządu w Sejmie, razem z osobą sprawującą go w dniu wpłynięcia projektu.
_Avoid_: autor projektu, minister odpowiedzialny (gdy chodzi o samo upoważnienie)

**Klub**:
Klub albo koło poselskie. Klub posła w głosowaniu to klub z dnia głosowania, nie dzisiejszy.
_Avoid_: partia (klub nie jest partią)

**Głosowanie imienne**:
Głosowanie Sejmu z głosem każdego posła (za, przeciw, wstrzymał się, nieobecny). Ustawowe, gdy prowadzi do niego etap procesu legislacyjnego; pozostałe to m.in. uchwały, wybory i wnioski formalne.
_Avoid_: wynik (to tylko sumy)

**Głos inny niż większość klubu**:
Głos posła (za, przeciw, wstrzymał się) różny od najczęstszego głosu obecnych członków jego klubu w tym samym głosowaniu. Klub bez większości (remis) albo z mniej niż trzema obecnymi pomijamy; posłowie niezrzeszeni nie są klubem. Fakt arytmetyczny, bez oceny.
_Avoid_: bunt, wyłamanie się, głos przeciw klubowi

**Sprawozdawca**:
Poseł, który przedstawia Sejmowi sprawozdanie komisji o projekcie ustawy.
_Avoid_: autor projektu

**Wnioskodawca**:
Podpisany pod projektem ustawy; w projekcie poselskim posłowie z pisma przewodniego druku, a wśród nich upoważniony przedstawiciel wnioskodawców.
_Avoid_: autor, inicjator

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

**Udziały JST w PIT/CIT**:
Część wpływów z PIT i CIT należna gminom, powiatom, województwom i związkowi metropolitalnemu. Budżet państwa przekazuje ją co miesiąc i w Rb-27 księguje jako ujemne dochody (rozdziały 75621, 75622, 75623, 75634, 75640).
_Avoid_: dotacja, subwencja (to inne przepływy z budżetu do samorządów)

**Wpływy brutto**:
Wszystko, co wpłynęło z danego podatku, przed odjęciem udziałów JST.
_Avoid_: dochody budżetu państwa (to kwota po odjęciu udziałów)

**Dochody budżetu państwa z PIT/CIT (netto)**:
Wpływy brutto minus udziały JST, czyli to, co z podatku zostaje w budżecie państwa. Do tej kwoty odnosi się plan MF. W trakcie roku może być ujemna, bo zwroty z rozliczeń rocznych obniżają wpływy, a udziały płyną co miesiąc.
_Avoid_: PIT, CIT (bez dopowiedzenia, o którą kwotę chodzi)

## Dane

**Źródło danych**:
Instytucja i jej system publikujący dane, z których korzystamy, np. API Sejmu, ELI, Trezor MF.
_Avoid_: źródło dochodu, dostawca

**Zbiór**:
Konkretny zestaw danych pobierany z jednego źródła danych, z własnym adresem i sposobem liczenia, np. sprawozdanie Rb-28 (wydatki według działów) albo OSR z PDF druku. Opis zbioru mówi czytelnikowi, skąd pochodzą dane sekcji i gdzie sam je znajdzie.
_Avoid_: dataset, tabela, źródło (gdy chodzi o jeden zestaw danych)
