import type { ISODateString } from '@astryxdesign/core/Calendar';
import { DateInput } from '@astryxdesign/core/DateInput';
import { Link } from '@astryxdesign/core/Link';
import { Text } from '@astryxdesign/core/Text';
import { count } from '../../../shared/count';
import { Section } from '../../../shared/section/section';
import { SourceInfo } from '../../../shared/source-info/source-info';
import { Table } from '../../../shared/table/table';
import type { TableRow } from '../../../shared/table/table.props';
import { decisionLinks, formatDate, personHref } from '../government.utils';
import { CABINET_COLUMNS, cabinetRows, cabinetSources } from './cabinet-on-day.utils';
import type { CabinetOnDayProps } from './cabinet-on-day.props';
import './cabinet-on-day.css';

/** Skład Rady Ministrów w wybranym dniu: osoba w jednym wierszu ze wszystkimi urzędami i dniem powołania na każdy. */
export function CabinetOnDay({ roles, day, firstDay, lastDay, onDayChange }: CabinetOnDayProps) {
  const rows = cabinetRows(roles, day);
  const columns = CABINET_COLUMNS.map((c) =>
    c.key === 'person'
      ? { ...c, renderCell: (row: TableRow) => <Link href={personHref(row.person)}>{row.person}</Link> }
      : {
          ...c,
          renderCell: (row: TableRow) => {
            const since = row.since.split('\n');
            return (
              <ul className="cabinet-offices">
                {row.offices.split('\n').map((office, i) => (
                  <li key={office}>
                    {office}{' '}
                    <Text type="supporting" color="secondary">
                      od {since[i]}
                    </Text>
                  </li>
                ))}
              </ul>
            );
          },
        },
  );
  return (
    <Section id="sklad" title={day === lastDay ? 'Skład dziś' : `Skład w dniu ${formatDate(day)}`}>
      <div className="cabinet-day">
        <DateInput
          label="Dzień"
          description={firstDay ? `Od ${formatDate(firstDay)} (powołanie premiera w pierwszym pobranym postanowieniu) do dziś.` : undefined}
          // dni z API i z adresu mają już format RRRR-MM-DD
          value={day as ISODateString}
          min={firstDay as ISODateString | undefined}
          max={lastDay as ISODateString}
          onChange={onDayChange}
        />
      </div>
      <Text as="p" color="secondary">
        {count(rows.length, { one: 'osoba', few: 'osoby', many: 'osób' })}. Wicepremier zwykle kieruje też ministerstwem, więc przy jednej osobie bywa kilka urzędów.
      </Text>
      <Table label={`Skład Rady Ministrów w dniu ${formatDate(day)}`} rows={rows} columns={columns} />
      <SourceInfo dataset="government" links={decisionLinks(cabinetSources(roles, day))} />
    </Section>
  );
}
