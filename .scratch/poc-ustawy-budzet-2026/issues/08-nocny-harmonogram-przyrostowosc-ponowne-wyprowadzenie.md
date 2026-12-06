# 08: Nocny harmonogram, przyrostowość i ponowne wyprowadzenie

**What to build:** Dane odświeżają się same raz na dobę: Sejm przyrostowo (tylko procesy ze zmienionym `changeDate`), ELI dla procesów, które dostały adres ELI, i Trezor dla nowego miesiąca. Operator może ręcznie uruchomić import wybranego źródła i przeliczyć dane domenowe z zapisanych surowych odpowiedzi bez żadnych zapytań do źródeł.

**Blocked by:** 04 (Ustawa i akty zmieniane z ELI), 05 (Akty przywołane w tekście projektu), 06 (OSR z PDF projektu rządowego), 07 (Budżet państwa 2026 z Trezora)

**Status:** done (2026-12-05), PR do `feature/05-akty-przywolane-w-tekscie-projektu`

- [x] Harmonogram w procesie aplikacji `api` uruchamia import raz na dobę w nocy; pierwszy pełny import nie startuje automatycznie przy uruchomieniu aplikacji.
- [x] Sejm: przyrostowo po `changeDate`; ELI: procesy z nowym adresem ELI; Trezor: kolejny nieopublikowany miesiąc.
- [x] Wyzwalacz importu przyjmuje wybór źródła (Sejm, ELI, budżet) albo pełny import.
- [x] Operacja ponownego wyprowadzenia danych domenowych z surowych kopii; test potwierdza ten sam wynik i zero zapytań do źródeł (ADR-0001).
- [x] Przebiegi nocne i ręczne rozróżnione w liście przebiegów.
- [x] Test na seamie HTTP API: drugi import po zmianie jednego nagranego procesu przetwarza tylko ten proces.
