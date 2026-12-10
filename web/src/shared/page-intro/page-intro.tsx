import { Heading } from '@astryxdesign/core/Heading';
import { Text } from '@astryxdesign/core/Text';
import { useDocumentTitle } from '../document-title/document-title.hook';
import type { PageIntroProps } from './page-intro.props';
import './page-intro.css';

/** Nagłówek ekranu: tytuł h1 (także tytuł karty) i jedno zdanie, o czym jest strona. */
export function PageIntro({ title, description }: PageIntroProps) {
  useDocumentTitle(title);
  return (
    <header className="page-intro">
      <Heading level={1} type="display-1" textWrap="balance">
        {title}
      </Heading>
      <Text as="p" color="secondary" textWrap="pretty">
        {description}
      </Text>
    </header>
  );
}
