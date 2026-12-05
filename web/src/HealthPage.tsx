import { useQuery } from '@tanstack/react-query';
import { Card } from '@astryxdesign/core/Card';
import { Heading } from '@astryxdesign/core/Heading';
import { Text } from '@astryxdesign/core/Text';
import { Configuration, HealthApi, HealthFromJSON, ResponseError, type Health } from './api/generated';

// basePath '' = ten sam host; w dev Vite przekazuje /api do backendu
const healthApi = new HealthApi(new Configuration({ basePath: '' }));

async function fetchHealth(): Promise<Health> {
  try {
    return await healthApi.getHealth();
  } catch (e) {
    // 503 to też odpowiedź z kontraktu: aplikacja działa, baza nie
    if (e instanceof ResponseError && e.response.status === 503) return HealthFromJSON(await e.response.json());
    throw e;
  }
}

export function HealthPage() {
  const health = useQuery({ queryKey: ['health'], queryFn: fetchHealth });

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
