import { Text } from '@astryxdesign/core/Text';
import { VisuallyHidden } from '@astryxdesign/core/VisuallyHidden';
import { useTable } from '../../../shared/table/table.hook';
import { columns, formatAmount, yearRange } from './osr-table.utils';
import type { OsrTableProps } from './osr-table.props';
import './osr-table.css';

// shortcut: własna tabela HTML, bo shared/table (astryx Table) nie ma jeszcze wierszy-nagłówków sekcji i przyklejonej kolumny; przenieść, gdy Table je dostanie
export function OsrTable({ osr }: OsrTableProps) {
  const { ref, overflows } = useTable();
  return (
    <>
      {overflows && (
        <Text as="p" type="supporting" className="scroll-hint">
          Tabela jest szersza niż ekran: przewiń ją w bok →
        </Text>
      )}
      {/* przewijana tabela musi dać się przewinąć klawiaturą */}
      <div ref={ref} className="osr-scroll" tabIndex={overflows ? 0 : undefined} role="region" aria-label="Tabela OSR">
        <table className="osr-table">
          <caption>
            <VisuallyHidden>Skutki finansowe {yearRange(osr)}, mln zł</VisuallyHidden>
          </caption>
          <thead>
            <tr>
              <th scope="col">mln zł</th>
              {columns(osr).map((c) => (
                <th key={c} scope="col">
                  {c}
                </th>
              ))}
              <th scope="col" className="osr-total">
                Łącznie
              </th>
            </tr>
          </thead>
          <tbody>
            {osr.rows.map((row, i) => {
              const head = row.section !== osr.rows[i - 1]?.section;
              return (
                <tr key={i} data-head={head || undefined}>
                  <th scope="row">{head ? row.label : `w tym ${row.label}`}</th>
                  {row.amounts.map((a, j) => (
                    <td key={j}>{formatAmount(a)}</td>
                  ))}
                  <td className="osr-total">{formatAmount(row.total)}</td>
                </tr>
              );
            })}
          </tbody>
        </table>
      </div>
    </>
  );
}
