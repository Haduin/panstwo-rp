# Analiza AI ustawy: prompt, odpowiedź, zapis

Etap testowy: prompt i schemat odpowiedzi sprawdzamy ręcznie, zanim powstanie kod w backendzie.

## Pliki

- `analiza-ustawy.prompt.md`: szablon promptu. Pola `{{…}}` wypełniamy danymi z bazy (FAKTY) i tekstem druku z `raw_response` (ŹRÓDŁO).
- `analiza-ustawy.schema.json`: schemat odpowiedzi (JSON Schema). Każda teza ma niepuste `basis`, czyli przepis albo punkt OSR. Teza bez podstawy nie przechodzi walidacji.
- `przyklady/3136.prompt.txt`: wypełniony prompt dla druku 3136 (akcyza na alkohol i dotacja dla NFZ, `DU/2026/1540`). Ten druk wybraliśmy, bo jego OSR został sprawdzony ręcznie.
- `przyklady/3136.bielik.json` i `przyklady/3136.ocena.md`: pierwsza odpowiedź (Bielik, czat w przeglądarce) i jej ręczna ocena wraz z wnioskami do wersji 2 promptu.

## Zasady wejścia

- Model nie podaje własnych kwot. Kwoty z OSR pochodzą z `osr_row` i trafiają do bloku FAKTY, a model je tylko objaśnia.
- Ze źródła bierzemy tekst projektu, uzasadnienie i OSR pkt 1–12. Pismo przewodnie i załączniki pomijamy.
- Czat Bielika w przeglądarce przyjmuje najwyżej 40 000 znaków tekstu i nie przyjmuje plików tekstowych. Dlatego w przykładzie 3136 pominięto OSR pkt 3 (inne kraje), pkt 5 (konsultacje), numery stron i puste linie. Wynik: 38 381 znaków.

## Na co patrzeć w odpowiedzi

1. Czy odpowiedź to sam poprawny JSON zgodny ze schematem.
2. Czy każde `basis` wskazuje przepis, który istnieje i mówi to, co twierdzi model.
3. Czy model nie podał kwot spoza FAKTÓW i tekstu.
4. Czy w `uncertainties` jest różnica między projektem a ustawą uchwaloną.

## Zapis po naszej stronie

Tabela `ai_analysis`. Każde uruchomienie to nowy wiersz i niczego nie nadpisujemy, tak jak przy surowych odpowiedziach (ADR 0001).

| Kolumna | Co |
|---|---|
| `term`, `number` | proces legislacyjny |
| `source_raw_ids` | wiersze `raw_response` użyte na wejściu, czyli wersja źródła |
| `provider`, `model`, `model_version` | np. `bielik-chat`, `Bielik-11B-v3.2-Instruct` |
| `prompt_version`, `prompt_text` | wersja szablonu i pełny wysłany prompt |
| `response_raw` | odpowiedź modelu dokładnie tak, jak przyszła |
| `result` (jsonb) | odpowiedź po walidacji schematem, `null`, gdy nie przeszła |
| `valid`, `errors` | wynik walidacji |
| `created_at` | czas wygenerowania |

Walidację da się uruchomić ponownie na `response_raw` bez ponownego wołania modelu.
