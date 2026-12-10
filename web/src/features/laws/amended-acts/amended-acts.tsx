import { Text } from '@astryxdesign/core/Text';
import { ActLink } from '../act-link/act-link';
import { formatDate } from '../laws.utils';
import { isEmpty } from '../../../shared/type-guards/type-guards';
import { count } from '../../../shared/count';
import type { AmendedActsProps } from './amended-acts.props';
import './amended-acts.css';

export function AmendedActs({ detail }: AmendedActsProps) {
  if (isEmpty(detail.amendedActs)) {
    return <Text as="p">ELI nie podaje aktów zmienianych przez tę ustawę.</Text>;
  }
  const widest = Math.max(1, ...detail.amendedActs.map((a) => a.act.executiveActs));
  return (
    <ul className="acts">
      {detail.amendedActs.map(({ act, entryIntoForce }) => (
        <li key={act.eli} className="act">
          <span className="act-title">
            <ActLink act={act} />
          </span>
          {entryIntoForce && (
            <span>
              Zmiana wchodzi w życie <strong>{formatDate(entryIntoForce)}</strong>
            </span>
          )}
          <span className="act-reach">
            <span className="reach-bar" aria-hidden="true">
              <span style={{ width: `${(act.executiveActs / widest) * 100}%` }} />
            </span>
            {count(act.executiveActs, { one: 'akt wykonawczy', few: 'akty wykonawcze', many: 'aktów wykonawczych' })} ·{' '}
            {count(act.tribunalRulings, { one: 'orzeczenie TK', few: 'orzeczenia TK', many: 'orzeczeń TK' })}
          </span>
        </li>
      ))}
    </ul>
  );
}
