import type { ChartLegendProps } from './chart-legend.props';
import './chart-legend.css';

/** Legenda wykresu: znacznik (kształt, nie sam kolor) i opis serii. */
export function ChartLegend({ items }: ChartLegendProps) {
  return (
    <ul className="chart-legend" aria-label="Legenda">
      {items.map(({ marker, label }) => (
        <li key={label}>
          {marker}
          {label}
        </li>
      ))}
    </ul>
  );
}
