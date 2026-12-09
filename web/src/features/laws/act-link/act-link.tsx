import { Link } from '@astryxdesign/core/Link';
import type { ActLinkProps } from './act-link.props';

export function ActLink({ act }: ActLinkProps) {
  return act.isapUrl ? <Link href={act.isapUrl}>{act.title} ↗</Link> : <span>{act.title}</span>;
}
