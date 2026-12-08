import { Card } from '@astryxdesign/core/Card';
import { Heading } from '@astryxdesign/core/Heading';
import { Text } from '@astryxdesign/core/Text';
import { useHealthPage } from './health-page.hook';

export function HealthPage() {
  const health = useHealthPage();

  return (
    <Card maxWidth={480}>
      <Heading level={1}>Państwo RP</Heading>
      {health.isPending && <Text>Sprawdzam stan aplikacji…</Text>}
      {health.isError && <Text>Backend nie odpowiada.</Text>}
      {health.data && (
        <>
          <Text as="p">Aplikacja: {health.data.status === 'ok' ? 'działa' : 'działa częściowo'}</Text>
          <Text as="p">Baza danych: {health.data.database === 'up' ? 'dostępna' : 'niedostępna'}</Text>
        </>
      )}
    </Card>
  );
}
