-- Wskaźnik cen towarów i usług konsumpcyjnych (CPI) z GUS BDL, rok do roku (analogiczny okres poprzedniego roku = 100).
-- quarter = 0: średnia roczna; 1–4: kwartał roku, którego średniej GUS jeszcze nie podał.
-- Całość zastępuje poprzednią w jednej transakcji: odpowiedź BDL zawsze zawiera pełny szereg.
CREATE TABLE consumer_price_index (
    year            integer       NOT NULL,
    quarter         integer       NOT NULL CHECK (quarter BETWEEN 0 AND 4),
    value           numeric(8, 3) NOT NULL,
    raw_response_id bigint        NOT NULL REFERENCES raw_response (id),
    PRIMARY KEY (year, quarter)
);
