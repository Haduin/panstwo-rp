-- OSR projektu rządowego (pkt 6 „Wpływ na sektor finansów publicznych”) wyprowadzony z PDF druku; kwoty w mln zł.
-- Brak wiersza w osr = brak pkt 6 w PDF (albo PDF niepobrany); osr bez osr_row = OSR bez tabeli.

CREATE TABLE osr (
    term     integer   NOT NULL,
    number   text      NOT NULL,
    years    integer[] NOT NULL,
    raw_text text      NOT NULL,
    PRIMARY KEY (term, number),
    FOREIGN KEY (term, number) REFERENCES legislative_process (term, number) ON DELETE CASCADE
);

CREATE TABLE osr_row (
    id       bigserial PRIMARY KEY,
    term     integer   NOT NULL,
    number   text      NOT NULL,
    position integer   NOT NULL,
    section  text      NOT NULL,
    label    text      NOT NULL,
    amounts  numeric[] NOT NULL,
    total    numeric   NOT NULL,
    FOREIGN KEY (term, number) REFERENCES osr (term, number) ON DELETE CASCADE
);
CREATE INDEX osr_row_process_idx ON osr_row (term, number, position);
