import { Link } from '@astryxdesign/core/Link';
import { Text } from '@astryxdesign/core/Text';
import { trezorUrl } from '../../../shared/data-sources';
import { Section } from '../../../shared/section/section';
import { SourceInfo } from '../../../shared/source-info/source-info';
import { Table } from '../../../shared/table/table';
import { yearRange } from '../history-chart/history-chart.utils';
import { LOCAL_GOVERNMENT_ID } from '../local-government/local-government.utils';
import type { TaxSplitHistoryProps } from './tax-split-history.props';
import { SHARED_TAXES, splitRow } from './tax-split-history.utils';

// na wąskim ekranie astryx ścieśnia kolumny i ucina nagłówki; stała szerokość mieści „samorządów”, a tabela przewija się w bok
const COLUMN = { type: 'pixel', value: 112 } as const;

/** PIT i CIT rok po roku: wpływy, udziały samorządów i reszta w budżecie państwa. */
export function TaxSplitHistory({ years, hasLocalGovernment }: TaxSplitHistoryProps) {
  const range = yearRange(years);
  const last = years[years.length - 1];

  return (
    <Section id="budget-tax-split-history" title={`PIT i CIT w latach ${range}`}>
      <Text as="p" color="secondary" textWrap="pretty">
        mld zł. Przy każdym podatku trzy kwoty: wszystkie wpływy, część przekazana samorządom (gminom, powiatom,
        województwom) i to, co zostaje w budżecie państwa. W roku w toku ta reszta może być ujemna, bo zwroty z rozliczeń
        rocznych obniżają wpływy, a udziały płyną co miesiąc. Kwoty nie uwzględniają inflacji.
        {hasLocalGovernment && (
          <>
            {' '}Ile samorządy mają razem ze wszystkich źródeł, pokazuje sekcja{' '}
            <Link href={`#${LOCAL_GOVERNMENT_ID}`}>„Samorządy w latach”</Link>.
          </>
        )}
      </Text>
      <Table
        label={`PIT i CIT w latach ${range}: wpływy, udziały samorządów i budżet państwa, mld zł`}
        stickyFirstColumn
        rows={years.map(splitRow)}
        columns={[
          { key: 'year', header: 'Rok' },
          ...SHARED_TAXES.flatMap(({ code, name }) => [
            { key: `${code}Gross`, header: `${name}: wpływy`, align: 'end' as const, width: COLUMN },
            { key: `${code}Shares`, header: `${name}: dla samorządów`, align: 'end' as const, width: COLUMN },
            { key: `${code}Net`, header: `${name}: budżet państwa`, align: 'end' as const, width: COLUMN },
          ]),
        ]}
      />
      <SourceInfo dataset="revenue" links={[{ label: `Trezor, Rb-27 za ${last.year}`, href: trezorUrl('RB27', last.year, last.month) }]} />
    </Section>
  );
}
