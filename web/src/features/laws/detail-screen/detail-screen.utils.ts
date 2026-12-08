import { ResponseError } from '../../../api/generated';

/** Odpowiedź 404 z kontraktu: druku nie ma w bazie. */
export const isNotFound = (error: unknown) => error instanceof ResponseError && error.response.status === 404;
