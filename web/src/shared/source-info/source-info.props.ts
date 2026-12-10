import type { DatasetKey } from '../data-sources';

/** Link do zasobu źródła z parametrami tego, co ogląda użytkownik (rok, miesiąc, numer druku). */
export interface SourceLink {
  label: string;
  href: string;
}

export interface SourceInfoProps {
  dataset: DatasetKey;
  links: SourceLink[];
  /** czas pobrania rekordu (ISO 8601); bez niego pokazujemy ostatnie pobranie ze źródła */
  fetchedAt?: string;
  /** widoczny podpis przycisku, gdy w jednej sekcji są dwa źródła; domyślnie „Źródło danych” */
  trigger?: string;
}
