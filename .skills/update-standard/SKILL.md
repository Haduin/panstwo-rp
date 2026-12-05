---
name: update-standard
description: Dopisuje lub zmienia regułę w standardach kodu projektu (docs/standards/). Używaj, gdy użytkownik mówi "zapisz jako standard", "dodaj regułę", "update standard", "tego unikamy", albo gdy w przeglądzie powtarza się ta sama uwaga do kodu.
---

# update-standard

Standardy leżą w `docs/standards/`, a spis plików w `docs/standards/INDEX.md`. Każda reguła wygląda tak:

```
### <reguła w trybie rozkazującym, krótko>
**Rób:** <konkretnie, z nazwą klasy/funkcji/pliku z repo>
**Unikaj:** <konkretny antywzorzec>
**Dlaczego:** <jedno zdanie: co się psuje bez tej reguły>
```

## Kroki

1. Ustal regułę. Jeśli wynika z rozmowy lub przeglądu, sformułuj ją sam. Zapytaj użytkownika tylko wtedy, gdy nie wiesz, co jest „Rób”, a co „Unikaj”.
2. Sprawdź `INDEX.md` i pliki pasującego obszaru:
   - jest już reguła o tym samym → popraw ją zamiast dopisywać nową,
   - reguła przeczy innej regule albo ADR z `docs/adr/` → pokaż konflikt użytkownikowi i nie zapisuj, dopóki nie zdecyduje.
3. Wybierz plik według tabeli w `INDEX.md`. Gdy żaden nie pasuje, utwórz nowy (`docs/standards/<obszar>/<temat>.md`, nagłówek `# <Temat>`) i dodaj wiersz do `INDEX.md` z kolumną „Kiedy czytać”.
4. Przykłady w „Rób” mają wskazywać istniejący kod (sprawdź grepem, że nazwa istnieje). Nie wymyślaj API.
5. Treść po polsku, nazwy z kodu bez tłumaczenia, terminy według `GLOSSARY.md`.
6. Pokaż użytkownikowi dopisany fragment (diff). Nie commituj, chyba że o to poprosi.

Plik ma zostać krótki: gdy przekracza ok. 15 reguł, zaproponuj podział na mniejsze tematy.
