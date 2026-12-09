import { Heading } from '@astryxdesign/core/Heading';
import { Text } from '@astryxdesign/core/Text';
import type { ErrorPanelProps } from './error-panel.props';
import './error-panel.css';

export function ErrorPanel({ title, headingLevel, children, action, className }: ErrorPanelProps) {
  return (
    <div className={className ? `error-panel ${className}` : 'error-panel'} role="alert">
      <Heading level={headingLevel}>{title}</Heading>
      <Text as="p">{children}</Text>
      {action}
    </div>
  );
}
