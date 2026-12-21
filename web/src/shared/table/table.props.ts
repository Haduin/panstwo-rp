import type { TableColumn } from '@astryxdesign/core/Table';

/** Wiersz tabeli: wartości już sformatowane do wyświetlenia, `id` jako klucz. */
export type TableRow = Record<string, string> & { id: string };

export interface TableProps {
  /** nazwa tabeli dla czytników ekranu (region i tabela) */
  label: string;
  rows: TableRow[];
  columns: TableColumn<TableRow>[];
  /** pierwsza kolumna (nazwa wiersza) zostaje na miejscu przy przewijaniu w bok */
  stickyFirstColumn?: boolean;
  /** ile wierszy na stronę; bez tego cała tabela naraz */
  pageSize?: number;
}
