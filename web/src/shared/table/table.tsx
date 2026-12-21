import { Pagination } from '@astryxdesign/core/Pagination';
import { Table as AstryxTable } from '@astryxdesign/core/Table';
import { Text } from '@astryxdesign/core/Text';
import { useState } from 'react';
import { useTable } from './table.hook';
import type { TableProps } from './table.props';
import './table.css';

/** Tabela danych w stylu propozycji A: gęsta, z liniami między wierszami, przewijana w bok z podpowiedzią. */
export function Table({ label, rows, columns, stickyFirstColumn = false, pageSize }: TableProps) {
  const { ref, overflows } = useTable();
  const [page, setPage] = useState(1);
  const paged = pageSize !== undefined && rows.length > pageSize;
  // po zawężeniu wierszy (filtry) strona mogła wypaść poza zakres
  const current = paged ? Math.min(page, Math.ceil(rows.length / pageSize)) : 1;
  const shown = paged ? rows.slice((current - 1) * pageSize, current * pageSize) : rows;
  return (
    <>
      {overflows && (
        <Text as="p" type="supporting" className="table-hint">
          Tabela jest szersza niż ekran: przewiń ją w bok →
        </Text>
      )}
      {/* astryx przewija tabelę we własnym obszarze z tabIndex i etykietą, więc tu tylko punkt pomiaru */}
      <div ref={ref} className={stickyFirstColumn ? 'table-frame table-frame--sticky' : 'table-frame'}>
        <AstryxTable aria-label={label} data={shown} columns={columns} idKey="id" density="compact" dividers="rows" />
      </div>
      {paged && (
        <Pagination page={current} totalItems={rows.length} pageSize={pageSize} label={`Strony: ${label}`} onChange={setPage} />
      )}
    </>
  );
}
