import { VisuallyHidden } from '@astryxdesign/core/VisuallyHidden';
import { formatDate } from '../laws.utils';
import { VoteBar } from '../../../shared/vote-bar/vote-bar';
import { votingText } from './course.utils';
import type { CourseProps } from './course.props';
import './course.css';

export function Course({ steps }: CourseProps) {
  return (
    <ol className="course">
      {steps.map((step, i) => (
        <li key={i} className="course-step" data-state={step.state} data-returned={step.returned || undefined}>
          {step.group !== steps[i - 1]?.group && <p className="course-group">{step.group}</p>}
          {step.returned && <p className="course-return">↩ powrót do komisji</p>}
          <span className="course-dot" aria-hidden="true" />
          <p className="course-line">
            <time dateTime={step.date ?? undefined}>{step.date ? formatDate(step.date) : '—'}</time>
            <span className="course-name">{step.name}</span>
            {step.state === 'current' && <strong className="course-now">TU JEST TERAZ</strong>}
            {step.state === 'next' && <VisuallyHidden> (przed nami)</VisuallyHidden>}
          </p>
          {step.note && <p className="course-note">{step.note}</p>}
          {step.voting && (
            <div className="course-note">
              <VoteBar voting={step.voting} size="sm" />
              <span>Głosowanie: {votingText(step.voting)}</span>
            </div>
          )}
        </li>
      ))}
    </ol>
  );
}
