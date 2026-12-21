import { Link as RouterLink } from '@tanstack/react-router';
import type { AnchorThroughRouterProps } from './anchor-through-router.props';

// astryx renderuje linki przez ten komponent, więc nawigacja idzie przez TanStack Router bez przeładowania
export function AnchorThroughRouter({ href = '', ...props }: AnchorThroughRouterProps) {
  // link zewnętrzny i kotwica na tej samej stronie bez routera
  if (/^(https?:|#)/.test(href)) return <a href={href} {...props} />;
  // parametry z adresu („/rzad?person=…”) router przyjmuje osobno jako search; astryx podaje też własne `to` z całym adresem, więc nasze idzie po nim
  const [to, query] = href.split('?');
  const search = query ? Object.fromEntries(new URLSearchParams(query)) : undefined;
  // exact: inaczej „/” byłby aktywny na każdej stronie; zaznaczenie w menu ustawia isSelected
  return <RouterLink activeOptions={{ exact: true }} {...props} to={to} search={search} />;
}
