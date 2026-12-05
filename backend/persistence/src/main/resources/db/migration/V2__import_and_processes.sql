-- Przebiegi importu, surowe odpowiedzi źródeł (ADR-0001) i procesy legislacyjne wyprowadzone z tych odpowiedzi.

CREATE TABLE import_run (
    id           bigserial PRIMARY KEY,
    source       text        NOT NULL,
    mode         text        NOT NULL,
    started_at   timestamptz NOT NULL,
    finished_at  timestamptz,
    record_count integer
);

CREATE TABLE import_error (
    id      bigserial PRIMARY KEY,
    run_id  bigint NOT NULL REFERENCES import_run (id) ON DELETE CASCADE,
    key     text   NOT NULL,
    message text   NOT NULL
);
CREATE INDEX import_error_run_idx ON import_error (run_id);

CREATE TABLE raw_response (
    id           bigserial PRIMARY KEY,
    run_id       bigint REFERENCES import_run (id),
    source       text        NOT NULL,
    resource     text        NOT NULL,
    url          text        NOT NULL,
    fetched_at   timestamptz NOT NULL,
    status       integer     NOT NULL,
    content_type text,
    body_json    jsonb,
    body_bytes   bytea,
    CHECK (body_json IS NULL OR body_bytes IS NULL)
);
CREATE INDEX raw_response_resource_idx ON raw_response (source, resource, id);

CREATE TABLE legislative_process (
    term            integer     NOT NULL,
    number          text        NOT NULL,
    title           text        NOT NULL,
    proposer        text        NOT NULL,
    received_on     date,
    passed_on       date,
    signed_on       date,
    changed_at      timestamptz,
    fetched_at      timestamptz NOT NULL,
    raw_response_id bigint      NOT NULL REFERENCES raw_response (id),
    PRIMARY KEY (term, number)
);
