import { Collapsible } from '@astryxdesign/core/Collapsible';
import { Text } from '@astryxdesign/core/Text';
import { SourceInfo } from '../../../shared/source-info/source-info';
import { isEmpty, isNotEmpty } from '../../../shared/type-guards/type-guards';
import { printApiUrl, representatives, signedText } from './sponsors.utils';
import type { SponsorsProps } from './sponsors.props';
import './sponsors.css';

/** Wnioskodawcy projektu poselskiego: liczba podpisów, przedstawiciel i rozwijana lista podpisanych. */
export function Sponsors({ sponsors, printNumber }: SponsorsProps) {
  if (isEmpty(sponsors)) return null;
  const reps = representatives(sponsors);
  return (
    <div className="sponsors">
      <Text as="p">
        {signedText(sponsors.length)}.
        {isNotEmpty(reps) && ` Wnioskodawców reprezentuje: ${reps.join(', ')}.`}
      </Text>
      <Collapsible trigger="Lista podpisanych" defaultIsOpen={false}>
        <ul className="sponsors-list">
          {sponsors.map((s) => (
            <li key={s.name}>{s.name}</li>
          ))}
        </ul>
      </Collapsible>
      <SourceInfo dataset="sponsors" links={[{ label: `API Sejmu, druk ${printNumber} i jego PDF`, href: printApiUrl(printNumber) }]} />
    </div>
  );
}
