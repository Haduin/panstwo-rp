import type { YearPoint } from '../history-chart/history-chart.utils';

export interface YearBarsProps {
  /** lata od najstarszego; ostatni może być rokiem w toku (`partial`) */
  points: YearPoint[];
  /** opis wykresu dla czytników ekranu */
  title: string;
  /** podpis roku na osi, np. „2026 (do wrz)” dla roku w toku */
  tick: (year: number) => string;
  /** słupki z kwot w cenach stałych (`real`) zamiast nominalnych; rok bez nich nie ma słupka */
  real?: boolean;
}
