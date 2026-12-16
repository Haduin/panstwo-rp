import { Text } from '@astryxdesign/core/Text';
import { Section } from '../../../shared/section/section';
import { SourceInfo } from '../../../shared/source-info/source-info';
import { Table } from '../../../shared/table/table';
import { isEmpty } from '../../../shared/type-guards/type-guards';
import { decisionLinks } from '../government.utils';
import { PERSON_COLUMNS, personRows, personSources } from './minister-roles.utils';
import type { MinisterRolesProps } from './minister-roles.props';

/** Urzędy jednej osoby w Radzie Ministrów w czasie (od 2023 r.), z postanowieniami, które je otwierają i zamykają. */
export function MinisterRoles({ person, roles }: MinisterRolesProps) {
  return (
    <Section id="osoba" title={person}>
      {isEmpty(roles) ? (
        <Text as="p">W pobranych postanowieniach nie ma tej osoby.</Text>
      ) : (
        <>
          <Text as="p" color="secondary">
            Urzędy w Radzie Ministrów od 2023 r. „Do” to dzień odwołania albo powołania nowego rządu.
          </Text>
          <Table label={`Urzędy: ${person}`} rows={personRows(roles)} columns={PERSON_COLUMNS} />
          <SourceInfo dataset="government" links={decisionLinks(personSources(roles))} />
        </>
      )}
    </Section>
  );
}
