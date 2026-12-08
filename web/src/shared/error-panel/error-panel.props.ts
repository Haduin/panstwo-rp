import type { ReactNode } from 'react';

export interface ErrorPanelProps {
  title: string;
  /** 1, gdy błąd zastępuje cały ekran; 2, gdy tylko jego część */
  headingLevel: 1 | 2;
  /** opis: co się stało i co zrobić */
  children: ReactNode;
  /** przycisk „Spróbuj ponownie” albo link powrotu */
  action?: ReactNode;
  /** tylko do ułożenia w rodzicu */
  className?: string;
}
