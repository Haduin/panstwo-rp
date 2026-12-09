# Jak współtworzyć Państwo RP

Dzięki, że chcesz pomóc. Każdy wkład się liczy: zgłoszenie niezrozumiałego opisu, poprawka w danych, nowe źródło, kod.

Obowiązuje [kodeks postępowania](CODE_OF_CONDUCT.md), w tym zasada neutralności politycznej.

## Bez pisania kodu

- **Coś jest niezrozumiałe, błędne albo brakuje danych?** Załóż zgłoszenie z [gotowego formularza](https://github.com/Haduin/panstwo-rp/issues/new/choose).
- **Masz pomysł albo pytanie?** Napisz w [Dyskusjach](https://github.com/Haduin/panstwo-rp/discussions). Zgłoszenia (issues) służą do konkretnej pracy.
- **Znasz się na prawie lub finansach publicznych?** Sprawdzaj, czy to, co pokazujemy, zgadza się ze źródłem. Każdy błąd z linkiem do źródła jest bardzo cenny.

## Kod

### Zanim zaczniesz

1. Wybierz zgłoszenie, najlepiej z etykietą [`good first issue`](https://github.com/Haduin/panstwo-rp/labels/good%20first%20issue) albo [`help wanted`](https://github.com/Haduin/panstwo-rp/labels/help%20wanted). Napisz w komentarzu, że się nim zajmujesz.
2. Większą zmianę bez zgłoszenia najpierw omów w Dyskusjach albo w nowym zgłoszeniu. Oszczędzi to pracy, która mogłaby nie zostać przyjęta.
3. Uruchom projekt lokalnie według [README](README.md#uruchomienie-lokalne).

### Gałąź i pull request

- Gałąź od `main`, nazwana od numeru zgłoszenia: `#15` → `feature/15-krotki-opis`.
- Do `main` trafia się tylko przez pull request. W opisie PR-a: `Closes #<nr>`.
- PR-y są scalane przez squash, więc tytuł PR-a staje się commitem w `main`. Pisz go jak zdanie opisujące zmianę.
- CI musi być zielone: build i testy backendu, typecheck, testy i build frontu.

### Konwencje

- Interfejs i treści po polsku, kod i nazwy w kodzie po angielsku.
- Standardy kodu: [`docs/standards/INDEX.md`](docs/standards/INDEX.md). Przeczytaj plik dla obszaru, w którym pracujesz.
- Słownik pojęć domeny: [`GLOSSARY.md`](GLOSSARY.md). Decyzje architektoniczne: [`docs/adr/`](docs/adr/).
- Dane ze źródeł: zapisuj surowe odpowiedzi (z datą i URL) i licz na nich, synchronizuj przyrostowo, nie obciążaj API.
- Klucze i hasła tylko w `.env` (poza repozytorium).

### Front

- Wygląd według [propozycji A](docs/design/propozycja-a/) (urzędowo-spokojna).
- WCAG AA: kontrast, obsługa klawiaturą, widoczny fokus, czytniki ekranu.
- Działa od 360 px szerokości. Dołącz do PR-a zrzuty przy 1280 i 390 px.

### Testy

```bash
(cd backend && ./gradlew test)   # wymaga Dockera (Testcontainers) i pdftotext
(cd web && pnpm test && pnpm typecheck)
```

## Praca z agentami AI

Projekt powstaje z pomocą agentów AI, a instrukcje dla nich są w [`CLAUDE.md`](CLAUDE.md). Możesz z nich korzystać. Za zmianę w PR-ze odpowiada jednak autor: przeczytaj i zrozum kod, zanim go wyślesz.

## Licencja

Wysyłając zmianę, zgadzasz się na jej udostępnienie na licencji [AGPL-3.0](LICENSE).
