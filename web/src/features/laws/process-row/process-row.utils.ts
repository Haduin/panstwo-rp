import type { LawLabelDto, ProcessSummary, ProjectStatusDto } from '../../../api/generated';
import { formatDate } from '../laws.utils';

// postęp Sejm → Senat → Prezydent; ✓ za nami, ● teraz, ○ przed nami, ■ zatrzymany
export type Step = 'done' | 'current' | 'next' | 'stopped';
export const STEPS: Record<ProjectStatusDto, [Step, Step, Step]> = {
  in_sejm: ['current', 'next', 'next'],
  in_senate: ['done', 'current', 'next'],
  awaiting_president: ['done', 'done', 'next'],
  with_president: ['done', 'done', 'current'],
  vetoed: ['done', 'done', 'stopped'],
  referred_to_tribunal: ['done', 'done', 'stopped'],
  rejected: ['stopped', 'next', 'next'],
};
// znak przed tekstem, żeby etykieta nie zależała od koloru
export const LAW_LABEL: Record<LawLabelDto, string> = {
  in_force: '✓ obowiązuje',
  awaiting_entry_into_force: '◷ czeka na wejście w życie',
};

export const STEP_MARK: Record<Step, string> = { done: '✓', current: '●', next: '○', stopped: '■' };
export const STEP_NAMES = ['Sejm', 'Senat', 'Prezydent'];

export function dates(p: ProcessSummary): string {
  const parts =
    p.kind === 'law'
      ? [p.passedOn && `uchwalona ${formatDate(p.passedOn)}`, p.signedOn && `podpisana ${formatDate(p.signedOn)}`]
      : [p.receivedOn && `wpłynął ${formatDate(p.receivedOn)}`, p.passedOn && `uchwalony ${formatDate(p.passedOn)}`];
  return parts.filter(Boolean).join(' · ');
}
