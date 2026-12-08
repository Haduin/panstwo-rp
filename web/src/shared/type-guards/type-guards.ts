/*
 * Strażniki typów (type guards): nazwane sprawdzenia, po których TypeScript zawęża typ (smart cast).
 * Zamiast `x == null`, `!x` i `arr.length === 0` w komponentach.
 */

/** `null` albo `undefined`. */
export const isNil = (value: unknown): value is null | undefined => value === null || value === undefined;

/** Ani `null`, ani `undefined`; po sprawdzeniu typ bez `null | undefined`. */
export const isNotNil = <T>(value: T): value is NonNullable<T> => value !== null && value !== undefined;

/** Pusta tablica; `null` i `undefined` też liczą się jako puste. */
export const isEmpty = <T>(value: readonly T[] | null | undefined): value is readonly [] | null | undefined =>
  isNil(value) || value.length === 0;

/** Tablica z co najmniej jednym elementem: po sprawdzeniu pierwszy element ma typ `T`, nie `T | undefined`. */
export const isNotEmpty = <T>(value: readonly T[] | null | undefined): value is readonly [T, ...T[]] =>
  isNotNil(value) && value.length > 0;
