import { Link } from '@astryxdesign/core/Link';
import { Text } from '@astryxdesign/core/Text';
import { Section } from '../../../shared/section/section';
import { Table } from '../../../shared/table/table';
import type { TableRow } from '../../../shared/table/table.props';
import { personHref } from '../government.utils';
import { CHANGE_COLUMNS, CHANGES_PAGE_SIZE, changeRows } from './cabinet-changes.utils';
import type { CabinetChangesProps } from './cabinet-changes.props';

/** Zmiany w składzie Rady Ministrów z postanowień Prezydenta, od najnowszych, z linkiem do aktu w Monitorze Polskim. */
export function CabinetChanges({ roles }: CabinetChangesProps) {
  const columns = CHANGE_COLUMNS.map((c) =>
    c.key === 'person'
      ? { ...c, renderCell: (row: TableRow) => <Link href={personHref(row.person)}>{row.person}</Link> }
      : c.key === 'decision'
        ? { ...c, renderCell: (row: TableRow) => (row.href ? <Link href={row.href}>{row.decision}</Link> : row.decision) }
        : c,
  );
  return (
    <Section id="zmiany" title="Zmiany w składzie">
      <Text as="p" color="secondary">
        Powołania i odwołania z postanowień Prezydenta, od najnowszych. „Koniec urzędu (nowy rząd)”: powołanie nowego Prezesa
        Rady Ministrów kończy urzędy całego dotychczasowego składu. Dzień odwołania to dzień, w którym urząd sprawuje już&nbsp;następca.
      </Text>
      <Table label="Zmiany w składzie Rady Ministrów" rows={changeRows(roles)} columns={columns} pageSize={CHANGES_PAGE_SIZE} />
    </Section>
  );
}
