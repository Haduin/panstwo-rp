export interface ThemeToggleProps {
  /** czy aplikacja jest teraz w trybie ciemnym (wybór ręczny albo ustawienie systemu) */
  isDark: boolean;
  onChange: (dark: boolean) => void;
}
