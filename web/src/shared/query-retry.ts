import { ResponseError } from '../api/generated';

const MAX_RETRIES = 3;

/** Reguła ponowień React Query: błędy sieci i 5xx do 3 razy; 4xx to odpowiedź z kontraktu (np. 404), ponowienie nic nie zmieni. */
export const shouldRetry = (failures: number, error: unknown) =>
  failures < MAX_RETRIES && !(error instanceof ResponseError && error.response.status < 500);
