import { Heading } from '@astryxdesign/core/Heading';
import { Text } from '@astryxdesign/core/Text';
import { Section } from '../../../shared/section/section';
import { SourceInfo } from '../../../shared/source-info/source-info';
import { Table } from '../../../shared/table/table';
import { DataTable } from '../data-table/data-table';
import { YearBars } from '../year-bars/year-bars';
import type { LocalGovernmentProps } from './local-government.props';
import { chartPoints, LOCAL_GOVERNMENT_ID, quarterLabel, structureRow, totalsRow } from './local-government.utils';

// jak w „PIT i CIT w latach”: stała szerokość mieści nagłówki, a tabela przewija się w bok
const COLUMN = { type: 'pixel', value: 112 } as const;

/** Samorządy razem (gminy, powiaty, województwa): dochody, wydatki, wynik i skąd są dochody, rok po roku. */
export function LocalGovernment({ entity, years }: LocalGovernmentProps) {
  const range = `${years[0].year}–${years[years.length - 1].year}`;
  const current = years.find((y) => y.quarters < 4);

  return (
    <Section id={LOCAL_GOVERNMENT_ID} title={`Samorządy w latach ${range}`}>
      <Text as="p" color="secondary" textWrap="pretty">
        Wszystkie gminy, powiaty i województwa razem, mld zł, kasowo. Najedź na wykres albo przejdź do niego klawiszem Tab
        i użyj strzałek, aby zobaczyć kwoty.
        {current && ` Rok ${current.year} jest w toku: kwoty narastająco za ${quarterLabel(current)}.`} MF publikuje te dane
        kwartalnie, ok. 4 miesiące po końcu kwartału.
      </Text>
      <YearBars
        points={chartPoints(years)}
        title={`Dochody i wydatki samorządów w latach ${range}`}
        // pełny podpis kwartałów nie mieści się na osi przy 390 px; rok w toku oznacza legenda i dymek
        tick={String}
      />
      <Text as="p" type="supporting" color="secondary" textWrap="pretty">
        Tych kwot nie dodajemy do budżetu państwa. Subwencja i dotacje to pieniądze z budżetu państwa, a udziały w PIT i CIT
        budżet przekazuje samorządom z wpływów z tych podatków, więc suma liczyłaby je dwa razy. Kwoty nie uwzględniają
        inflacji.
      </Text>
      <DataTable
        label={`Samorządy w latach ${range}: dochody, wydatki i wynik, mld zł`}
        rows={years.map(totalsRow)}
        columns={[
          { key: 'year', header: 'Rok', width: COLUMN },
          { key: 'revenue', header: 'Dochody', align: 'end' },
          { key: 'expenditure', header: 'Wydatki', align: 'end' },
          { key: 'currentExpenditure', header: 'Wydatki bieżące', align: 'end' },
          { key: 'capitalExpenditure', header: 'Wydatki majątkowe (inwestycje)', align: 'end' },
          { key: 'result', header: 'Wynik: deficyt (−) albo nadwyżka (+)', align: 'end' },
        ]}
      />
      <Heading level={3}>Skąd samorządy mają pieniądze</Heading>
      <Text as="p" color="secondary" textWrap="pretty">
        mld zł. Dochody ogółem to suma pozostałych kolumn. Udziały w PIT i CIT to część podatków płaconych przez mieszkańców
        i firmy, która należy do samorządów. Subwencję samorządy wydają według własnych decyzji, a dotacje na wskazane cele, w
        tym na projekty z funduszy UE.
      </Text>
      <Table
        label={`Dochody samorządów według źródeł w latach ${range}, mld zł`}
        stickyFirstColumn
        rows={years.map(structureRow)}
        columns={[
          { key: 'year', header: 'Rok', width: COLUMN },
          { key: 'revenue', header: 'Dochody ogółem', align: 'end', width: COLUMN },
          { key: 'pit', header: 'Udział w PIT', align: 'end', width: COLUMN },
          { key: 'cit', header: 'Udział w CIT', align: 'end', width: COLUMN },
          { key: 'otherOwn', header: 'Pozostałe dochody własne', align: 'end', width: COLUMN },
          { key: 'subsidy', header: 'Subwencja ogólna', align: 'end', width: COLUMN },
          { key: 'grants', header: 'Dotacje', align: 'end', width: COLUMN },
        ]}
      />
      <SourceInfo
        dataset="localGovernment"
        fetchedAt={entity.fetchedAt}
        links={[
          { label: 'MF, „Szeregi czasowe – finanse publiczne” (XLSX)', href: entity.sourceUrl },
          { label: 'dane.gov.pl, zbiór 4315', href: 'https://dane.gov.pl/pl/dataset/4315' },
        ]}
      />
    </Section>
  );
}
