# 11: Ekran listy

**What to build:** Obywatel widzi listę procesów legislacyjnych z aktywnością w 2026 w zakładkach *Projekty ustaw* i *Ustawy*, filtruje projekty po statusie projektu, wyszukuje po tytule i przy każdym rekordzie widzi numer druku, wnioskodawcę, najważniejsze daty oraz status (dla projektu) albo etykietę „obowiązuje / czeka na wejście w życie” (dla ustawy).

**Blocked by:** 03 (Etapy, status projektu i głosowanie), 10 (Własny motyw astryx i szkielet nawigacji)

**Status:** ready-for-agent

- [ ] Dane przez wygenerowanego klienta i TanStack Query; stany: ładowanie, pusty wynik, błąd.
- [ ] Zakładki, filtr statusu i wyszukiwanie zachowują się zgodnie z API; stan filtrów w adresie strony.
- [ ] Kliknięcie rekordu prowadzi do ekranu szczegółów.
- [ ] Wygląd zgodny z wybraną propozycją z 09.
- [ ] Test ekranu w Vitest (seam 4) z podstawionymi odpowiedziami HTTP opartymi na przykładach z OpenAPI.
