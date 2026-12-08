import { useEffect, useRef, useState } from 'react';

/** Czy tabela jest szersza niż jej obszar; sprawdzane przy każdej zmianie rozmiaru (także po rozwinięciu). */
export function useTable() {
  const ref = useRef<HTMLDivElement>(null);
  const [overflows, setOverflows] = useState(false);
  useEffect(() => {
    // astryx Table przewija się we własnym elemencie; tabela HTML (osr-table) w elemencie z ref
    const el = ref.current?.querySelector<HTMLElement>('.astryx-table-scroll-wrapper') ?? ref.current;
    const check = () => setOverflows(!!el && el.scrollWidth > el.clientWidth + 1);
    check();
    // jsdom w testach nie ma ResizeObserver; wtedy wystarcza zmiana rozmiaru okna
    if (el && typeof ResizeObserver !== 'undefined') {
      const observer = new ResizeObserver(check);
      observer.observe(el);
      return () => observer.disconnect();
    }
    window.addEventListener('resize', check);
    return () => window.removeEventListener('resize', check);
  }, []);
  return { ref, overflows };
}
