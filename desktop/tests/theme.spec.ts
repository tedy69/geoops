import { mkdirSync } from 'node:fs';
import { join } from 'node:path';
import { expect, test, type Page } from '@playwright/test';
import { mockDesktop } from './bridge';

async function capture(page: Page, name: string) {
  const directory = process.env.GEOOPS_P1_CAPTURE;
  if (!directory) return;
  mkdirSync(directory, { recursive: true });
  await page.screenshot({ path: join(directory, `${name}.png`), animations: 'disabled' });
}

async function setAppearance(page: Page, label: 'System' | 'Light' | 'Dark') {
  await page.getByRole('button', { name: 'Appearance', exact: true }).click();
  await page.getByRole('menuitemradio', { name: label, exact: true }).click();
}

test('appearance preference switches semantic themes, persists, and follows the system', async ({ page }) => {
  await page.emulateMedia({ colorScheme: 'light', reducedMotion: 'reduce' });
  await page.setViewportSize({ width: 1440, height: 900 });
  await mockDesktop(page);
  await page.goto('/');
  await expect(page.getByRole('definition').first()).toHaveText('2,000');
  await expect(page.locator('.chart-canvas canvas').first()).toBeVisible();
  await page.waitForTimeout(500);

  await expect(page.locator('html')).toHaveAttribute('data-theme', 'light');
  await setAppearance(page, 'Dark');
  const switchStarted = Date.now();
  await page.evaluate(() => new Promise<void>((resolve) => requestAnimationFrame(() => resolve())));
  console.log(`[GEOOPS_PERF] desktopThemeSwitchMs=${Date.now() - switchStarted}`);
  await expect(page.locator('html')).toHaveAttribute('data-theme', 'dark');
  await expect.poll(() => page.evaluate(() => getComputedStyle(document.body).backgroundColor)).toBe('rgb(0, 0, 0)');
  await expect.poll(() => page.evaluate(() => getComputedStyle(document.body).color)).toBe('rgb(255, 255, 255)');
  await expect.poll(() => page.evaluate(() => localStorage.getItem('geoops.theme'))).toBe('dark');
  await page.waitForTimeout(350);
  await expect(page.locator('#map-widget .maplibregl-canvas')).toBeVisible();
  expect(await page.locator('.map-cluster-large').first().evaluate((element) => getComputedStyle(element).backgroundColor)).toBe('rgb(0, 0, 0)');
  expect(await page.locator('#map-widget .viewport-controls button').first().evaluate((element) => getComputedStyle(element).backgroundColor)).toBe('rgb(0, 0, 0)');
  await capture(page, 'desktop-dark-1440x900');

  await page.reload();
  await expect(page.getByRole('definition').first()).toHaveText('2,000');
  await expect(page.locator('html')).toHaveAttribute('data-theme', 'dark');
  await page.waitForTimeout(450);
  await capture(page, 'desktop-dark-reloaded-1440x900');

  await setAppearance(page, 'Light');
  await expect(page.locator('html')).toHaveAttribute('data-theme', 'light');
  await expect.poll(() => page.evaluate(() => getComputedStyle(document.body).backgroundColor)).toBe('rgb(255, 255, 255)');
  await page.waitForTimeout(350);
  await capture(page, 'desktop-light-1440x900');

  await setAppearance(page, 'System');
  await page.emulateMedia({ colorScheme: 'dark', reducedMotion: 'reduce' });
  await expect(page.locator('html')).toHaveAttribute('data-theme', 'dark');
  await page.emulateMedia({ colorScheme: 'light', reducedMotion: 'reduce' });
  await expect(page.locator('html')).toHaveAttribute('data-theme', 'light');

  await page.setViewportSize({ width: 1024, height: 768 });
  await setAppearance(page, 'Dark');
  await page.waitForTimeout(350);
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBe(1024);
  await capture(page, 'desktop-dark-1024x768');
});
