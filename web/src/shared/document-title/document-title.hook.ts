import { useEffect } from 'react';

/** Tytuł karty przeglądarki dla ekranu: czytniki ekranu i historia odróżniają strony (WCAG 2.4.2). */
export function useDocumentTitle(title: string) {
  useEffect(() => {
    document.title = `${title} · Państwo RP`;
  }, [title]);
}
