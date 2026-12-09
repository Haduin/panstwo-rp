import type { ReactNode } from 'react';

export interface PageIntroProps {
  title: string;
  /** jedno zdanie, o czym jest ekran */
  description: ReactNode;
}
