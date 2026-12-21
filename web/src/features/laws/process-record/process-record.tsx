import { Heading } from '@astryxdesign/core/Heading';
import { Link } from '@astryxdesign/core/Link';
import { MetadataList, MetadataListItem } from '@astryxdesign/core/MetadataList';
import { Text } from '@astryxdesign/core/Text';
import { Section } from '../../../shared/section/section';
import { ActLink } from '../act-link/act-link';
import { AiSoon } from '../ai-soon/ai-soon';
import { AmendedActs } from '../amended-acts/amended-acts';
import { Course } from '../course/course';
import { courseSteps } from '../course/course.utils';
import { FinalVoting } from '../final-voting/final-voting';
import { GovernmentRepresentatives } from '../government-representatives/government-representatives';
import { formatDate, PROPOSER_LABEL } from '../laws.utils';
import { OsrSection } from '../osr-section/osr-section';
import { Sponsors } from '../sponsors/sponsors';
import { StatusBadge } from '../status-badge/status-badge';
import { SourceInfo } from '../../../shared/source-info/source-info';
import { isNotEmpty } from '../../../shared/type-guards/type-guards';
import { processApiUrl, sejmUrl, toc } from './process-record.utils';
import type { ProcessRecordProps } from './process-record.props';
import './process-record.css';

export function ProcessRecord({ detail }: ProcessRecordProps) {
  const { process, publication } = detail;
  const isLaw = process.kind === 'law';
  const processSource = (
    <SourceInfo
      dataset="processes"
      links={[{ label: `API Sejmu, proces ${process.number}`, href: processApiUrl(process.number) }]}
      fetchedAt={process.fetchedAt}
    />
  );
  
  return (
    <>
      <header className="detail-intro">
        <Text as="p" color="secondary">
          {isLaw ? 'Ustawa' : 'Projekt ustawy'} · druk {process.number} · {PROPOSER_LABEL[process.proposer]}
        </Text>
        <Heading level={1} textWrap="balance">
          {publication?.title ?? process.title}
        </Heading>
        <StatusBadge detail={detail} />
        <MetadataList className="detail-facts">
          {publication?.promulgatedOn && (
            <MetadataListItem label="Ogłoszona">
              {publication.publishedIn}, {formatDate(publication.promulgatedOn)}
            </MetadataListItem>
          )}
          {process.signedOn && <MetadataListItem label="Podpisana">{formatDate(process.signedOn)}</MetadataListItem>}
          {process.passedOn && (
            <MetadataListItem label="Uchwalona przez Sejm">{formatDate(process.passedOn)}</MetadataListItem>
          )}
          {process.receivedOn && (
            <MetadataListItem label="Wpłynęła do Sejmu">{formatDate(process.receivedOn)}</MetadataListItem>
          )}
        </MetadataList>
        <Sponsors sponsors={detail.sponsors} printNumber={process.number} />
        <GovernmentRepresentatives representatives={detail.representatives} printNumber={process.number} />
        <p className="detail-links">
          <Link href={sejmUrl(process.number)}>Strona druku w Sejmie ↗</Link>
          {publication?.isapUrl && <Link href={publication.isapUrl}>Tekst w ISAP ↗</Link>}
        </p>
      </header>

      <div className="detail-layout">
        <nav className="detail-toc" aria-label="Na tej stronie">
          <p>Na tej stronie</p>
          <ul>
            {toc(Boolean(publication)).map(([id, label]) => (
              <li key={id}>
                <Link href={`#${id}`}>{label}</Link>
              </li>
            ))}
          </ul>
        </nav>

        <div className="detail-sections">
          <Section id="przebieg" title="Przebieg prac">
            <Text as="p" color="secondary">
              {publication ? 'Od wpłynięcia do ogłoszenia.' : 'Od wpłynięcia do dziś.'} Wcięcie oznacza powrót do
              wcześniejszego etapu.
            </Text>
            <Course steps={courseSteps(detail)} />
            {processSource}
          </Section>

          <Section id="glosowanie" title="Głosowanie nad całością">
            <FinalVoting detail={detail} />
            {processSource}
          </Section>

          {publication ? (
            <Section id="wplyw" title="Na co wpływa: zmieniane ustawy">
              <Text as="p" color="secondary">
                Zasięg pokazuje, ile aktów wykonawczych i orzeczeń TK wisi na zmienianej ustawie.
              </Text>
              <AmendedActs detail={detail} />
              <SourceInfo
                dataset="acts"
                links={[{ label: `ELI, ${publication.publishedIn}`, href: `https://api.sejm.gov.pl/eli/acts/${publication.eli}` }]}
              />
            </Section>
          ) : (
            <Section id="przywolane" title="Akty przywołane" layer="unconfirmed">
              <Text as="p">
                <strong>Niepotwierdzone:</strong> ustawy przywołane w tekście projektu. Projekt prawdopodobnie je zmienia;
                lista zmienianych ustaw pojawi się po ogłoszeniu.
              </Text>
              {isNotEmpty(detail.citedActs) ? (
                <ul className="cited">
                  {detail.citedActs.map((act) => (
                    <li key={act.eli}>
                      <ActLink act={act} />
                    </li>
                  ))}
                </ul>
              ) : (
                <Text as="p" color="secondary">
                  W tekście projektu nie znaleźliśmy przywołań Dziennika Ustaw (albo druk nie ma tekstu w formacie DOCX).
                </Text>
              )}
            </Section>
          )}

          <OsrSection detail={detail} />
          <AiSoon isLaw={isLaw} />
        </div>
      </div>
    </>
  );
}
