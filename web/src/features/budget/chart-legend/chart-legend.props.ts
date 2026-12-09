import type { ReactNode } from 'react';

export interface ChartLegendProps {
  /** znacznik serii (kształt, nie sam kolor) i jej opis; opis jest też kluczem */
  items: { marker: ReactNode; label: string }[];
}
