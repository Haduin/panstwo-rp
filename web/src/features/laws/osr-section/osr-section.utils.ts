import type { OsrStatusDto } from '../../../api/generated';
import { TERM } from '../laws.utils';

export const OSR_MISSING: Record<Exclude<OsrStatusDto, 'available'>, string> = {
  not_government:
    'To projekt nierządowy. Ocenę skutków regulacji z tabelą wpływu na finanse publiczne dołącza do projektu tylko rząd.',
  no_osr:
    'W druku nie znaleźliśmy oceny skutków regulacji z punktem „Wpływ na sektor finansów publicznych” albo PDF druku nie został jeszcze pobrany.',
  no_table: 'Ocena skutków regulacji opisuje wpływ na finanse publiczne słowami, bez tabeli kwot. Treść jest poniżej.',
};

export const printPdfUrl = (number: string) => `https://api.sejm.gov.pl/sejm/term${TERM}/prints/${number}/${number}.pdf`;
