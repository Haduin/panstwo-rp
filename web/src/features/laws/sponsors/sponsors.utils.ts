import type { SponsorDto } from '../../../api/generated';
import { TERM } from '../laws.utils';

// druk z autopoprawką ma PDF pod inną nazwą niż {nr}.pdf, więc odnośnik do druku z listą załączników
export const printApiUrl = (number: string) => `https://api.sejm.gov.pl/sejm/term${TERM}/prints/${number}`;

/** „Projekt podpisało 20 posłów”; przy jednym podpisie forma pojedyncza. */
export const signedText = (count: number) => (count === 1 ? 'Projekt podpisał 1 poseł' : `Projekt podpisało ${count} posłów`);

export const representatives = (sponsors: SponsorDto[]) => sponsors.filter((s) => s.representative).map((s) => s.name);
