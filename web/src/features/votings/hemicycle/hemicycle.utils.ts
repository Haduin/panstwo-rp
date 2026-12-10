import type { ClubResultDto, MpVoteDto, VoteDto } from '../../../api/generated';
import { NO_CLUB } from '../../../shared/voting/voting.utils';

export interface Seat {
  x: number;
  y: number;
  club: string;
  vote: VoteDto;
}

/** Klub na sali: kąt środka i granicy z następnym klubem (radiany, π = lewa krawędź). */
export interface ClubArc {
  club: string;
  middle: number;
  end: number;
}

export interface HemicycleLayout {
  seats: Seat[];
  clubs: ClubArc[];
  /** promień znacznika w jednostkach układu (promień zewnętrzny = 1) */
  seatRadius: number;
}

const INNER = 0.4;
// w klubie: oddane głosy od „za”, nieobecni na końcu
const VOTE_ORDER: VoteDto[] = ['yes', 'on_list', 'no', 'abstain', 'other', 'absent'];

/**
 * Umowny układ sali: miejsca w rzędach półkola (liczba miejsc w rzędzie proporcjonalna do jego promienia),
 * rozdane od lewej klubami w kolejności `clubs` (od najliczniejszego). API Sejmu nie podaje miejsc na sali.
 */
export function hemicycle(clubs: ClubResultDto[], votes: MpVoteDto[]): HemicycleLayout {
  const total = votes.length;
  const rows = Math.max(3, Math.round(Math.sqrt(total / 6)));
  const radii = Array.from({ length: rows }, (_, i) => INNER + ((1 - INNER) * i) / (rows - 1));
  const radiusSum = radii.reduce((a, b) => a + b, 0);
  const perRow = radii.map((r) => Math.floor((total * r) / radiusSum));
  // reszta z zaokrągleń do zewnętrznych rzędów, gdzie jest najwięcej miejsca
  for (let i = rows - 1, left = total - perRow.reduce((a, b) => a + b, 0); left > 0; i = (i - 1 + rows) % rows, left--) {
    perRow[i] += 1;
  }

  const places = radii
    .flatMap((r, row) =>
      Array.from({ length: perRow[row] }, (_, j) => ({ r, angle: perRow[row] === 1 ? Math.PI / 2 : Math.PI * (1 - j / (perRow[row] - 1)) })),
    )
    .sort((a, b) => b.angle - a.angle || a.r - b.r);

  const rank = (v: VoteDto) => VOTE_ORDER.indexOf(v);
  const ordered = clubs.flatMap((c) => {
    const club = c.club ?? NO_CLUB;
    return votes
      .filter((v) => (v.club ?? NO_CLUB) === club)
      .sort((a, b) => rank(a.vote) - rank(b.vote))
      .map((v) => ({ club, vote: v.vote }));
  });

  const rowGap = (1 - INNER) / (rows - 1);
  const arcGap = Math.min(...radii.map((r, i) => (perRow[i] > 1 ? (Math.PI * r) / (perRow[i] - 1) : Infinity)));
  const arcs: ClubArc[] = [];
  ordered.forEach((s, i) => {
    const last = arcs.at(-1);
    if (last?.club !== s.club) arcs.push({ club: s.club, middle: places[i].angle, end: places[i].angle });
    const arc = arcs.at(-1)!;
    // granica w połowie między ostatnim miejscem klubu a pierwszym następnego
    arc.end = i + 1 < places.length ? (places[i].angle + places[i + 1].angle) / 2 : 0;
  });
  arcs.forEach((a, i) => (a.middle = ((i === 0 ? Math.PI : arcs[i - 1].end) + a.end) / 2));

  return {
    clubs: arcs,
    seats: ordered.map((s, i) => ({ ...s, x: places[i].r * Math.cos(places[i].angle), y: -places[i].r * Math.sin(places[i].angle) })),
    seatRadius: (Math.min(rowGap, arcGap) / 2) * 0.85,
  };
}
