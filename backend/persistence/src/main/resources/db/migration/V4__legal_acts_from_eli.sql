-- Akty prawne z ELI (zapisane raz, współdzielone między procesami) i relacja „zmienia”: proces → akt z dniem wejścia w życie.

ALTER TABLE legislative_process ADD COLUMN eli text;

CREATE TABLE legal_act (
    eli              text PRIMARY KEY,
    title            text    NOT NULL,
    published_in     text,
    status           text,
    promulgated_on   date,
    entry_into_force date,
    executive_acts   integer NOT NULL,
    tribunal_rulings integer NOT NULL,
    isap_id          text,
    raw_response_id  bigint  NOT NULL REFERENCES raw_response (id)
);

CREATE TABLE amendment (
    term             integer NOT NULL,
    number           text    NOT NULL,
    eli              text    NOT NULL REFERENCES legal_act (eli),
    entry_into_force date,
    PRIMARY KEY (term, number, eli),
    FOREIGN KEY (term, number) REFERENCES legislative_process (term, number) ON DELETE CASCADE
);
