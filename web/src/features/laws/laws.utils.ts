import type { ProjectStatusDto, ProposerDto } from '../../api/generated';

// kadencja jest wspólna z głosowaniami; tu, żeby komponenty ustaw brały ją z jednego miejsca swojej funkcji
export { TERM } from '../../shared/poc-term';

export const formatDate = (iso: string) => iso.split('-').reverse().join('.');

export const STATUS_LABEL: Record<ProjectStatusDto, string> = {
  in_sejm: 'w Sejmie',
  in_senate: 'w Senacie',
  awaiting_president: 'uchwalony, czeka na Prezydenta', // po Senacie, przed przekazaniem Prezydentowi
  with_president: 'u Prezydenta',
  vetoed: 'weto',
  referred_to_tribunal: 'skierowany do TK',
  rejected: 'odrzucony',
};

export const PROPOSER_LABEL: Record<ProposerDto, string> = {
  government: 'projekt rządowy',
  deputies: 'projekt poselski',
  senate: 'projekt senacki',
  president: 'projekt prezydencki',
  citizens: 'projekt obywatelski',
  committee: 'projekt komisyjny',
  other: 'inny wnioskodawca',
};
