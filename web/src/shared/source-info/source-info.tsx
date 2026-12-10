import { Button } from '@astryxdesign/core/Button';
import { Icon } from '@astryxdesign/core/Icon';
import { Link } from '@astryxdesign/core/Link';
import { Popover } from '@astryxdesign/core/Popover';
import { Text } from '@astryxdesign/core/Text';
import { DATASETS, SOURCES } from '../data-sources';
import { useSourceInfo } from './source-info.hook';
import type { SourceInfoProps } from './source-info.props';
import './source-info.css';

/** Przycisk „Źródło danych” pod sekcją; otwiera opis zbioru z linkami do zasobu i datą pobrania. */
export function SourceInfo({ dataset, links, fetchedAt, trigger = 'Źródło danych' }: SourceInfoProps) {
  const { setOpen, fetched, label } = useSourceInfo(dataset, fetchedAt);
  const set = DATASETS[dataset];
  const source = SOURCES[set.source];

  return (
    <div className="source-info">
      <Popover
        label={`Źródło danych: ${set.title}`}
        width={360}
        onOpenChange={setOpen}
        content={
          <div className="source-info__body">
            <Text as="p" weight="bold">
              {set.title}
            </Text>
            <Text as="p" type="supporting" color="secondary">
              {source.institution}, {source.name}
            </Text>
            <Text as="p">
              {set.method}
              {source.method && ` ${source.method}`}
            </Text>
            <ul className="source-info__links">
              {links.map((l) => (
                <li key={l.href}>
                  <Link href={l.href}>{l.label} ↗</Link>
                </li>
              ))}
            </ul>
            <Text as="p" type="supporting" color="secondary">
              {label}: {fetched}
            </Text>
            <Link href={`/zrodla#${set.id}`}>Wszystkie źródła danych</Link>
          </div>
        }
      >
        <Button
          label={trigger}
          variant="ghost"
          size="lg"
          icon={<Icon icon="info" size="sm" />}
          aria-label={`Źródło danych: ${set.title}`} />
      </Popover>
    </div>
  );
}
