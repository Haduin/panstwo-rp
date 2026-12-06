import { BreadcrumbItem, Breadcrumbs } from '@astryxdesign/core/Breadcrumbs';
import { EmptyState } from '@astryxdesign/core/EmptyState';
import { Heading } from '@astryxdesign/core/Heading';
import { useParams } from '@tanstack/react-router';
import type { AnchorHTMLAttributes } from 'react';
import { AnchorThroughRouter } from '../AppLayout';

// motyw nie sięga do linku wewnątrz BreadcrumbItem; w propozycji A link okruszka jest podkreślony jak każdy inny
function CrumbLink(props: AnchorHTMLAttributes<HTMLAnchorElement>) {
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

export function DetailScreen() {
  const { printNumber } = useParams({ from: '/ustawy/$printNumber' });

  return (
    <>
      <Breadcrumbs label="Okruszki" separator="›">
        <BreadcrumbItem href="/" as={CrumbLink}>Ustawy</BreadcrumbItem>
        <BreadcrumbItem isCurrent>druk {printNumber}</BreadcrumbItem>
      </Breadcrumbs>
      <header className="page-intro">
        <Heading level={1}>Druk {printNumber}</Heading>
      </header>
      <EmptyState
        headingLevel={2}
        title="Szczegóły są w przygotowaniu"
        description="Tu pojawią się przebieg prac, głosowanie, zmieniane ustawy i wpływ na budżet."
      />
    </>
  );
}
