import { Text } from '@astryxdesign/core/Text';
import type { SourceNoteProps } from './source-note.props';
import './source-note.css';

export function SourceNote({ children }: SourceNoteProps) {
  return (
    <Text as="p" type="supporting" color="secondary" className="source-note">
      źródło: {children}
    </Text>
  );
}
