---
name: polish-gov-research
description: Przeprowadza pogłębiony research informacji publicznych, aktów prawnych, komunikatów i rejestrów na polskich stronach rządowych (gov.pl, sejm.gov.pl, rcl.gov.pl, BIP). Używaj zawsze, gdy użytkownik pyta o przepisy, projekty ustaw, komunikaty KPRM, ministerstw lub dane z rejestrów publicznych.
---

# Zasady researchu w polskich źródłach publicznych

Podczas wyszukiwania informacji trzymaj się poniższej hierarchii i procedury:

## 1. Priorytetowe domeny (Search Dorking)
Zawsze zawężaj zapytania wyszukiwania za pomocą operatorów `site:`, stosując kolejność od najbardziej wiążących źródeł:
1. **Akty prawne obowiązujące:** `site:isap.sejm.gov.pl` oraz `site:dziennikustaw.gov.pl`
2. **Proces legislacyjny i projekty ustaw:** `site:legislacja.rcl.gov.pl` oraz `site:sejm.gov.pl` (druki sejmowe)
3. **Komunikaty rządu i ministerstw:** `site:gov.pl` (w tym `site:gov.pl/web/premier`, `site:gov.pl/web/finanse` itp.)
4. **Biuletyny Informacji Publicznej:** `site:bip.gov.pl` lub `inurl:bip`
5. **Dane statystyczne:** `site:stat.gov.pl` (GUS)

## 2. Procedura weryfikacji
- **Rozróżniaj stan prawny:** Zawsze weryfikuj, czy znaleziony dokument to **projekt** (RCL/druk sejmowy), czy **akt obowiązujący** (Dz.U. / tekst jednolity w ISAP).
- **Weryfikacja daty:** Polskie przepisy często ulegają nowelizacjom – szukaj frazy `"tekst jednolity"` lub `"obwieszczenie Marszałka Sejmu"`.
- **Pobieranie treści:** Jeśli trafisz na dokument PDF (np. uzasadnienie ustawy, rozporządzenie), pobierz jego treść lub streszczenie zamiast opierać się wyłącznie na snippecie z wyszukiwarki.

## 3. Format raportu
Każdą odpowiedź opartą na researchu zakończ sekcją **Źródła i podstawa prawna**, podając:
- Dokładny tytuł dokumentu / komunikatu,
- Datę publikacji lub sygnaturę (np. Dz.U. 2026 poz. XXX, nr druku sejmowego, nr wykazu prac legislacyjnych UD/UC),
- Bezpośredni link do źródła `.gov.pl` lub `.sejm.gov.pl`.
