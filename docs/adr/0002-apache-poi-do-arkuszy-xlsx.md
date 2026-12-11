# Apache POI do arkuszy XLSX i XLS

Ministerstwo Finansów publikuje dane sektora finansów publicznych jako arkusze Excela: szeregi czasowe na dane.gov.pl (zbiór 4315, XLSX), udziały JST w PIT i CIT (3313, 1878, XLSX), archiwum wykonania budżetu (zbiór 163, XLS i XLSX) i załączniki do ustawy budżetowej (XLS). Czytamy je przez Apache POI (`org.apache.poi:poi-ooxml`), pierwszą nową zależność do formatów plików w backendzie.

Powody: XLSX to ZIP z XML-em, ale do poprawnych liczb trzeba obsłużyć tablicę wspólnych napisów, typy komórek, liczby zapisane jako tekst i formuły z zapisanym wynikiem. Własny parser byłby dłuższy niż ten dla DOCX w `import-sejm`, a stare pliki `.xls` (format binarny BIFF) i tak wymagają biblioteki. POI czyta oba formaty jednym API.

## Considered Options

- Własny odczyt ZIP i XML, jak dla DOCX. Wystarczy dla jednego prostego arkusza, ale nie dla `.xls`, a każdy nowy plik MF dokładałby przypadki brzegowe.
- FastExcel (`org.dhatim:fastexcel-reader`). Lżejszy i strumieniowy, ale tylko XLSX.

## Consequences

- `import-budget` zależy od `poi-ooxml` (z `xmlbeans` i `commons-compress`, razem kilkanaście MB w dystrybucji).
- Pliki są małe (szeregi 4315 to ok. 135 kB), więc czytamy je w całości w pamięci (`XSSFWorkbook`). Duże CSV (Rb-27S, ok. 64 MB) to inny format i POI ich nie dotyczy.
