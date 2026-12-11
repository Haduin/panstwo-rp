import { Outlet } from '@tanstack/react-router';
import { Badge } from '@astryxdesign/core/Badge';
import { Layout } from '@astryxdesign/core/Layout';
import { Link, LinkProvider } from '@astryxdesign/core/Link';
import { Text } from '@astryxdesign/core/Text';
import { InternationalizationProvider } from '@astryxdesign/core/i18n';
import plPL from '@astryxdesign/core/locales/pl-PL.generated.js';
import { Theme } from '@astryxdesign/core/theme';
import { TopNav, TopNavHeading, TopNavItem } from '@astryxdesign/core/TopNav';
import { AnchorThroughRouter } from '../../shared/anchor-through-router/anchor-through-router';
import { POC_YEAR } from '../../shared/poc-year';
import { panstwoRpTheme } from '../../theme/panstwo-rp';
import '../../theme/panstwo-rp.css';
import '../app.css';
import './app-layout.css';
import { Logo } from '../logo/logo';
import { ThemeToggle } from '../theme-toggle/theme-toggle';
import { useAppLayout } from './app-layout.hook';

export function AppLayout() {
  const { pathname, inLaws, inVotings, themeMode, isDark, setDark } = useAppLayout();

  return (
    <Theme theme={panstwoRpTheme} mode={themeMode}>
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
                <TopNav
                  label="Główna"
                  heading={<TopNavHeading logo={<Logo />} heading="Państwo RP" headingHref="/" />}
                  endContent={<ThemeToggle isDark={isDark} onChange={setDark} />}
                >
                  <TopNavItem label="Ustawy" href="/" isSelected={inLaws} />
                  <TopNavItem label="Głosowania" href="/glosowania" isSelected={inVotings} />
                  <TopNavItem label={`Budżet ${POC_YEAR}`} href="/budzet" isSelected={pathname === '/budzet'} />
                  <TopNavItem label="Rada Ministrów" href="/rzad" isSelected={pathname === '/rzad'} />
                  <TopNavItem label="Skąd dane" href="/zrodla" isSelected={pathname === '/zrodla'} />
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
