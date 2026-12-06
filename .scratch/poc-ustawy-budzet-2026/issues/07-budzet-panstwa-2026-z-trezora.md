# 07: Budżet państwa 2026 z Trezora

**What to build:** Operator importuje budżet państwa 2026 z Trezor API, a endpointy budżetu zwracają podsumowanie (dochody, wydatki, deficyt: plan po zmianach i wykonanie), przebieg miesięczny narastająco, dochody według źródeł, wydatki według działów i najnowszy dostępny miesiąc.

**Blocked by:** 02 (Lista procesów legislacyjnych 2026 z importu Sejmu)

**Status:** done (2026-12-05), PR do `main`

- [x] Import sprawozdań Rb-27 (dochody) i Rb-28 (wydatki) za kolejne miesiące 2026, ze stronicowaniem (`rok`, `miesiac`, `limit`, `page`) i limitami Trezora (200 zapytań na minutę, 5000 na godzinę).
- [x] Odpowiedź 204 oznacza „miesiąc jeszcze nieopublikowany” i kończy import bez błędu.
- [x] Surowe odpowiedzi zapisane (ADR-0001); pozycje budżetu w pełnej szczegółowości (część, dział, rozdział, paragraf, dysponent, plan, wykonanie).
- [x] Widoki SQL: sumy miesięczne, dochody według źródeł, wydatki według działów; wartości traktowane jako narastające od początku roku.
- [x] Endpointy budżetu z wyraźnym oznaczeniem „plan po zmianach”; OpenAPI i test kontraktowy.
- [x] Test na seamie HTTP API na nagranej próbce jednego miesiąca i odpowiedzi 204; samokontrola: deficyt = dochody − wydatki.
