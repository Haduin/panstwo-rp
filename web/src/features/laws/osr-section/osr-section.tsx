import { Collapsible } from '@astryxdesign/core/Collapsible';
import { Text } from '@astryxdesign/core/Text';
import { Section } from '../../../shared/section/section';
import { OsrTable } from '../osr-table/osr-table';
import { SourceInfo } from '../../../shared/source-info/source-info';
import { OSR_MISSING, printPdfUrl } from './osr-section.utils';
import type { OsrSectionProps } from './osr-section.props';
import './osr-section.css';

export function OsrSection({ detail }: OsrSectionProps) {
  const { osr } = detail;
  return (
    <Section id="budzet" title="Wpływ na budżet według rządu (OSR)" layer="forecast" tag="PROGNOZA">
      {osr.status === 'available' ? (
        <>
          <Text as="p">
            <strong>Prognoza rządu z projektu ustawy, nie wykonanie.</strong> Kwoty w mln zł. „+” oznacza więcej
            pieniędzy w sektorze finansów publicznych, „−” mniej.
          </Text>
          <OsrTable osr={osr} />
        </>
      ) : (
        <Text as="p">
          <strong>OSR niedostępny.</strong> {OSR_MISSING[osr.status]}
        </Text>
      )}
      {osr.rawText && (
        <Collapsible defaultIsOpen={false} trigger="Pokaż oryginalny tekst OSR (pkt 6 i założenia)" className="osr-raw">
          <pre>{osr.rawText}</pre>
        </Collapsible>
      )}
      {detail.process.proposer === 'government' && (
        <SourceInfo
          dataset="osr"
          links={[{ label: `PDF druku ${detail.process.number}, OSR pkt 6`, href: printPdfUrl(detail.process.number) }]}
        />
      )}
    </Section>
  );
}
