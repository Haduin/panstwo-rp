import type { ReactNode } from 'react';

/** Warstwa treści z propozycji A: ramka i etykieta odróżniają ją od faktów. */
export type SectionLayer = 'unconfirmed' | 'forecast' | 'ai';

export interface SectionProps {
  /** id sekcji, cel linku ze spisu treści; nagłówek dostaje `${id}-h` */
  id: string;
  title: ReactNode;
  children: ReactNode;
  layer?: SectionLayer;
  /** etykieta nad nagłówkiem, np. „PROGNOZA”; kolor według `layer` */
  tag?: ReactNode;
  /** nagłówek tylko dla czytników ekranu, np. gdy sekcja leży pod zakładkami z widoczną nazwą */
  isTitleHidden?: boolean;
  /** treść się wczytuje (aria-busy) */
  isBusy?: boolean;
  /** tylko do ułożenia sekcji w rodzicu, nie do zmiany jej wyglądu */
  className?: string;
}
