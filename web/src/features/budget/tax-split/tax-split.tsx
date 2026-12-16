import { Link } from '@astryxdesign/core/Link';
import { Text } from '@astryxdesign/core/Text';
import { Section } from '../../../shared/section/section';
import { Table } from '../../../shared/table/table';
import { LOCAL_GOVERNMENT_ID } from '../local-government/local-government.utils';
import type { TaxSplitProps } from './tax-split.props';
import { MEASURES, splitColumns } from './tax-split.utils';

/** PIT i CIT: wpływy, część przekazana samorządom i reszta w budżecie państwa z jej planem. */
export function TaxSplit({ lines, until, source, hasLocalGovernment }: TaxSplitProps) {
  const taxes = splitColumns(lines);
  if (taxes.length === 0) return null;

  return (
    <Section id="budget-tax-split" title="PIT i CIT: ile trafia do samorządów">
      <Text as="p" color="secondary">
        mld zł, {until}. Część wpływów z PIT i CIT należy do gmin, powiatów i województw. Budżet państwa przekazuje ją
        samorządom co miesiąc, więc w jego dochodach zostaje reszta i tylko dla niej jest plan.
        {taxes.some((t) => t.net < 0) &&
          ' Reszta może być w trakcie roku ujemna, bo zwroty z rozliczeń rocznych obniżają wpływy.'}
        {hasLocalGovernment && (
          <>
            {' '}Wszystkie dochody samorządów pokazuje sekcja <Link href={`#${LOCAL_GOVERNMENT_ID}`}>„Samorządy w latach”</Link>.
          </>
        )}
      </Text>
      <Table
        label={`PIT i CIT: wpływy, udziały samorządów i budżet państwa, mld zł, ${until}`}
        rows={MEASURES.map((m) => ({ id: m.key, name: m.name, ...Object.fromEntries(taxes.map((t) => [t.code, m.value(t)])) }))}
        columns={[
          { key: 'name', header: 'Kwota', width: { type: 'proportional', value: 2 } },
          ...taxes.map((t) => ({ key: t.code, header: t.name, align: 'end' as const })),
        ]}
      />
      {source}
    </Section>
  );
}
