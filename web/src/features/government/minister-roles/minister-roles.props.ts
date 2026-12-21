import type { MinisterRoleDto } from '../../../api/generated';

export interface MinisterRolesProps {
  person: string;
  /** urzędy tej osoby; pusta lista, gdy w danych jej nie ma */
  roles: MinisterRoleDto[];
}
