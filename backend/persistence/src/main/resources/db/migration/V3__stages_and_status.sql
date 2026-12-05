-- Drzewo etapów procesu z wynikami głosowań i status projektu wyliczany w module domain (null = ustawa).

ALTER TABLE legislative_process ADD COLUMN status text;
CREATE INDEX legislative_process_status_idx ON legislative_process (status);

CREATE TABLE stage (
    id             bigserial PRIMARY KEY,
    term           integer NOT NULL,
    number         text    NOT NULL,
    parent_id      bigint REFERENCES stage (id) ON DELETE CASCADE,
    position       integer NOT NULL,
    stage_date     date,
    type           text,
    name           text    NOT NULL,
    decision       text,
    print_number   text,
    voting_yes     integer,
    voting_no      integer,
    voting_abstain integer,
    FOREIGN KEY (term, number) REFERENCES legislative_process (term, number) ON DELETE CASCADE,
    CHECK ((voting_yes IS NULL) = (voting_no IS NULL) AND (voting_no IS NULL) = (voting_abstain IS NULL))
);
CREATE INDEX stage_process_idx ON stage (term, number, id);
