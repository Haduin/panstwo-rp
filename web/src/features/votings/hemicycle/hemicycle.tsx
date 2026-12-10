import { useId } from 'react';
import { Text } from '@astryxdesign/core/Text';
import { NO_CLUB, VOTE_LABEL } from '../../../shared/voting/voting.utils';
import { hemicycle } from './hemicycle.utils';
import type { HemicycleProps } from './hemicycle.props';
import './hemicycle.css';

const LEGEND = ['yes', 'no', 'abstain', 'absent'] as const;

/** Półkole sali: umowne miejsca posłów pogrupowane klubami, znacznik według głosu (wzór, nie tylko kolor). */
export function Hemicycle({ voting }: HemicycleProps) {
  // identyfikator Reacta ma znaki spoza nazw w url(#…), a wzór kreskowania wskazuje się po id
  const id = useId().replace(/[^\w-]/g, '');
  const { seats, seatRadius, clubs } = hemicycle(voting.clubs, voting.votes);
  const hatch = `${id}-hatch`;

  return (
    <figure className="hemicycle" aria-labelledby={`${id}-caption`}>
      <svg viewBox="-1.25 -1.2 2.5 1.25" role="img" aria-labelledby={`${id}-caption`}>
        <defs>
          <pattern id={hatch} width="0.012" height="0.012" patternUnits="userSpaceOnUse" patternTransform="rotate(45)">
            <rect className="hemicycle-hatch-bg" width="0.012" height="0.012" />
            <rect className="hemicycle-hatch" width="0.006" height="0.012" />
          </pattern>
          {/* ten sam wzór w skali znacznika legendy */}
          <pattern id={`${hatch}-key`} width="0.5" height="0.5" patternUnits="userSpaceOnUse" patternTransform="rotate(45)">
            <rect className="hemicycle-hatch-bg" width="0.5" height="0.5" />
            <rect className="hemicycle-hatch" width="0.25" height="0.5" />
          </pattern>
        </defs>
        {/* granice klubów jako kreski poza łukiem: miejsca sąsiednich rzędów nie leżą na jednym promieniu */}
        {clubs.slice(0, -1).map((c) => (
          <line
            key={c.club}
            className="hemicycle-border"
            x1={1.03 * Math.cos(c.end)}
            y1={-1.03 * Math.sin(c.end)}
            x2={1.08 * Math.cos(c.end)}
            y2={-1.08 * Math.sin(c.end)}
          />
        ))}
        {/* nazwy tylko dla klubów z miejscem na podpis; pełna lista pod rysunkiem */}
        {clubs
          .filter((c, i) => (i === 0 ? Math.PI : clubs[i - 1].end) - c.end > 0.2)
          .map((c) => (
            <text
              key={c.club}
              className="hemicycle-label"
              x={1.12 * Math.cos(c.middle)}
              y={-1.12 * Math.sin(c.middle)}
              textAnchor={Math.cos(c.middle) > 0.3 ? 'start' : Math.cos(c.middle) < -0.3 ? 'end' : 'middle'}
            >
              {c.club}
            </text>
          ))}
        {seats.map((s, i) => (
          <circle
            key={i}
            cx={s.x}
            cy={s.y}
            r={seatRadius}
            data-vote={s.vote}
            fill={s.vote === 'no' ? `url(#${hatch})` : undefined}
          />
        ))}
      </svg>
      <figcaption id={`${id}-caption`}>
        <Text as="p" type="supporting" color="secondary">
          Układ umowny: {seats.length} posłów pogrupowanych klubami od lewej, od najliczniejszego. API Sejmu nie podaje
          miejsc na sali. Liczby są w tabeli „Według klubów”.
        </Text>
      </figcaption>
      <ul className="hemicycle-legend" aria-label="Znaczniki">
        {LEGEND.map((vote) => (
          <li key={vote}>
            <svg viewBox="-1 -1 2 2" aria-hidden="true">
              <circle r="0.8" data-vote={vote} fill={vote === 'no' ? `url(#${hatch}-key)` : undefined} />
            </svg>
            {VOTE_LABEL[vote]}
          </li>
        ))}
      </ul>
      <ol className="hemicycle-clubs" aria-label="Kluby od lewej">
        {voting.clubs.map((c) => (
          <li key={c.club ?? NO_CLUB}>
            {c.club ?? NO_CLUB} <span>{c.yes + c.no + c.abstain + c.absent + c.onList}</span>
          </li>
        ))}
      </ol>
    </figure>
  );
}
