# 05: Akty przywołane w tekście projektu

**What to build:** Szczegóły projektu ustawy, który nie ma jeszcze adresu ELI, pokazują akty przywołane w jego tekście jako osobną relację, wyraźnie oznaczoną jako niepotwierdzoną, żeby obywatel miał orientację, czego projekt może dotyczyć.

**Blocked by:** 04 (Ustawa i akty zmieniane z ELI)

**Status:** ready-for-agent

- [ ] Tekst projektu pobierany z załącznika DOCX druku (gdy istnieje) i zapisany jako surowa kopia.
- [ ] Przywołania „Dz. U. z RRRR r. poz. N” zamieniane na akty prawne przez ten sam mechanizm co w 04, łącznie z rozwiązywaniem obwieszczeń; duplikaty po rozwiązaniu usuwane.
- [ ] Relacja „przywołuje” (proces → akt prawny, bez daty), rozłączna z relacją „zmienia”.
- [ ] Projekt bez DOCX (część projektów poselskich): brak aktów przywołanych, bez błędu importu.
- [ ] Endpoint szczegółów zwraca akty przywołane osobno od zmienianych; OpenAPI i test kontraktowy zaktualizowane.
- [ ] Test na seamie HTTP API na nagranym projekcie bez ELI (np. druk 3245).
