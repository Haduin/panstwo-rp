import type { GovernmentRepresentativeDto } from '../../../api/generated';
import type { SourceLink } from '../../../shared/source-info/source-info.props';
import { isNotNil } from '../../../shared/type-guards/type-guards';
import { printApiUrl } from '../sponsors/sponsors.utils';

/** „Stanowisko Rządu przedstawia Minister Finansów i Gospodarki (Andrzej Domański)”; osoba tylko, gdy ustaliliśmy ją ze składu rządu. */
export function representativesText(representatives: GovernmentRepresentativeDto[]): string {
  const names = representatives.map((r) => (isNotNil(r.person) ? `${r.office} (${r.person})` : r.office));
  const verb = representatives.length === 1 ? 'przedstawia' : 'przedstawiają';
  return `Stanowisko Rządu ${verb} ${names.join(' oraz ')}`;
}

/** „MP/2025/690” → „M.P. 2025 poz. 690” */
export const decisionLabel = (eli: string) => {
  const [, year, position] = eli.split('/');
  return `M.P. ${year} poz. ${position}`;
};

export function sourceLinks(representatives: GovernmentRepresentativeDto[], printNumber: string): SourceLink[] {
  const decisions = [...new Set(representatives.map((r) => r.appointedBy).filter(isNotNil))];
  return [
    { label: `API Sejmu, druk ${printNumber} i jego PDF`, href: printApiUrl(printNumber) },
    ...decisions.map((eli) => ({ label: `Postanowienie o powołaniu, ${decisionLabel(eli)}`, href: `https://api.sejm.gov.pl/eli/acts/${eli}/text.pdf` })),
  ];
}
