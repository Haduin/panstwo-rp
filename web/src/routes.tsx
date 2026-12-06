import { createRootRoute, createRoute } from '@tanstack/react-router';
import { AppLayout } from './AppLayout';
import { HealthPage } from './HealthPage';
import { BudgetScreen } from './screens/BudgetScreen';
import { DetailScreen } from './screens/DetailScreen';
import { ListScreen, parseListSearch } from './screens/ListScreen';
import { POC_YEAR } from './pocYear';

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
const healthRoute = createRoute({ getParentRoute: () => rootRoute, path: '/stan', component: HealthPage });

export const routeTree = rootRoute.addChildren([listRoute, detailRoute, budgetRoute, healthRoute]);
