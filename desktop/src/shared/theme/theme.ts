export type ThemeMode = 'system' | 'light' | 'dark';
export type ResolvedTheme = 'light' | 'dark';

export const THEME_STORAGE_KEY = 'geoops.theme';

export function parseThemeMode(value: string | null | undefined): ThemeMode {
  return value === 'light' || value === 'dark' || value === 'system' ? value : 'system';
}

export function resolveTheme(mode: ThemeMode, systemPrefersDark: boolean): ResolvedTheme {
  if (mode === 'dark') return 'dark';
  if (mode === 'light') return 'light';
  return systemPrefersDark ? 'dark' : 'light';
}

export function applyTheme(resolved: ResolvedTheme, root: HTMLElement, storage: Storage | null) {
  root.dataset.theme = resolved;
  root.style.colorScheme = resolved;
  void storage;
}

export function createThemeController(options: {
  root: HTMLElement;
  storage: Pick<Storage, 'getItem' | 'setItem'> | null;
  matchesDark: () => boolean;
}) {
  let mode: ThemeMode = parseThemeMode(options.storage?.getItem(THEME_STORAGE_KEY));
  let resolved = resolveTheme(mode, options.matchesDark());
  const apply = () => {
    resolved = resolveTheme(mode, options.matchesDark());
    applyTheme(resolved, options.root, options.storage as Storage | null);
  };
  apply();
  return {
    getState: () => ({ mode, resolved }),
    setMode(next: ThemeMode) {
      mode = parseThemeMode(next);
      options.storage?.setItem(THEME_STORAGE_KEY, mode);
      apply();
      return { mode, resolved };
    },
    syncSystem() {
      apply();
      return { mode, resolved };
    },
  };
}
