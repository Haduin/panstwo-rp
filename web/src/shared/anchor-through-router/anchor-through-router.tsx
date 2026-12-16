import { Link as RouterLink } from '@tanstack/react-router';
import type { AnchorThroughRouterProps } from './anchor-through-router.props';

// astryx renderuje linki przez ten komponent, więc nawigacja idzie przez TanStack Router bez przeładowania
export function AnchorThroughRouter({ href = '', ...props }: AnchorThroughRouterProps) {
  // link zewnętrzny i kotwica na tej samej stronie bez routera
  if (/^(https?:|#)/.test(href)) return <a href={href} {...props} />;
  // exact: inaczej „/” byłby aktywny na każdej stronie; zaznaczenie w menu ustawia isSelected
  return <RouterLink to={href} activeOptions={{ exact: true }} {...props} />;
}
