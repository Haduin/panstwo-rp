import type { SponsorDto } from '../../../api/generated';

/** „Projekt podpisało 20 posłów”; przy jednym podpisie forma pojedyncza. */
export const signedText = (count: number) => (count === 1 ? 'Projekt podpisał 1 poseł' : `Projekt podpisało ${count} posłów`);

export const representatives = (sponsors: SponsorDto[]) => sponsors.filter((s) => s.representative).map((s) => s.name);
