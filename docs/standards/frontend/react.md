# Front (React, astryx)

### Dane tylko przez wygenerowanego klienta i React Query
**Rób:** klasy z `src/api/generated` (`new XApi(new Configuration({ basePath: '' }))`) wywoływane w `useQuery`/`useMutation`. Kody opisane w kontrakcie (np. 503) obsłuż jawnie. Ponowienia ustawia jedna reguła `shouldRetry` (`shared/query-retry.ts`, w `QueryClient` w `main.tsx`): 4xx bez ponowień, 5xx i błędy sieci do 3 razy; nie nadpisuj `retry` w pojedynczym zapytaniu.
**Unikaj:** ręcznego `fetch` do `/api` i własnych typów odpowiedzi.
**Dlaczego:** typy idą z OpenAPI; zmiana backendu wychodzi przy `tsc`.

### Komponenty z astryx
**Rób:** importy per komponent z `@astryxdesign/core/<Komponent>`, tokeny z `docs/design/propozycja-a/tokeny.css`. Elementy powtarzalne (sekcja, tabela, nagłówek ekranu, błąd) przez wrappery z `shared/`, zob. `components.md`.
**Unikaj:** własnych odpowiedników komponentów astryx, kolorów i odstępów wpisanych na sztywno, pakietu `astryx` bez scope'u.
**Dlaczego:** jedno źródło wyglądu (propozycja A).

### Każdy stan zapytania obsłużony
**Rób:** stany ładowania, błędu i pusty stan z polskim komunikatem.
**Unikaj:** renderowania tylko `data`.
**Dlaczego:** źródła i backend bywają niedostępne.

### Analiza AI oddzielona od faktów
**Rób:** treść AI wyraźnie oznaczona („wygenerowane automatycznie, to nie jest porada prawna”), z artykułami i linkiem do źródła; fakty (głosowanie, kwota) osobno.
**Unikaj:** mieszania interpretacji z danymi i ocen politycznych.
**Dlaczego:** zasada neutralności i wiarygodności serwisu.

### Komponent nie jest gotowy bez przeglądu
**Rób:** po nowym komponencie lub sekcji `/impeccable audit`, potem `polish`/`adapt` i `design-taste-frontend`; sprawdzenie w Playwright (1280 i 390 px), WCAG AA.
**Unikaj:** zamykania zadania frontu po samym `pnpm test`.
**Dlaczego:** wymóg jakości z `CLAUDE.md`.
