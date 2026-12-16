import type { MinisterRoleDto } from '../../../api/generated';

export interface CabinetOnDayProps {
  roles: MinisterRoleDto[];
  /** pokazywany dzień (ISO), już w granicach [firstDay]..[lastDay] */
  day: string;
  /** pierwszy dzień z pełnym składem w danych; bez niego wybór daty bez dolnej granicy */
  firstDay?: string;
  /** dziś (ISO) */
  lastDay: string;
  /** wybór dnia; `undefined` po wyczyszczeniu pola wraca do dziś */
  onDayChange: (day: string | undefined) => void;
}
