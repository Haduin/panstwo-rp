import { expect, test } from 'vitest';
import { representativesVerb, sourceLinks } from './government-representatives.utils';

test('two offices take the plural verb', () => {
  expect(representativesVerb([{ office: 'Minister Sprawiedliwości' }])).toBe('przedstawia');
  expect(representativesVerb([{ office: 'Minister Sprawiedliwości' }, { office: 'Minister Zdrowia' }])).toBe('przedstawiają');
});

test('source links name each appointing decision once', () => {
  const links = sourceLinks(
    [
      { office: 'Minister Finansów i Gospodarki', person: 'Andrzej Domański', appointedBy: 'MP/2025/690' },
      { office: 'Minister Spraw Zagranicznych', person: 'Radosław Sikorski', appointedBy: 'MP/2025/690' },
    ],
    '3136',
  );
  expect(links.map((l) => l.label)).toEqual(['API Sejmu, druk 3136 i jego PDF', 'Postanowienie o powołaniu, M.P. 2025 poz. 690']);
  expect(links[1].href).toBe('https://api.sejm.gov.pl/eli/acts/MP/2025/690/text.pdf');
});
