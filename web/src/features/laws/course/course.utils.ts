import type { ProcessDetail, StageDto, VotingDto } from '../../../api/generated';

export type CourseStep = {
  date?: string | null;
  name: string;
  group: string;
  note?: string;
  voting?: VotingDto;
  returned?: boolean;
  state: 'done' | 'current' | 'next';
};

const capitalize = (s?: string | null) => (s ? s[0].toUpperCase() + s.slice(1) : undefined);

const institution = (type?: string | null) =>
  /Senate/.test(type ?? '') ? 'Senat' : /President|Veto/.test(type ?? '') ? 'Prezydent' : 'Sejm';

const reportNote = (report: StageDto) =>
  `${report.name}: druk ${report.printNumber}` + (report.rapporteur ? `, sprawozdawca: ${report.rapporteur.name}` : '');

export const votingText = (v: VotingDto) => `za ${v.yes} · przeciw ${v.no} · wstrzymało się ${v.abstain}`;

/** Etapy z datą w kolejności z API Sejmu, po ogłoszeniu także Dziennik Ustaw; obecny etap to ostatni, który już nastąpił. */
export function courseSteps(detail: ProcessDetail): CourseStep[] {
  const dated = detail.stages.filter((s) => s.date);
  const steps: CourseStep[] = dated.map((stage, i) => {
    const report = stage.children.find((c) => c.type === 'CommitteeReport' && c.printNumber);
    return {
      date: stage.date,
      name: stage.name,
      group: institution(stage.type),
      note: capitalize(stage.decision) ?? (report ? reportNote(report) : undefined),
      voting: stage.children.find((c) => c.voting)?.voting,
      // Sejm odsyła projekt do komisji po II czytaniu („skierowano ponownie do komisji…”)
      returned: /ponownie/.test(dated[i - 1]?.decision ?? ''),
      state: 'done',
    };
  });
  const law = detail.publication;
  if (law?.promulgatedOn) {
    steps.push({ date: law.promulgatedOn, name: `Ogłoszono: ${law.publishedIn ?? law.eli}`, group: 'Dziennik Ustaw', state: 'done' });
  }
  if (law?.entryIntoForce) {
    const awaiting = detail.lawLabel === 'awaiting_entry_into_force';
    steps.push({ date: law.entryIntoForce, name: 'Wejście w życie', group: 'Dziennik Ustaw', state: awaiting ? 'next' : 'done' });
  }
  const current = steps.findLastIndex((s) => s.state === 'done');
  if (current >= 0) steps[current].state = 'current';
  return steps;
}
