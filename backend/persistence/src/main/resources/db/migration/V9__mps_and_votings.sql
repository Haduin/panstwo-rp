-- Osoby i ich role w czasie (#53): na razie mandat posła z API Sejmu; senatorowie (#54) i ministrowie (#55) dołączą jako inne rodzaje ról.
-- shortcut: jedna osoba na mandat posła w kadencji, bo ID z /MP jest nadawane w obrębie kadencji; łączenie osób między kadencjami i źródłami w #66.

CREATE TABLE person (
    id              bigserial PRIMARY KEY,
    first_name      text NOT NULL,
    second_name     text,
    last_name       text NOT NULL,
    first_last_name text NOT NULL,
    accusative_name text,
    birth_date      date
);

-- kind = 'mp': term i source_id (ID z /MP) identyfikują mandat; pola okręgu i klubu dotyczą tylko posła.
CREATE TABLE person_role (
    id              bigserial PRIMARY KEY,
    person_id       bigint  NOT NULL REFERENCES person (id) ON DELETE CASCADE,
    kind            text    NOT NULL,
    term            integer NOT NULL,
    source_id       text    NOT NULL,
    active          boolean NOT NULL,
    started_on      date,
    ended_on        date,
    end_reason      text,
    club            text,
    district_num    integer,
    district_name   text,
    voivodeship     text,
    raw_response_id bigint  NOT NULL REFERENCES raw_response (id),
    UNIQUE (kind, term, source_id)
);
CREATE INDEX person_role_person_idx ON person_role (person_id);

CREATE TABLE club (
    term    integer NOT NULL,
    id      text    NOT NULL,
    name    text    NOT NULL,
    PRIMARY KEY (term, id)
);

CREATE TABLE club_member (
    term      integer NOT NULL,
    club_id   text    NOT NULL,
    mp_id     integer NOT NULL,
    function  text,
    join_date date,
    PRIMARY KEY (term, club_id, mp_id),
    FOREIGN KEY (term, club_id) REFERENCES club (term, id) ON DELETE CASCADE
);

CREATE TABLE committee (
    term             integer NOT NULL,
    code             text    NOT NULL,
    name             text    NOT NULL,
    name_genitive    text,
    type             text    NOT NULL,
    scope            text,
    appointment_date date,
    composition_date date,
    PRIMARY KEY (term, code)
);

CREATE TABLE committee_member (
    term      integer NOT NULL,
    code      text    NOT NULL,
    mp_id     integer NOT NULL,
    club      text,
    function  text,
    join_date date,
    PRIMARY KEY (term, code, mp_id),
    FOREIGN KEY (term, code) REFERENCES committee (term, code) ON DELETE CASCADE
);

-- Wszystkie głosowania kadencji; ustawowe to te, do których prowadzi etap procesu (stage.voting_sitting, stage.voting_number).
CREATE TABLE voting (
    term              integer     NOT NULL,
    sitting           integer     NOT NULL,
    number            integer     NOT NULL,
    sitting_day       integer     NOT NULL,
    voted_at          timestamptz NOT NULL,
    kind              text        NOT NULL,
    title             text        NOT NULL,
    topic             text,
    description       text,
    majority_type     text,
    majority_votes    integer,
    yes               integer     NOT NULL,
    no                integer     NOT NULL,
    abstain           integer     NOT NULL,
    not_participating integer     NOT NULL,
    total_voted       integer     NOT NULL,
    options           jsonb,
    raw_response_id   bigint      NOT NULL REFERENCES raw_response (id),
    PRIMARY KEY (term, sitting, number)
);

-- mp_id to ID z /MP tej samej kadencji; club to klub posła w chwili głosowania (historia przynależności).
CREATE TABLE vote (
    term       integer NOT NULL,
    sitting    integer NOT NULL,
    number     integer NOT NULL,
    mp_id      integer NOT NULL,
    club       text,
    vote       text    NOT NULL,
    list_votes jsonb,
    PRIMARY KEY (term, sitting, number, mp_id),
    FOREIGN KEY (term, sitting, number) REFERENCES voting (term, sitting, number) ON DELETE CASCADE
);
CREATE INDEX vote_mp_idx ON vote (term, mp_id);

ALTER TABLE stage
    ADD COLUMN voting_sitting   integer,
    ADD COLUMN voting_number    integer,
    ADD COLUMN rapporteur_mp_id integer,
    ADD COLUMN rapporteur_name  text;
CREATE INDEX stage_voting_idx ON stage (term, voting_sitting, voting_number);

-- Podpisani pod projektem poselskim, z pierwszej strony PDF druku; mp_id null, gdy nazwiska nie ma wśród posłów kadencji.
CREATE TABLE sponsor (
    term           integer NOT NULL,
    number         text    NOT NULL,
    position       integer NOT NULL,
    name           text    NOT NULL,
    mp_id          integer,
    representative boolean NOT NULL,
    PRIMARY KEY (term, number, position),
    FOREIGN KEY (term, number) REFERENCES legislative_process (term, number) ON DELETE CASCADE
);
