-- Skład Rady Ministrów (#55): urząd ministra to rola kind = 'minister' w tym samym modelu osób co posłowie.
-- Kadencja Sejmu ministra nie dotyczy (term null); source_id to ELI postanowienia Prezydenta, które rolę otwiera
-- (albo zamyka, gdy powołanie jest sprzed zakresu danych). ended_on to dzień odwołania: tego dnia urząd sprawuje już następca.
-- shortcut: osoba ministra tworzona osobno od posła, łączenie tej samej osoby w #66.
ALTER TABLE person_role ALTER COLUMN term DROP NOT NULL;
ALTER TABLE person_role ADD COLUMN office text;

-- Urzędy upoważnione do przedstawiania stanowiska Rządu w pracach nad projektem rządowym, z pisma przewodniego druku.
-- [mention]: fragment pisma, np. „Minister – Członek Rady Ministrów Maciej Berek”; osobę ustala skład rządu w dniu wpłynięcia projektu.
CREATE TABLE government_representative (
    term     integer NOT NULL,
    number   text    NOT NULL,
    position integer NOT NULL,
    office   text    NOT NULL,
    mention  text    NOT NULL,
    PRIMARY KEY (term, number, position),
    FOREIGN KEY (term, number) REFERENCES legislative_process (term, number) ON DELETE CASCADE
);
