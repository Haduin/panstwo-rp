import { Skeleton } from '@astryxdesign/core/Skeleton';
import { Text } from '@astryxdesign/core/Text';
import './list-loading.css';

export function ListLoading() {
  return (
    <div className="list-state" role="status">
      <Text color="secondary">Wczytywanie listy…</Text>
      {[0, 1, 2].map((i) => (
        <div key={i} className="record-skeleton" aria-hidden="true">
          <Skeleton width="40%" height={16} index={i} />
          <Skeleton width="85%" height={24} index={i} />
          <Skeleton width="30%" height={16} index={i} />
        </div>
      ))}
    </div>
  );
}
