import type { AnchorHTMLAttributes } from 'react';
import { Link as RouterLink, Outlet, useLocation } from '@tanstack/react-router';
import { Badge } from '@astryxdesign/core/Badge';
import { Layout } from '@astryxdesign/core/Layout';
import { Link, LinkProvider } from '@astryxdesign/core/Link';
import { Text } from '@astryxdesign/core/Text';
import { InternationalizationProvider } from '@astryxdesign/core/i18n';
import plPL from '@astryxdesign/core/locales/pl-PL.generated.js';
import { Theme } from '@astryxdesign/core/theme';
import { TopNav, TopNavHeading, TopNavItem } from '@astryxdesign/core/TopNav';
import { panstwoRpTheme } from './theme/panstwo-rp';
import './theme/panstwo-rp.css';
import './app.css';
import { POC_YEAR } from './pocYear';

// astryx renderuje linki przez ten komponent, więc nawigacja idzie przez TanStack Router bez przeładowania
export function AnchorThroughRouter({ href = '', ...props }: AnchorHTMLAttributes<HTMLAnchorElement>) {
  if (/^https?:/.test(href)) return <a href={href} {...props} />;
  // exact: inaczej „/” byłby aktywny na każdej stronie; zaznaczenie w menu ustawia isSelected
  return <RouterLink to={href} activeOptions={{ exact: true }} {...props} />;
}

function Logo() {
  return (
    <svg width="26" height="26" viewBox="0 0 26 26" aria-hidden="true">
      <rect x="1" y="1" width="24" height="24" fill="none" stroke="currentColor" strokeWidth="2" />
      <path d="M6 19h14M8 10v7M13 10v7M18 10v7M5 9l8-4 8 4" fill="none" stroke="currentColor" strokeWidth="2" />
    </svg>
  );
}

export function AppLayout() {
  const { pathname } = useLocation();
  const inLaws = pathname === '/' || pathname.startsWith('/ustawy');

  return (
    <Theme theme={panstwoRpTheme} mode="system">
      {/* polskie etykiety komponentów astryx (paginacja, podpowiedzi klawiatury) */}
      <InternationalizationProvider locale="pl-PL" messages={{ 'pl-PL': plPL }}>
        <LinkProvider component={AnchorThroughRouter}>
          <a className="skip-link" href="#tresc">
            Przejdź do treści
          </a>
          <Layout
            height="auto"
            header={
              <header>
                <TopNav label="Główna" heading={<TopNavHeading logo={<Logo />} heading="Państwo RP" headingHref="/" />}>
                  <TopNavItem label="Ustawy" href="/" isSelected={inLaws} />
                  <TopNavItem label={`Budżet ${POC_YEAR}`} href="/budzet" isSelected={pathname === '/budzet'} />
                </TopNav>
              </header>
            }
            content={
              <div className="page">
                <p className="poc-note">
                  <Badge variant="info" label="POC" />
                  <Text type="supporting" color="secondary">
                    Wersja próbna. Dane z API Sejmu i ELI, bez porady prawnej.
                  </Text>
                </p>
                <main id="tresc" tabIndex={-1}>
                  <Outlet />
                </main>
              </div>
            }
            footer={
              <footer className="page">
                <p className="page-footer">
                  <Text type="supporting" color="secondary">
                    Państwo RP: prawo i finanse państwa prostym językiem.{' '}
                    <Link href="/stan" type="inherit">
                      Stan usługi
                    </Link>
                  </Text>
                </p>
              </footer>
            }
          />
        </LinkProvider>
      </InternationalizationProvider>
    </Theme>
  );
}
