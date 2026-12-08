/** Motyw wybrany ręcznie; brak wyboru znaczy „jak w systemie”. */
export type ColorMode = 'light' | 'dark';

const STORAGE_KEY = 'prp-color-mode';

// localStorage potrafi rzucić wyjątek (wyłączone ciasteczka, tryb prywatny); wtedy motyw jak w systemie, bez zapamiętania
export function readColorMode(): ColorMode | null {
  try {
    const value = localStorage.getItem(STORAGE_KEY);
    return value === 'light' || value === 'dark' ? value : null;
  } catch {
    return null;
  }
}

export function saveColorMode(mode: ColorMode) {
  try {
    localStorage.setItem(STORAGE_KEY, mode);
  } catch {
    // wybór działa do odświeżenia strony
  }
}
