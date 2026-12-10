import type { ProcessDetail, StageDto } from '../../../api/generated';

/** III czytanie, w którym padł wynik głosowania nad całością, i to głosowanie (z kluczem do głosów imiennych). */
export function finalReading(detail: ProcessDetail): { reading?: StageDto; voting?: StageDto } {
  const v = detail.finalVoting;
  const same = (s: StageDto) => s.voting && s.voting.yes === v?.yes && s.voting.no === v?.no;
  const reading = detail.stages.findLast((s) => s.children.some(same));
  return { reading, voting: reading?.children.findLast(same) };
}
