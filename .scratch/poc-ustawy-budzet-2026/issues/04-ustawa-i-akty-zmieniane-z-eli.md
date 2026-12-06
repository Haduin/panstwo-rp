# 04: Ustawa i akty zmieniane z ELI

**What to build:** Dla procesu, który dostał adres ELI, szczegóły pokazują dane ogłoszenia ustawy (Dz. U., data ogłoszenia) i listę aktów zmienianych z dniem wejścia w życie każdej zmiany oraz zasięgiem aktu (liczba aktów wykonawczych i orzeczeń TK), z linkiem do ISAP. Ustawa dostaje etykietę „obowiązuje” albo „czeka na wejście w życie”.

**Blocked by:** 03 (Etapy, status projektu i głosowanie)

**Status:** done (2026-12-05), PR do `feature/03-etapy-status-projektu-i-glosowanie`

- [x] Import ELI dla procesów z adresem ELI; surowe odpowiedzi zapisane (ADR-0001).
- [x] Akt prawny zapisany raz (adres ELI, tytuł, status w ELI, zasięg, link do ISAP) i współdzielony między procesami.
- [x] Relacja „zmienia”: proces → akt prawny z dniem wejścia w życie.
- [x] Obwieszczenie z tekstem jednolitym rozwiązywane do aktu bazowego.
- [x] Etykieta ustawy wyliczana w `domain` z dat wejścia w życie względem bieżącej daty; testy czystej funkcji.
- [x] Endpoint szczegółów rozszerzony o dane ogłoszenia i akty zmieniane; OpenAPI i test kontraktowy zaktualizowane.
- [x] Test na seamie HTTP API: druk 3136 zmienia ustawę o podatku akcyzowym i ustawę o świadczeniach opieki zdrowotnej, obie z wejściem w życie 2027-01-01.
