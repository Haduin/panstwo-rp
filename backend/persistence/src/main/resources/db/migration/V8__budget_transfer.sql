-- Transfery z budżetu państwa do funduszy, NFZ i samorządów (Rb-28, kasowo, narastająco, zł), bez sprawozdań zbiorczych.
-- Paragraf porównujemy po trzech cyfrach: czwarta to źródło finansowania. Kody sprawdzone w Trezorze za I–IX 2026.
-- shortcut: kody na sztywno według klasyfikacji 2026, od 2027 paragrafy się zmieniają (#27); wtedy przenieść do mapowania zależnego od roku.
CREATE VIEW budget_transfer AS
SELECT year,
       month,
       recipient,
       sum(plan)     AS plan,
       sum(executed) AS executed
FROM (SELECT year,
             month,
             plan,
             executed,
             CASE
                 WHEN chapter = '75303' AND left(paragraph, 3) = '243' THEN 'fus'
                 WHEN chapter = '75305' AND left(paragraph, 3) = '243' THEN 'fer'
                 WHEN chapter = '75310' AND left(paragraph, 3) = '243' THEN 'fep'
                 WHEN chapter = '75313' THEN 'commissioned_benefits'
                 WHEN chapter = '85136' AND left(paragraph, 3) = '257' THEN 'nfz'
                 WHEN left(paragraph, 3) = '292' THEN 'jst_subsidy'
                 -- dotacje celowe dla gmin (20x, 63x), powiatów (21x, 64x) i województw (22x, 65x)
                 WHEN left(paragraph, 3) IN ('201', '202', '203', '204', '211', '212', '213', '221', '222', '223',
                                             '631', '632', '633', '641', '642', '643', '651', '652', '653') THEN 'jst_grants'
                 END AS recipient
      FROM budget_item
      WHERE report = 'rb28'
        AND NOT aggregate) t
WHERE recipient IS NOT NULL
GROUP BY year, month, recipient;
