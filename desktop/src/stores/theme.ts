import { create } from 'zustand';
import { createThemeController, parseThemeMode, resolveTheme, type ResolvedTheme, type ThemeMode } from '@/shared/theme/theme';

type ThemeStore = {
  mode: ThemeMode;
  resolved: ResolvedTheme;
  setMode: (mode: ThemeMode) => void;
  syncSystem: () => void;
};

function mediaQuery() {
  if (typeof window === 'undefined' || typeof window.matchMedia !== 'function') return null;
  return window.matchMedia('(prefers-color-scheme: dark)');
}

function initialMode() {
  try {
    return parseThemeMode(typeof localStorage !== 'undefined' ? localStorage.getItem('geoops.theme') : null);
  } catch {
    return 'system' as const;
  }
}

function systemDark() {
  return mediaQuery()?.matches ?? false;
}

let controller: ReturnType<typeof createThemeController> | null = null;

function ensureController() {
  if (controller || typeof document === 'undefined') return controller;
  const media = mediaQuery();
  const storage = typeof localStorage !== 'undefined' ? localStorage : null;
  controller = createThemeController({
    root: document.documentElement,
    storage,
    matchesDark: () => media?.matches ?? false,
  });
  const onChange = () => {
    if (!controller) return;
    useThemeStore.setState(controller.syncSystem());
  };
  media?.addEventListener?.('change', onChange);
  return controller;
}

export const useThemeStore = create<ThemeStore>((set) => ({
  mode: initialMode(),
  resolved: resolveTheme(initialMode(), systemDark()),
  setMode: (mode) => {
    const active = ensureController();
    if (active) set(active.setMode(mode));
    else set({ mode, resolved: resolveTheme(mode, systemDark()) });
  },
  syncSystem: () => {
    const active = ensureController();
    if (active) set(active.syncSystem());
    else set((state) => ({ ...state, resolved: resolveTheme(state.mode, systemDark()) }));
  },
}));

export function initializeTheme() {
  const active = ensureController();
  if (!active) return;
  const state = active.getState();
  useThemeStore.setState({ mode: state.mode, resolved: state.resolved });
}
