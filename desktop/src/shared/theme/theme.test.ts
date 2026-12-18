import { describe, expect, it } from 'vitest';
import { createThemeController, parseThemeMode, resolveTheme } from './theme';

describe('desktop theme preference', () => {
  it('defaults unknown storage values to system appearance', () => {
    expect(parseThemeMode(null)).toBe('system');
    expect(parseThemeMode('sepia')).toBe('system');
    expect(parseThemeMode('dark')).toBe('dark');
  });

  it('resolves explicit and system preferences without inverting colors', () => {
    expect(resolveTheme('dark', false)).toBe('dark');
    expect(resolveTheme('light', true)).toBe('light');
    expect(resolveTheme('system', true)).toBe('dark');
    expect(resolveTheme('system', false)).toBe('light');
  });

  it('persists the selected preference and updates data-theme immediately', () => {
    const values = new Map<string, string>();
    const root = { dataset: {} as Record<string, string>, style: {} as Record<string, string> };
    const storage = {
      getItem: (key: string) => values.get(key) ?? null,
      setItem: (key: string, value: string) => { values.set(key, value); },
    };
    const controller = createThemeController({
      root: root as unknown as HTMLElement,
      storage,
      matchesDark: () => false,
    });
    expect(controller.getState()).toEqual({ mode: 'system', resolved: 'light' });
    expect(root.dataset.theme).toBe('light');
    controller.setMode('dark');
    expect(values.get('geoops.theme')).toBe('dark');
    expect(root.dataset.theme).toBe('dark');
    expect(root.style.colorScheme).toBe('dark');
    controller.setMode('system');
    expect(root.dataset.theme).toBe('light');
  });
});
