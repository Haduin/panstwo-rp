import { Link } from '@astryxdesign/core/Link';
import { Text } from '@astryxdesign/core/Text';
import { Fragment } from 'react';
import { SourceInfo } from '../../../shared/source-info/source-info';
import { isEmpty, isNotNil } from '../../../shared/type-guards/type-guards';
import { personHref } from '../../government/government.utils';
import { representativesVerb, sourceLinks } from './government-representatives.utils';
import type { GovernmentRepresentativesProps } from './government-representatives.props';
import './government-representatives.css';

/**
 * Kto przedstawia w Sejmie stanowisko Rządu przy projekcie rządowym: urząd z pisma przewodniego i osoba w dniu wpłynięcia projektu.
 * Osoba prowadzi do jej urzędów w widoku Rady Ministrów.
 */
export function GovernmentRepresentatives({ representatives, printNumber }: GovernmentRepresentativesProps) {
  if (isEmpty(representatives)) return null;
  return (
    <div className="government-representatives">
      <Text as="p">
        Stanowisko Rządu {representativesVerb(representatives)}{' '}
        {representatives.map((r, i) => (
          <Fragment key={r.office}>
            {i > 0 && ' oraz '}
            {r.office}
            {isNotNil(r.person) && (
              <>
                {' ('}
                <Link href={personHref(r.person)}>{r.person}</Link>)
              </>
            )}
          </Fragment>
        ))}
        .
      </Text>
      <SourceInfo dataset="government" links={sourceLinks(representatives, printNumber)} />
    </div>
  );
}
