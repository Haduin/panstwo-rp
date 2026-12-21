import type { PublicFinanceEntity } from '../../../api/generated';
import type { LocalGovernmentYear } from './local-government.utils';

export interface LocalGovernmentProps {
  /** arkusz JST z `GET /api/public-finance/entities/JST`: źródło i czas pobrania */
  entity: PublicFinanceEntity;
  /** lata z `localGovernmentYears`, co najmniej dwa */
  years: LocalGovernmentYear[];
}
