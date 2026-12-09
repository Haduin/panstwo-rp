import { formatDate, STATUS_LABEL } from '../laws.utils';
import type { StatusBadgeProps } from './status-badge.props';
import './status-badge.css';

export function StatusBadge({ detail }: StatusBadgeProps) {
  const { process, lawLabel, publication } = detail;
  if (lawLabel === 'awaiting_entry_into_force' && publication?.entryIntoForce) {
    return <p className="status-badge">◷ Czeka na wejście w życie: od {formatDate(publication.entryIntoForce)}</p>;
  }
  if (lawLabel === 'in_force') {
    return (
      <p className="status-badge">
        ✓ Obowiązuje{publication?.entryIntoForce ? ` od ${formatDate(publication.entryIntoForce)}` : ''}
      </p>
    );
  }
  if (process.status) return <p className="status-badge">● Status: {STATUS_LABEL[process.status]}</p>;
  return <p className="status-badge">✓ Podpisana, czeka na ogłoszenie w Dzienniku Ustaw</p>;
}
