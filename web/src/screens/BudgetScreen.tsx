import { EmptyState } from '@astryxdesign/core/EmptyState';
import { Heading } from '@astryxdesign/core/Heading';
import { Text } from '@astryxdesign/core/Text';

export function BudgetScreen() {
  return (
    <>
      <header className="page-intro">
        <Heading level={1} type="display-1">
          Budżet państwa 2026
        </Heading>
        <Text as="p" color="secondary" textWrap="pretty">
          Ile państwo zebrało i wydało w tym roku w porównaniu z planem uchwalonym w ustawie budżetowej.
        </Text>
      </header>
      <EmptyState
        headingLevel={2}
        title="Dane budżetu są w przygotowaniu"
        description="Tu pojawią się dochody, wydatki i deficyt: plan po zmianach i wykonanie miesiąc po miesiącu."
      />
    </>
  );
}
