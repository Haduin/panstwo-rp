import { useState, useSyncExternalStore } from 'react';
import { useLocation } from '@tanstack/react-router';
import { readColorMode, saveColorMode } from './app-layout.utils';

const DARK_QUERY = '(prefers-color-scheme: dark)';
// jsdom w testach nie ma matchMedia; wtedy system „jasny”
const subscribe = (onChange: () => void) => {
  const query = window.matchMedia?.(DARK_QUERY);
  query?.addEventListener('change', onChange);
  return () => query?.removeEventListener('change', onChange);
};
const systemIsDark = () => window.matchMedia?.(DARK_QUERY).matches ?? false;

export function useAppLayout() {
  const { pathname } = useLocation();
  const [chosenMode, setChosenMode] = useState(readColorMode);
  const systemDark = useSyncExternalStore(subscribe, systemIsDark);
  const isDark = chosenMode ? chosenMode === 'dark' : systemDark;

  const setDark = (dark: boolean) => {
    const mode = dark ? 'dark' : 'light';
    setChosenMode(mode);
    saveColorMode(mode);
  };

  return {
    pathname,
    inLaws: pathname === '/' || pathname.startsWith('/ustawy'),
    inVotings: pathname.startsWith('/glosowania'),
    themeMode: chosenMode ?? ('system' as const),
    isDark,
    setDark,
  };
}
