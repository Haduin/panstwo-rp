import { Heading } from '@astryxdesign/core/Heading';
import { Link } from '@astryxdesign/core/Link';
import { MetadataList, MetadataListItem } from '@astryxdesign/core/MetadataList';
import { Text } from '@astryxdesign/core/Text';
import { PageIntro } from '../../../shared/page-intro/page-intro';
import { Section } from '../../../shared/section/section';
import { useSourcesPage } from './sources-page.hook';
import './sources-page.css';

export function SourcesPage() {
  const { sources, isError } = useSourcesPage();

  return (
    <div className="sources">
      <PageIntro
        title="Skąd dane"
        description="Wszystkie liczby i daty w serwisie pochodzą z publicznych API instytucji państwowych. Tu opisujemy, co z nich bierzemy i jak liczymy."
      />
      <Text as="p" color="secondary">
        Liczymy na własnej kopii odpowiedzi z dnia pobrania. Instytucja mogła później poprawić dane u siebie, więc
        dzisiejsza odpowiedź API może się różnić od naszej.
        {isError && ' Nie udało się sprawdzić dat ostatniego pobrania; spróbuj odświeżyć stronę.'}
      </Text>

      {sources.map((s) => (
        <Section key={s.key} id={`zrodlo-${s.key}`} title={s.name}>
          <MetadataList>
            <MetadataListItem label="Instytucja">{s.institution}</MetadataListItem>
            <MetadataListItem label="Adres">
              <Link href={s.home}>{s.home} ↗</Link>
            </MetadataListItem>
            <MetadataListItem label="Pobieranie">{s.schedule}</MetadataListItem>
            {s.method && <MetadataListItem label="Zasada liczenia">{s.method}</MetadataListItem>}
            <MetadataListItem label="Ostatnie pobranie">{s.lastFetched}</MetadataListItem>
          </MetadataList>
          {s.datasets.map((d) => (
            <article key={d.id} id={d.id} className="sources__dataset" aria-labelledby={`${d.id}-h`}>
              <Heading level={3} id={`${d.id}-h`}>
                {d.title}
              </Heading>
              <Text as="p">{d.method}</Text>
              <ul className="sources__endpoints">
                {d.endpoints.map((e) => (
                  <li key={e}>
                    <code>{e}</code>
                  </li>
                ))}
              </ul>
            </article>
          ))}
        </Section>
      ))}
    </div>
  );
}
