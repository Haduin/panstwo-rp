import { TERM } from '../laws.utils';

export const fetchedAt = new Intl.DateTimeFormat('pl-PL', {
  timeZone: 'Europe/Warsaw',
  day: '2-digit',
  month: '2-digit',
  year: 'numeric',
  hour: '2-digit',
  minute: '2-digit',
});

export const sejmUrl = (number: string) => `https://www.sejm.gov.pl/Sejm${TERM}.nsf/PrzebiegProc.xsp?nr=${number}`;
export const processApiUrl = (number: string) => `https://api.sejm.gov.pl/sejm/term${TERM}/processes/${number}`;

/** Spis „Na tej stronie”: [id sekcji, etykieta]; ustawa ogłoszona ma zmieniane ustawy, projekt akty przywołane. */
export const toc = (published: boolean) => [
  ['przebieg', 'Przebieg prac'],
  ['glosowanie', 'Głosowanie'],
  published ? ['wplyw', 'Zmieniane ustawy'] : ['przywolane', 'Akty przywołane'],
  ['budzet', 'Wpływ na budżet'],
  ['ai', 'Analiza AI'],
];
