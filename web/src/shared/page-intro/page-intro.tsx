import { Heading } from '@astryxdesign/core/Heading';
import { Text } from '@astryxdesign/core/Text';
import type { PageIntroProps } from './page-intro.props';
import './page-intro.css';

/** Nagłówek ekranu: tytuł h1 i jedno zdanie, o czym jest strona. */
export function PageIntro({ title, description }: PageIntroProps) {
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
