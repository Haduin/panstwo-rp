import type { VotingKindDto, VotingMajorityDto } from '../../api/generated';

export const KIND_LABEL: Record<VotingKindDto, string> = {
  electronic: 'elektroniczne',
  traditional: 'tradycyjne (kartkami)',
  on_list: 'na liście (wybór spośród kandydatów)',
  other: 'inne',
};

// shortcut: nazwy „statutory” i „absolute_statutory” odczytane z nazw pól API Sejmu, bez opisu w dokumentacji; sprawdzić z regulaminem Sejmu
export const MAJORITY_LABEL: Record<VotingMajorityDto, string> = {
  simple: 'zwykła większość głosów',
  absolute: 'bezwzględna większość głosów',
  statutory: 'większość ustawowej liczby posłów',
  absolute_statutory: 'bezwzględna większość ustawowej liczby posłów',
  three_fifths: '3/5 głosów',
  other: 'inna',
};

const DATE_TIME = new Intl.DateTimeFormat('pl-PL', {
  day: '2-digit',
  month: '2-digit',
  year: 'numeric',
  hour: '2-digit',
  minute: '2-digit',
  timeZone: 'Europe/Warsaw',
});
const TIME = new Intl.DateTimeFormat('pl-PL', { hour: '2-digit', minute: '2-digit', timeZone: 'Europe/Warsaw' });
const DATE = new Intl.DateTimeFormat('pl-PL', { day: '2-digit', month: '2-digit', year: 'numeric', timeZone: 'Europe/Warsaw' });

/** Czas głosowania z API (UTC) w czasie polskim: „22.10.2026, 17:55”. */
export const formatDateTime = (iso: string) => DATE_TIME.format(new Date(iso));
export const formatTime = (iso: string) => TIME.format(new Date(iso));
export const formatDay = (iso: string) => DATE.format(new Date(iso));

/** Temat z API („głosowanie nad całością projektu.”) jako nagłówek: wielka litera, bez kropki; bez tematu tytuł punktu. */
export function votingHeading({ topic, title }: { topic?: string | null; title: string }) {
  const text = topic?.trim().replace(/\.$/, '') || title;
  return text.charAt(0).toUpperCase() + text.slice(1);
}
