import { Collapsible } from '@astryxdesign/core/Collapsible';
import { Table } from '../../../shared/table/table';
import type { DataTableProps } from './data-table.props';
import './data-table.css';

/** Tabela danych pod wykresem, zwinięta domyślnie. */
export function DataTable(props: DataTableProps) {
  return (
    <Collapsible trigger="Pokaż dane w tabeli" defaultIsOpen={false} className="data-table">
      <Table {...props} />
    </Collapsible>
  );
}
