-- Klasyfikacja budżetowa zależna od roku: od 2027 Trezor ma nowe paragrafy (np. VAT 014 → 101), więc źródła dochodów
-- i nazwy działów czytamy z okresem obowiązywania zamiast stałych kodów.

-- Kody ze słowników Trezora (działy, rozdziały, paragrafy) z okresem obowiązywania, z najnowszej kopii każdej strony.
-- shortcut: gdy słownik skurczy się o stronę, stara ostatnia strona zostaje w widoku; poprawić, gdy Trezor zmniejszy słownik.
CREATE VIEW budget_classification AS
SELECT r.kind,
       d ->> CASE r.kind WHEN 'divisions' THEN 'dzial' WHEN 'chapters' THEN 'rozdzial' ELSE 'paragraf' END AS code,
       d ->> 'opis'                         AS name,
       (d ->> 'aktywny_od')::date           AS valid_from,
       nullif(d ->> 'aktywny_do', '')::date AS valid_to
FROM (SELECT DISTINCT ON (resource) split_part(resource, '/', 2) AS kind, body_json
      FROM raw_response
      WHERE source = 'trezor'
        AND resource ~ '^dictionary/(divisions|chapters|paragraphs)/'
        AND status = 200
        AND body_json IS NOT NULL
      ORDER BY resource, id DESC) r,
     jsonb_array_elements(r.body_json -> 'data') d;

-- Źródło dochodu po rozdziale (plan podatków MF przypisuje rozdziałom 75690–75693) albo po paragrafie (wykonanie);
-- `paragraph` to trzy pierwsze cyfry paragrafu pozycji (czwarta to źródło finansowania). Rok obowiązywania jak w słowniku Trezora.
CREATE TABLE budget_revenue_source_map (
    year_from integer NOT NULL,
    year_to   integer, -- NULL: obowiązuje nadal
    chapter   text,
    paragraph text,
    source    text    NOT NULL,
    CHECK ((chapter IS NULL) <> (paragraph IS NULL))
);

INSERT INTO budget_revenue_source_map (year_from, year_to, chapter, paragraph, source)
VALUES (2024, NULL, '75690', NULL, 'vat'),
       (2024, NULL, '75693', NULL, 'excise'),
       (2024, NULL, '75692', NULL, 'cit'),
       (2024, NULL, '75691', NULL, 'pit'),
       -- klasyfikacja do 2026
       (2015, 2026, NULL, '014', 'vat'),
       (2015, 2026, NULL, '009', 'excise'),
       (2015, 2026, NULL, '011', 'excise'),
       (2015, 2026, NULL, '012', 'excise'),
       (2015, 2026, NULL, '002', 'cit'),
       (2015, 2026, NULL, '001', 'pit'),
       (2015, 2026, NULL, '003', 'pit'),
       (2015, 2026, NULL, '004', 'pit'),
       (2019, 2026, NULL, '017', 'pit'),
       (2016, 2026, NULL, '020', 'pit'),
       -- klasyfikacja od 2027 (ze słownika Trezora; bez odsetek, udziałów JST i karty podatkowej, jak do 2026)
       (2027, NULL, NULL, '101', 'vat'),
       (2027, NULL, NULL, '105', 'excise'),
       (2027, NULL, NULL, '106', 'excise'),
       (2027, NULL, NULL, '107', 'excise'),
       (2027, NULL, NULL, '120', 'cit'),
       (2027, NULL, NULL, '110', 'pit'),
       (2027, NULL, NULL, '111', 'pit'),
       (2027, NULL, NULL, '112', 'pit'),
       (2027, NULL, NULL, '113', 'pit'),
       (2027, NULL, NULL, '114', 'pit'),
       (2027, NULL, NULL, '115', 'pit'),
       (2027, NULL, NULL, '117', 'pit');

-- Te same kolumny co w V7; rozdział ma pierwszeństwo przed paragrafem.
CREATE OR REPLACE VIEW budget_revenue_by_source AS
SELECT year,
       month,
       source,
       sum(plan)     AS plan,
       sum(executed) AS executed
FROM (SELECT i.year,
             i.month,
             i.plan,
             i.executed,
             coalesce((SELECT m.source
                       FROM budget_revenue_source_map m
                       WHERE i.year >= m.year_from
                         AND (m.year_to IS NULL OR i.year <= m.year_to)
                         AND (m.chapter = i.chapter OR m.paragraph = left(i.paragraph, 3))
                       ORDER BY m.chapter IS NULL
                       LIMIT 1), 'other') AS source
      FROM budget_item i
      WHERE i.report = 'rb27'
        AND NOT i.aggregate) t
GROUP BY year, month, source;

-- Nazwa działu obowiązująca w roku pozycji.
DROP VIEW budget_expenditure_by_division;
DROP VIEW budget_division_name;

CREATE VIEW budget_expenditure_by_division AS
SELECT i.year,
       i.month,
       i.division,
       (SELECT c.name
        FROM budget_classification c
        WHERE c.kind = 'divisions'
          AND c.code = i.division
          AND c.valid_from <= make_date(i.year, 12, 31)
          AND (c.valid_to IS NULL OR c.valid_to >= make_date(i.year, 1, 1))
        ORDER BY c.valid_from DESC
        LIMIT 1)       AS name,
       sum(i.plan)     AS plan,
       sum(i.executed) AS executed
FROM budget_item i
WHERE i.report = 'rb28'
  AND NOT i.aggregate
GROUP BY i.year, i.month, i.division;
