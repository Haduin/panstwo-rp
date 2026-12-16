import type { MinisterRoleDto } from '../../api/generated';
import type { SourceLink } from '../../shared/source-info/source-info.props';
import { decisionLabel } from '../laws/government-representatives/government-representatives.utils';

export { formatDate } from '../laws/laws.utils';

export const PRIME_MINISTER = 'Prezes Rady Ministrów';
const DEPUTY_PRIME_MINISTER = 'Wiceprezes Rady Ministrów';

/** kolejność w składzie rządu: premier, wicepremierzy, ministrowie */
export const rank = (office: string) => (office === PRIME_MINISTER ? 0 : office === DEPUTY_PRIME_MINISTER ? 1 : 2);

/** Urzędy w kolejności składu rządu, potem alfabetycznie. */
export const byOffice = (a: string, b: string) => rank(a) - rank(b) || a.localeCompare(b, 'pl');

/** Adres strony z urzędami osoby w Radzie Ministrów. */
// shortcut: osoba po imieniu i nazwisku, więc dwie osoby o tym samym nazwisku się zleją; przejść na klucz osoby z #66
export const personHref = (person: string) => `/rzad?person=${encodeURIComponent(person)}`;

export const decisionHref = (eli: string) => `https://api.sejm.gov.pl/eli/acts/${eli}/text.pdf`;

/** Postanowienia Prezydenta z listy ELI, każde raz, od najnowszego (w roku według pozycji). */
export const decisionLinks = (elis: string[]): SourceLink[] =>
  [...new Set(elis)]
    .sort((a, b) => b.localeCompare(a, 'pl', { numeric: true }))
    .map((eli) => ({ label: `Postanowienie Prezydenta, ${decisionLabel(eli)}`, href: decisionHref(eli) }));

/** Postanowienia o powołaniu premiera, czyli nowego rządu: zamykają wszystkie dotychczasowe urzędy. */
export const newGovernmentDecisions = (roles: MinisterRoleDto[]) =>
  new Set(roles.flatMap((r) => (r.office === PRIME_MINISTER && r.startedOn ? [r.source] : [])));

/** Dni powołania premiera, czyli nowego rządu: kończą się wtedy wszystkie dotychczasowe urzędy. */
export const newGovernmentDays = (roles: MinisterRoleDto[]) =>
  new Set(roles.flatMap((r) => (r.office === PRIME_MINISTER && r.startedOn ? [r.startedOn] : [])));
