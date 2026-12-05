-- Budżet państwa z Trezora: pozycje Rb-27 (dochody) i Rb-28 (wydatki) wyprowadzone z surowych odpowiedzi (ADR-0001)
-- oraz widoki z podsumowaniami. Kwoty w zł, narastająco od początku roku; plan to plan po zmianach.

CREATE TABLE budget_item (
    id              bigserial PRIMARY KEY,
    report          text           NOT NULL CHECK (report IN ('rb27', 'rb28')),
    year            integer        NOT NULL,
    month           integer        NOT NULL CHECK (month BETWEEN 1 AND 12),
    disposer_id     integer        NOT NULL,
    -- Sprawozdanie zbiorcze dysponenta nadrzędnego powtarza kwoty podległych; sumy bez niego zgadzają się ze sprawozdaniem operatywnym MF.
    aggregate       boolean        NOT NULL,
    part            text           NOT NULL,
    division        text           NOT NULL,
    chapter         text           NOT NULL,
    paragraph       text           NOT NULL,
    plan            numeric(18, 2) NOT NULL,
    executed        numeric(18, 2) NOT NULL,
    raw_response_id bigint         NOT NULL REFERENCES raw_response (id)
);
CREATE INDEX budget_item_period_idx ON budget_item (report, year, month);

-- Miesiąc wchodzi do podsumowań dopiero, gdy są oba sprawozdania; deficyt = dochody − wydatki (ujemny, gdy wydatki większe).
CREATE VIEW budget_monthly_total AS
SELECT year,
       month,
       revenue_plan,
       revenue_executed,
       expenditure_plan,
       expenditure_executed,
       revenue_plan - expenditure_plan         AS deficit_plan,
       revenue_executed - expenditure_executed AS deficit_executed
FROM (SELECT year,
             month,
             sum(plan) FILTER (WHERE report = 'rb27')     AS revenue_plan,
             sum(executed) FILTER (WHERE report = 'rb27') AS revenue_executed,
             sum(plan) FILTER (WHERE report = 'rb28')     AS expenditure_plan,
             sum(executed) FILTER (WHERE report = 'rb28') AS expenditure_executed
      FROM budget_item
      WHERE NOT aggregate
      GROUP BY year, month) t
WHERE revenue_plan IS NOT NULL
  AND expenditure_plan IS NOT NULL;

-- Źródła dochodów. Plan podatków MF przypisuje rozdziałom 75690–75693 (§ 1600), a wykonanie paragrafom
-- poszczególnych podatków, więc mapujemy oba. Sprawdzone ze sprawozdaniem operatywnym MF za I–IX 2026 (TABLICA 3).
CREATE VIEW budget_revenue_by_source AS
SELECT year,
       month,
       source,
       sum(plan)     AS plan,
       sum(executed) AS executed
FROM (SELECT year,
             month,
             plan,
             executed,
             CASE
                 WHEN chapter = '75690' OR left(paragraph, 3) = '014' THEN 'vat'
                 WHEN chapter = '75693' OR left(paragraph, 3) IN ('009', '011', '012') THEN 'excise'
                 WHEN chapter = '75692' OR left(paragraph, 3) = '002' THEN 'cit'
                 WHEN chapter = '75691' OR left(paragraph, 3) IN ('001', '003', '004', '017', '020') THEN 'pit'
                 ELSE 'other'
                 END AS source
      FROM budget_item
      WHERE report = 'rb27'
        AND NOT aggregate) t
GROUP BY year, month, source;

-- Nazwy działów z najnowszego zapisanego słownika Trezora.
CREATE VIEW budget_division_name AS
SELECT DISTINCT ON (d ->> 'dzial') d ->> 'dzial' AS division, d ->> 'opis' AS name
FROM raw_response r,
     jsonb_array_elements(r.body_json -> 'data') d
WHERE r.id = (SELECT max(id)
              FROM raw_response
              WHERE source = 'trezor'
                AND resource = 'dictionary/divisions/1' -- słownik działów mieści się na jednej stronie
                AND status = 200
                AND body_json IS NOT NULL)
ORDER BY d ->> 'dzial', d ->> 'aktywny_od' DESC;

CREATE VIEW budget_expenditure_by_division AS
SELECT i.year,
       i.month,
       i.division,
       n.name,
       sum(i.plan)     AS plan,
       sum(i.executed) AS executed
FROM budget_item i
         LEFT JOIN budget_division_name n ON n.division = i.division
WHERE i.report = 'rb28'
  AND NOT i.aggregate
GROUP BY i.year, i.month, i.division, n.name;
