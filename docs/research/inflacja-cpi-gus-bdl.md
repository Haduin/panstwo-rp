# Inflacja (CPI) z GUS BDL

Sprawdzone 2026-12-16 na potrzeby #87. Odpowiedzi nagrane w `backend/api/src/test/resources/recordings/gus-bdl/`.

## Źródło

Bank Danych Lokalnych GUS, API `https://bdl.stat.gov.pl/api/v1`, JSON, bez klucza (limit bez klucza: 10 000 zapytań na 7 dni, nagłówki `X-Rate-Limit-*`). Licencja CC BY 4.0.

Wyszukanie tematu: `GET /subjects/search?name=konsumpcyjnych&format=json`. Wyniki:

| Temat | Co zawiera | Lata |
|---|---|---|
| P2955 | „Wskaźnik cen towarów i usług konsumpcyjnych (pot. inflacja) klasyfikacja COICOP 1999, dane do 2025r.” | rocznie, 2003–2025 |
| P2496 | to samo, dane kwartalne | do 2025 |
| P4635 | „Wskaźniki cen towarów i usług konsumpcyjnych … COICOP 2018, dane od 2026r. (dane kwartalne)” | od 2026 |

## Zmienne

- **217230** (P2955, „ogółem”): średnia roczna, poprzedni rok = 100. Przykład: 2015 r. 99,1; 2022 r. 114,4; 2023 r. 111,4; 2024 r. 103,6; 2025 r. 103,6.
- P4635 ma po 18 zmiennych na kwartał: 9 grup COICOP × 2 bazy („okres poprzedni = 100” i „analogiczny okres poprzedniego roku = 100”). Bierzemy `n2 = "ogółem - analogiczny okres poprzedniego roku = 100"`. Na 2026-12-16 są tylko I kw. (1753092, 102,4) i II kw. (1753110, 102,9). Numery zmiennych kolejnych kwartałów odczytujemy z listy `GET /variables?subject-id=P4635`, a nie ze stałych.

Wszystkie zmienne naraz dla Polski (jednostka `000000000000`): `GET /data/by-unit/000000000000?var-id=217230&var-id=1753092&var-id=1753110&format=json`. Wartość z `attrId` innym niż 1 pomijamy.

## Decyzje

- CPI, a nie HICP z Eurostatu: CPI jest wskaźnikiem, który GUS podaje jako inflację, a Eurostat był tylko planem awaryjnym w #87.
- Rok bez średniej rocznej (teraz 2026) dostaje średnią z kwartalnych wskaźników rok do roku i jest tak opisany na stronie. To przybliżenie, a nie średnia roczna GUS.
- Zmiana klasyfikacji (COICOP 1999 do 2025, COICOP 2018 od 2026) nie wpływa na wskaźnik „ogółem” rok do roku na tyle, żeby zmieniać przeliczenie. Średnia roczna za 2026 r. pojawi się prawdopodobnie w nowym temacie. Trzeba ją będzie dopisać do importu, gdy GUS ją opublikuje.
