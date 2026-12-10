import { Text } from '@astryxdesign/core/Text';
import { SourceInfo } from '../../../shared/source-info/source-info';
import { isEmpty } from '../../../shared/type-guards/type-guards';
import { representativesText, sourceLinks } from './government-representatives.utils';
import type { GovernmentRepresentativesProps } from './government-representatives.props';
import './government-representatives.css';

/** Kto przedstawia w Sejmie stanowisko Rządu przy projekcie rządowym: urząd z pisma przewodniego i osoba w dniu wpłynięcia projektu. */
export function GovernmentRepresentatives({ representatives, printNumber }: GovernmentRepresentativesProps) {
  if (isEmpty(representatives)) return null;
  return (
    <div className="government-representatives">
      <Text as="p">{representativesText(representatives)}.</Text>
      <SourceInfo dataset="government" links={sourceLinks(representatives, printNumber)} />
    </div>
  );
}
