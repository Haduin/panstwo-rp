import type { SponsorDto } from '../../../api/generated';

export interface SponsorsProps {
  /** podpisani pod projektem poselskim, w kolejności z druku */
  sponsors: SponsorDto[];
}
