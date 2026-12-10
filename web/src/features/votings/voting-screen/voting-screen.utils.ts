import { instanceOfVoteDto, type VoteDto, type VotingKeyDto } from '../../../api/generated';
import { isNil } from '../../../shared/type-guards/type-guards';

// filtry listy imiennej w adresie; puste nie trafiają do adresu
export type VotingSearch = { club?: string; vote?: VoteDto; name?: string };

const text = (value: unknown) => (isNil(value) ? '' : String(value).trim()) || undefined;

export function parseVotingSearch(raw: Record<string, unknown>): VotingSearch {
  return { club: text(raw.club), vote: instanceOfVoteDto(raw.vote) ? (raw.vote as VoteDto) : undefined, name: text(raw.name) };
}

/** Numery z adresu; niepoprawne dają 0, czyli głosowanie, którego nie ma (404). */
export function votingKey(sitting: string, number: string): VotingKeyDto {
  const n = (v: string) => (/^\d+$/.test(v) ? Number(v) : 0);
  return { sitting: n(sitting), number: n(number) };
}
