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

-- Źródło dochodu po rozdziale (plan podatków MF przypisuje rozdziałom 75690–75693), po paragrafie (wykonanie)
-- albo po obu naraz (udziały JST w PIT i CIT, jak w V11);
-- `paragraph` to trzy pierwsze cyfry paragrafu pozycji (czwarta to źródło finansowania). Rok obowiązywania jak w słowniku Trezora.
CREATE TABLE budget_revenue_source_map (
    year_from integer NOT NULL,
    year_to   integer, -- NULL: obowiązuje nadal
    chapter   text,
    paragraph text,
    source    text    NOT NULL,
    CHECK (chapter IS NOT NULL OR paragraph IS NOT NULL)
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
       -- klasyfikacja od 2027 (ze słownika Trezora; bez odsetek i karty podatkowej, jak do 2026)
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

-- Udziały JST: do 2026 zwykły paragraf podatku w rozdziale udziałów, od 2027 osobne paragrafy 119 (PIT) i 122 (CIT).
INSERT INTO budget_revenue_source_map (year_from, year_to, chapter, paragraph, source)
SELECT greatest(c.year_from, p.year_from), p.year_to, c.chapter, p.paragraph, p.source
FROM (VALUES (2015, '75621'), (2015, '75622'), (2015, '75623'), (2017, '75634'), (2025, '75640')) c (year_from, chapter),
     (VALUES (2015, 2026, '001', 'pit_jst_share'),
             (2015, 2026, '002', 'cit_jst_share'),
             (2027, NULL, '119', 'pit_jst_share'),
             (2027, NULL, '122', 'cit_jst_share')) p (year_from, year_to, paragraph, source);

-- Te same kolumny i źródła co w V11; pierwszeństwo: rozdział z paragrafem, rozdział, paragraf.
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
                         AND (m.chapter IS NULL OR m.chapter = i.chapter)
                         AND (m.paragraph IS NULL OR m.paragraph = left(i.paragraph, 3))
                       ORDER BY m.chapter IS NULL, m.paragraph IS NULL
                       LIMIT 1), 'other') AS source
      FROM budget_item i
      WHERE i.report = 'rb27'
        AND NOT i.aggregate) t
GROUP BY year, month, source;

-- Te same kolumny co w V11, kody udziałów z mapowania.
CREATE OR REPLACE VIEW budget_jst_tax_share AS
SELECT i.year,
       i.month,
       CASE m.source WHEN 'pit_jst_share' THEN 'pit' ELSE 'cit' END AS tax,
       CASE i.chapter
           WHEN '75621' THEN 'municipalities'
           WHEN '75622' THEN 'counties'
           WHEN '75623' THEN 'voivodeships'
           WHEN '75640' THEN 'cities_with_county_rights'
           WHEN '75634' THEN 'metropolitan_union'
           END                                                      AS level,
       sum(i.plan)                                                  AS plan,
       sum(i.executed)                                              AS executed
FROM budget_item i
         JOIN budget_revenue_source_map m
              ON m.chapter = i.chapter
                  AND m.paragraph = left(i.paragraph, 3)
                  AND i.year >= m.year_from
                  AND (m.year_to IS NULL OR i.year <= m.year_to)
WHERE i.report = 'rb27'
  AND NOT i.aggregate
  AND m.source IN ('pit_jst_share', 'cit_jst_share')
GROUP BY i.year, i.month, tax, level;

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
