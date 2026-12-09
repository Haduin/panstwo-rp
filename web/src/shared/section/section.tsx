import { Heading } from '@astryxdesign/core/Heading';
import { VisuallyHidden } from '@astryxdesign/core/VisuallyHidden';
import type { SectionProps } from './section.props';
import './section.css';

export function Section({ id, title, children, layer, tag, isTitleHidden, isBusy, className }: SectionProps) {
  return (
    <section
      id={id}
      aria-labelledby={`${id}-h`}
      aria-busy={isBusy}
      className={className ? `section ${className}` : 'section'}
      data-layer={layer}
    >
      {tag && (
        <p className="section__tag" data-layer={layer}>
          {tag}
        </p>
      )}
      {isTitleHidden ? (
        <VisuallyHidden as="h2" id={`${id}-h`}>
          {title}
        </VisuallyHidden>
      ) : (
        <Heading level={2} id={`${id}-h`}>
          {title}
        </Heading>
      )}
      {children}
    </section>
  );
}
