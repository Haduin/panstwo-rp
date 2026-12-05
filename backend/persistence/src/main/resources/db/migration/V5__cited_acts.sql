-- Relacja „przywołuje”: proces → akt prawny przywołany w tekście projektu (niepotwierdzony), bez daty.
-- Rozłączna z relacją „zmienia” (amendment): ustawa z adresem ELI nie ma aktów przywołanych.

CREATE TABLE citation (
    term   integer NOT NULL,
    number text    NOT NULL,
    eli    text    NOT NULL REFERENCES legal_act (eli),
    PRIMARY KEY (term, number, eli),
    FOREIGN KEY (term, number) REFERENCES legislative_process (term, number) ON DELETE CASCADE
);
