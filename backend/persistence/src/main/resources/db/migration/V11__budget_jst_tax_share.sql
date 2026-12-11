-- Udziały JST w PIT i CIT (#64). W Rb-27 budżet państwa księguje je jako ujemne dochody w rozdziałach udziałów
-- (75621 gminy, 75622 powiaty, 75623 województwa, 75640 miasta na prawach powiatu od 2025, 75634 związek metropolitalny;
-- § 001x = PIT, § 002x = CIT). Wydzielamy je ze źródeł „pit” i „cit”, które odtąd są wpływami brutto.
-- Kwoty udziałów zostają ujemne, więc suma źródeł dalej równa się dochodom ogółem.
-- Plan PIT i CIT (75691, 75692 § 1600) MF podaje po odjęciu udziałów: porównywać go z wpływami pomniejszonymi o udziały.
CREATE OR REPLACE VIEW budget_revenue_by_source AS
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
                 WHEN chapter IN ('75621', '75622', '75623', '75634', '75640') AND left(paragraph, 3) = '001' THEN 'pit_jst_share'
                 WHEN chapter IN ('75621', '75622', '75623', '75634', '75640') AND left(paragraph, 3) = '002' THEN 'cit_jst_share'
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

-- Te same udziały według szczebla samorządu (kwoty ujemne, jak w Rb-27).
CREATE VIEW budget_jst_tax_share AS
SELECT year,
       month,
       CASE left(paragraph, 3) WHEN '001' THEN 'pit' ELSE 'cit' END AS tax,
       CASE chapter
           WHEN '75621' THEN 'municipalities'
           WHEN '75622' THEN 'counties'
           WHEN '75623' THEN 'voivodeships'
           WHEN '75640' THEN 'cities_with_county_rights'
           WHEN '75634' THEN 'metropolitan_union'
           END                                                    AS level,
       sum(plan)                                                  AS plan,
       sum(executed)                                              AS executed
FROM budget_item
WHERE report = 'rb27'
  AND NOT aggregate
  AND chapter IN ('75621', '75622', '75623', '75634', '75640')
  AND left(paragraph, 3) IN ('001', '002')
GROUP BY year, month, tax, level;
