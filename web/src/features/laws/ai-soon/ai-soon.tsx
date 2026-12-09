import { Section } from '../../../shared/section/section';
import { Text } from '@astryxdesign/core/Text';
import type { AiSoonProps } from './ai-soon.props';
import './ai-soon.css';

export function AiSoon({ isLaw }: AiSoonProps) {
  return (
    <Section
      id="ai"
      title={isLaw ? 'Co ta ustawa znaczy w praktyce' : 'Co ten projekt znaczy w praktyce'}
      layer="ai"
      className="ai"
      tag={
        <>
          <svg width="20" height="20" viewBox="0 0 20 20" aria-hidden="true">
            <rect x="3" y="5" width="14" height="11" fill="none" stroke="currentColor" strokeWidth="2" />
            <path d="M10 2v3M7.5 10h.01M12.5 10h.01" stroke="currentColor" strokeWidth="2.5" strokeLinecap="round" />
          </svg>
          Analiza AI · wkrótce
        </>
      }
    >
      <Text as="p" textWrap="pretty">
        Tu pojawi się streszczenie prostym językiem: kogo {isLaw ? 'ustawa' : 'projekt'} dotyczy i co się zmienia, z
        odwołaniem do artykułów. Treść będzie oznaczona jako <em>wygenerowana automatycznie</em> i nie będzie poradą
        prawną.
      </Text>
    </Section>
  );
}
