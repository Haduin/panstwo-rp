import { AnchorThroughRouter } from '../../../shared/anchor-through-router/anchor-through-router';
import type { CrumbLinkProps } from './crumb-link.props';

// motyw nie sięga do linku wewnątrz BreadcrumbItem; w propozycji A link okruszka jest podkreślony jak każdy inny
export function CrumbLink(props: CrumbLinkProps) {
  return (
    <AnchorThroughRouter
      {...props}
      style={{
        ...props.style,
        color: 'var(--color-text-accent)',
        textDecorationLine: 'underline',
        textUnderlineOffset: '3px',
        minHeight: 'var(--size-element-lg)',
      }}
    />
  );
}
