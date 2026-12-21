import { createRootRoute, createRoute } from '@tanstack/react-router';
import { BudgetScreen } from '../features/budget/budget-screen/budget-screen';
import { HealthPage } from '../features/health/health-page/health-page';
import { GovernmentScreen } from '../features/government/government-screen/government-screen';
import { parseGovernmentSearch } from '../features/government/government-screen/government-screen.utils';
import { DetailScreen } from '../features/laws/detail-screen/detail-screen';
import { SourcesPage } from '../features/sources/sources-page/sources-page';
import { ListScreen } from '../features/laws/list-screen/list-screen';
import { parseListSearch } from '../features/laws/list-screen/list-screen.utils';
import { POC_YEAR } from '../shared/poc-year';
import { VotingListScreen } from '../features/votings/voting-list-screen/voting-list-screen';
import { parseVotingListSearch } from '../features/votings/voting-list-screen/voting-list-screen.utils';
import { VotingScreen } from '../features/votings/voting-screen/voting-screen';
import { parseVotingSearch } from '../features/votings/voting-screen/voting-screen.utils';
import { AppLayout } from './app-layout/app-layout';

const rootRoute = createRootRoute({ component: AppLayout });

const listRoute = createRoute({
  getParentRoute: () => rootRoute,
  path: '/',
  component: ListScreen,
  validateSearch: parseListSearch,
});
const detailRoute = createRoute({
  getParentRoute: () => rootRoute,
  path: '/ustawy/$printNumber',
  component: DetailScreen,
});
const votingsRoute = createRoute({
  getParentRoute: () => rootRoute,
  path: '/glosowania',
  component: VotingListScreen,
  validateSearch: parseVotingListSearch,
});
const votingRoute = createRoute({
  getParentRoute: () => rootRoute,
  path: '/glosowania/$sitting/$number',
  component: VotingScreen,
  validateSearch: parseVotingSearch,
});
const budgetRoute = createRoute({ getParentRoute: () => rootRoute, path: '/budzet', component: () => <BudgetScreen year={POC_YEAR} /> });
const governmentRoute = createRoute({
  getParentRoute: () => rootRoute,
  path: '/rzad',
  component: GovernmentScreen,
  validateSearch: parseGovernmentSearch,
});
const sourcesRoute = createRoute({ getParentRoute: () => rootRoute, path: '/zrodla', component: SourcesPage });
const healthRoute = createRoute({ getParentRoute: () => rootRoute, path: '/stan', component: HealthPage });

export const routeTree = rootRoute.addChildren([listRoute, detailRoute, votingsRoute, votingRoute, budgetRoute, governmentRoute, sourcesRoute, healthRoute]);
