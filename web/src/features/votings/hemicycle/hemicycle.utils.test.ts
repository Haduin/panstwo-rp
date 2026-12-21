import { expect, test } from 'vitest';
import type { VotingDetail } from '../../../api/generated';
import voting6763 from '../fixtures/voting-67-63.json';
import { hemicycle } from './hemicycle.utils';

const voting = voting6763 as unknown as VotingDetail;

test('every MP gets one seat, seats do not overlap and clubs go from the left by size', () => {
  const { seats, seatRadius } = hemicycle(voting.clubs, voting.votes);

  expect(seats).toHaveLength(460);
  for (let i = 0; i < seats.length; i++) {
    for (let j = i + 1; j < seats.length; j++) {
      expect(Math.hypot(seats[i].x - seats[j].x, seats[i].y - seats[j].y)).toBeGreaterThan(2 * seatRadius);
    }
  }
  const clubOrder = [...new Set(seats.map((s) => s.club))];
  expect(clubOrder).toEqual(voting.clubs.map((c) => c.club));
  expect(seats.filter((s) => s.vote === 'yes')).toHaveLength(377);
  // pierwszy klub zajmuje lewą stronę sali
  expect(Math.max(...seats.filter((s) => s.club === clubOrder[0]).map((s) => s.x))).toBeLessThan(0);
});
