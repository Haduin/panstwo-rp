import { ToggleButton } from '@astryxdesign/core/ToggleButton';
import type { ThemeToggleProps } from './theme-toggle.props';
import './theme-toggle.css';

// księżyc: kontur, gdy tryb jasny, wypełniony, gdy ciemny (stan nie tylko kolorem)
const moon = (filled: boolean) => (
  <svg width="20" height="20" viewBox="0 0 24 24" aria-hidden="true">
    <path
      d="M20 14.5A8 8 0 0 1 9.5 4a8 8 0 1 0 10.5 10.5Z"
      fill={filled ? 'currentColor' : 'none'}
      stroke="currentColor"
      strokeWidth="2"
      strokeLinejoin="round"
    />
  </svg>
);

/** Przełącznik trybu ciemnego w nagłówku; aria-pressed mówi czytnikom ekranu, czy tryb jest włączony. */
export function ThemeToggle({ isDark, onChange }: ThemeToggleProps) {
  return (
    <ToggleButton
      label="Tryb ciemny"
      tooltip="Tryb ciemny"
      isIconOnly
      isPressed={isDark}
      onPressedChange={onChange}
      icon={moon(false)}
      pressedIcon={moon(true)}
      className="theme-toggle"
    />
  );
}
