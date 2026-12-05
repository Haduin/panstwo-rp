# Surowe odpowiedzi źródeł jako źródło prawdy

Każda odpowiedź z zewnętrznego źródła (API Sejmu, ELI, Trezor MF, PDF-y i DOCX-y druków) jest zapisywana w PostgreSQL w postaci surowej, razem ze źródłem, adresem URL i czasem pobrania. Dane domenowe (procesy legislacyjne, etapy, akty zmieniane i przywołane, OSR, budżet) są z tej kopii wyprowadzane, a nie zapisywane od razu przy pobieraniu.

Powody: źródła zmieniają treść i formaty bez ostrzeżenia, a analiza (także analiza AI) musi dać się odtworzyć na tej samej wersji danych, na której powstała. Parsery będą poprawiane, np. OSR z PDF czy przywołania z tekstu projektu. Kopia pozwala wtedy przeliczyć dane domenowe bez ponownego obciążania API.

## Considered Options

- Zapisywać od razu tylko dane domenowe. Prostsze, ale każda poprawka parsera wymaga ponownego pobrania wszystkiego, a stara wersja źródła przepada.
- Surowe pliki na dysku zamiast w bazie. Odrzucone na POC, bo rozdziela dane, które i tak trzeba łączyć z metadanymi pobrania. Można wrócić do tej opcji, gdy rozmiar PDF-ów stanie się problemem.

## Consequences

- Baza rośnie o surowe PDF-y i odpowiedzi JSON. Duże obiekty mogą później trafić do magazynu plików, ale metadane zostają w bazie.
- Import ma dwa kroki: pobierz i zapisz kopię, potem wyprowadź dane domenowe. Drugi krok da się uruchomić ponownie bez pierwszego.
