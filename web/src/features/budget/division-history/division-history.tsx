import { Text } from '@astryxdesign/core/Text';
import { Section } from '../../../shared/section/section';
import { SourceInfo } from '../../../shared/source-info/source-info';
import { Table } from '../../../shared/table/table';
import { trezorUrl } from '../../../shared/data-sources';
import { MONTHS_GENITIVE, MONTHS_SHORT } from '../budget.utils';
import { yearLabel, yearRange } from '../history-chart/history-chart.utils';
import type { DivisionHistoryProps } from './division-history.props';
import { isNotNil } from '../../../shared/type-guards/type-guards';
import { TOP_DIVISIONS } from '../budget-report/budget-report.utils';
import { divisionRows, referenceYear } from './division-history.utils';

export function DivisionHistory({ years }: DivisionHistoryProps) {
  const range = yearRange(years);
  const reference = referenceYear(years);
  const current = years.find((y) => y.month < 12);

  return (
    <Section id="budget-divisions-history" title={`Wydatki według działów w latach ${range}`}>
      <Text as="p" color="secondary" textWrap="pretty">
        Wykonanie, mld zł. {TOP_DIVISIONS} działów o największych wydatkach w {reference?.year} r. i pozostałe działy
        razem. Klasyfikacja budżetowa zmieniała się w tych latach: „–” znaczy, że w danym roku dział nie miał wydatków albo jeszcze
        nie istniał. Kwoty nie uwzględniają inflacji.
        {isNotNil(current) && ` Rok ${current.year} jest w toku: kwoty narastająco do końca ${MONTHS_GENITIVE[current.month - 1]}.`}
      </Text>
      <Table
        label={`Wydatki według działów w latach ${range}, wykonanie, mld zł`}
        rows={divisionRows(years)}
        stickyFirstColumn
        columns={[
          { key: 'name', header: 'Dział', width: { type: 'pixel', value: 200 } },
          ...years.map((y) => ({
            key: String(y.year),
            header: y.month < 12 ? `${y.year} do ${MONTHS_SHORT[y.month - 1]}` : String(y.year),
            align: 'end' as const,
          })),
        ]}
      />
      {isNotNil(reference) && (
        <SourceInfo
          dataset="divisions"
          links={[{ label: `Trezor, Rb-28 za ${yearLabel(reference)}`, href: trezorUrl('RB28', reference.year, reference.month) }]}
        />
      )}
    </Section>
  );
}
