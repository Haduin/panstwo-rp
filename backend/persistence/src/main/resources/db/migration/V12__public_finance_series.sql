-- Szeregi czasowe MF „Finanse publiczne” (dane.gov.pl, zbiór 4315): budżet państwa, JST, FUS, FER, FP, NFZ, fundusze BGK.
-- Rekord = podmiot × pozycja × kwartał. Wartość za kwartał (nie narastająco), w jednostce ze źródła (`unit`).
-- Brak rekordu = „b.d.” w źródle. Cały plik zastępuje poprzedni w jednej transakcji.
CREATE TABLE public_finance_series (
    entity          text           NOT NULL,
    position        integer        NOT NULL,
    subject         text           NOT NULL,
    item            text           NOT NULL,
    unit            text           NOT NULL,
    year            integer        NOT NULL,
    quarter         integer        NOT NULL CHECK (quarter BETWEEN 1 AND 4),
    value           numeric(24, 9) NOT NULL,
    raw_response_id bigint         NOT NULL REFERENCES raw_response (id),
    PRIMARY KEY (entity, position, year, quarter)
);
