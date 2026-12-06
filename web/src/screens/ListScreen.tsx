import { EmptyState } from '@astryxdesign/core/EmptyState';
import { Heading } from '@astryxdesign/core/Heading';
import { Text } from '@astryxdesign/core/Text';

export function ListScreen() {
  return (
    <>
      <header className="page-intro">
        <Heading level={1} type="display-1" textWrap="balance">
          Ustawy i projekty ustaw 2026
        </Heading>
        <Text as="p" color="secondary" textWrap="pretty">
          Co jest w toku w Sejmie, co podpisał Prezydent i od kiedy obowiązuje. Kliknij rekord, żeby zobaczyć przebieg
          prac, zmieniane ustawy i skutki dla budżetu.
        </Text>
      </header>
      <EmptyState
        headingLevel={2}
        title="Lista jest w przygotowaniu"
        description="Tu pojawią się projekty ustaw i ustawy podpisane przez Prezydenta w 2026 roku."
      />
    </>
  );
}
