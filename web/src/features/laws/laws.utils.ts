import type { ProjectStatusDto, ProposerDto } from '../../api/generated';

// shortcut: adres rekordu nie ma kadencji, a lista pokazuje tylko 10. kadencję; dodać kadencję do trasy, gdy dojdą wcześniejsze
export const TERM = 10;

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
