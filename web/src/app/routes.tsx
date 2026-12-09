import { createRootRoute, createRoute } from '@tanstack/react-router';
import { BudgetScreen } from '../features/budget/budget-screen/budget-screen';
import { HealthPage } from '../features/health/health-page/health-page';
import { DetailScreen } from '../features/laws/detail-screen/detail-screen';
import { SourcesPage } from '../features/sources/sources-page/sources-page';
import { ListScreen } from '../features/laws/list-screen/list-screen';
import { parseListSearch } from '../features/laws/list-screen/list-screen.utils';
import { POC_YEAR } from '../shared/poc-year';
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
const budgetRoute = createRoute({ getParentRoute: () => rootRoute, path: '/budzet', component: () => <BudgetScreen year={POC_YEAR} /> });
const sourcesRoute = createRoute({ getParentRoute: () => rootRoute, path: '/zrodla', component: SourcesPage });
const healthRoute = createRoute({ getParentRoute: () => rootRoute, path: '/stan', component: HealthPage });

export const routeTree = rootRoute.addChildren([listRoute, detailRoute, budgetRoute, sourcesRoute, healthRoute]);
