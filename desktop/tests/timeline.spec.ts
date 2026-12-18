import { mkdirSync } from 'node:fs';
import { join } from 'node:path';
import { expect, test, type Page } from '@playwright/test';
import { mockDesktop, type MockWindow } from './bridge';

async function capture(page: Page, name: string) {
  const directory = process.env.GEOOPS_P1_CAPTURE;
  if (!directory) return;
  mkdirSync(directory, { recursive: true });
  await page.screenshot({ path: join(directory, `${name}.png`), animations: 'disabled' });
}

test('desktop timeline plays, pauses, scrubs, resets, changes speed and restores scope', async ({ page }) => {
  await page.setViewportSize({ width: 1440, height: 900 });
  await mockDesktop(page);
  await page.goto('/');
  await expect(page.getByRole('definition').first()).toHaveText('2,000');
  const timeline = page.getByRole('button', { name: 'Timeline', exact: true });
  await timeline.press('Enter');
  const bar = page.getByRole('region', { name: 'Timeline playback' });
  await expect(bar).toBeVisible();
  const slider = bar.getByLabel('Timeline window position');
  const sliderValue = () => slider.evaluate((element) => Number((element as HTMLInputElement).value));
  await expect.poll(sliderValue).toBe(0);
  await expect(bar).toContainText('7-day window (WIB)');
  await expect(bar).toContainText('1 Jul – 7 Jul 2025');
  await expect(bar.locator('.timeline-panel-domain')).toContainText('1 Jul 2025');
  await expect(bar.locator('.timeline-panel-domain')).toContainText('1 Oct 2025');
  await expect(bar.getByText(/^1 \/ \d+$/)).toBeVisible();
  await expect(bar.locator('.timeline-slider-fill')).toHaveCSS('width', '0px');
  await expect(page.getByRole('combobox', { name: 'Category' })).toBeDisabled();
  await expect(page.getByRole('combobox', { name: 'Region' })).toBeDisabled();
  await expect.poll(() => page.getByRole('definition').first().textContent()).not.toBe('2,000');
  await capture(page, 'desktop-timeline-light');

  const initialCalls = await page.evaluate(() => (window as unknown as MockWindow).geoopsTest.calls.filter((call) => call.command === 'query_workspace').length);
  await bar.getByRole('button', { name: 'Play timeline' }).click();
  await expect.poll(sliderValue, { timeout: 5000 }).not.toBe(0);
  await bar.getByRole('button', { name: 'Pause timeline' }).click();
  const pausedAt = await sliderValue();
  const pausedCalls = await page.evaluate(() => (window as unknown as MockWindow).geoopsTest.calls.filter((call) => call.command === 'query_workspace').length);
  expect(pausedCalls).toBeGreaterThan(initialCalls);
  await page.waitForTimeout(1100);
  await expect.poll(sliderValue).toBe(pausedAt);
  const callsWhilePaused = await page.evaluate(() => (window as unknown as MockWindow).geoopsTest.calls.filter((call) => call.command === 'query_workspace').length);
  expect(callsWhilePaused).toBe(pausedCalls);

  const rangeBeforeSeek = await bar.locator('.timeline-panel-range').textContent();
  await slider.focus();
  await page.keyboard.press('ArrowRight');
  await expect.poll(sliderValue).toBeGreaterThan(pausedAt);
  await expect(bar.locator('.timeline-panel-range')).not.toHaveText(rangeBeforeSeek ?? '');
  const hasVisibleFocusRing = (locator: typeof slider) => locator.evaluate((element) => {
    const style = getComputedStyle(element);
    return element.matches(':focus-visible') && style.outlineStyle !== 'none' && parseFloat(style.outlineWidth) >= 2;
  });
  expect(await hasVisibleFocusRing(slider)).toBe(true);
  await page.keyboard.press('Tab');
  const nextFocus = bar.getByRole('button', { name: '0.5× speed' });
  await expect(nextFocus).toBeFocused();
  expect(await hasVisibleFocusRing(nextFocus)).toBe(true);
  await bar.getByRole('button', { name: 'Reset timeline' }).click();
  await expect.poll(sliderValue).toBe(0);
  await expect(bar.getByRole('button', { name: '1× speed' })).toHaveAttribute('aria-pressed', 'true');
  await bar.getByRole('button', { name: '2× speed' }).click();
  await expect(bar.getByRole('button', { name: '2× speed' })).toHaveAttribute('aria-pressed', 'true');
  await expect(bar.getByRole('button', { name: '1× speed' })).toHaveAttribute('aria-pressed', 'false');
  await bar.getByRole('button', { name: 'Play timeline' }).click();
  await expect.poll(sliderValue, { timeout: 3000 }).not.toBe(0);
  await bar.getByRole('button', { name: 'Pause timeline' }).click();
  await expect(bar.locator('.timeline-slider-fill')).not.toHaveCSS('width', '0px');
  await capture(page, 'desktop-timeline-scrubbed');

  const lastCall = await page.evaluate(() => {
    const calls = (window as unknown as MockWindow).geoopsTest.calls.filter((call) => call.command === 'query_workspace');
    return calls[calls.length - 1]?.args as { scope?: { filter?: { startInclusive?: string; endExclusive?: string } } };
  });
  expect(lastCall?.scope?.filter?.startInclusive).toBeTruthy();
  expect(lastCall?.scope?.filter?.endExclusive).toBeTruthy();

  await slider.focus();
  await slider.press('End');
  const lastStep = Number(await slider.getAttribute('max'));
  await expect.poll(sliderValue).toBe(lastStep);
  await slider.press('ArrowLeft');
  await expect.poll(sliderValue).toBe(lastStep - 1);
  await bar.getByRole('button', { name: 'Play timeline' }).click();
  await expect.poll(sliderValue).toBe(lastStep);
  await expect(bar.getByRole('button', { name: 'Play timeline' })).toBeVisible();
  const lastWindowLabel = await bar.locator('.timeline-panel-range').textContent();
  await bar.getByRole('button', { name: '0.5× speed' }).click();
  await bar.getByRole('button', { name: 'Play timeline' }).click();
  await expect.poll(sliderValue, { timeout: 1200 }).toBe(0);
  await expect(bar).toContainText('1 Jul – 7 Jul 2025');
  expect(lastWindowLabel).not.toBe('1 Jul – 7 Jul 2025');
  await bar.getByRole('button', { name: 'Pause timeline' }).click();

  await bar.getByRole('button', { name: 'Play timeline' }).click();
  await slider.focus();
  await page.keyboard.press('Escape');
  await expect(bar).toBeHidden();
  await expect(timeline).toBeFocused();
  await expect(page.getByRole('definition').first()).toHaveText('2,000');
  await expect(page.getByRole('combobox', { name: 'Category' })).toBeEnabled();
  await expect(page.getByRole('combobox', { name: 'Region' })).toBeEnabled();
  await page.waitForTimeout(2100);
  await expect(page.getByRole('definition').first()).toHaveText('2,000');

  await timeline.press('Enter');
  await expect(bar).toBeFocused();
  await page.keyboard.press('Tab');
  const close = bar.getByRole('button', { name: 'Close timeline playback' });
  await expect(close).toBeFocused();
  await close.click();
  await expect(bar).toBeHidden();
  await expect(timeline).toBeFocused();
});

test('Escape closes focused timeline before restoring a maximized widget', async ({ page }) => {
  await mockDesktop(page);
  await page.goto('/');
  const maximize = page.getByRole('button', { name: 'Maximize Activity map' });
  await maximize.click();
  const restore = page.getByRole('button', { name: 'Restore Activity map' });
  const timeline = page.getByRole('button', { name: 'Timeline', exact: true });
  await timeline.press('Enter');
  const bar = page.getByRole('region', { name: 'Timeline playback' });
  await page.keyboard.press('Escape');
  await expect(bar).toBeHidden();
  await expect(timeline).toBeFocused();
  await expect(restore).toBeVisible();
  await page.keyboard.press('Escape');
  await expect(maximize).toBeFocused();
});

test('desktop timeline panel reflows without horizontal overflow', async ({ page }) => {
  await page.emulateMedia({ reducedMotion: 'reduce' });
  await page.setViewportSize({ width: 1024, height: 768 });
  await mockDesktop(page);
  await page.goto('/');
  await expect(page.getByRole('definition').first()).toHaveText('2,000');
  await page.getByRole('button', { name: 'Timeline', exact: true }).click();
  const bar = page.getByRole('region', { name: 'Timeline playback' });
  await expect(bar).toBeVisible();
  await expect.poll(() => page.evaluate(() => document.documentElement.scrollWidth - document.documentElement.clientWidth)).toBe(0);
  const bounds = await bar.boundingBox();
  expect(bounds).not.toBeNull();
  expect(bounds!.x).toBeGreaterThanOrEqual(0);
  expect(bounds!.x + bounds!.width).toBeLessThanOrEqual(1024);
  await page.setViewportSize({ width: 480, height: 420 });
  await expect.poll(() => page.evaluate(() => document.documentElement.scrollWidth - document.documentElement.clientWidth)).toBe(0);
  await bar.scrollIntoViewIfNeeded();
  await expect(bar).toBeInViewport({ ratio: 0.99 });
  await bar.getByRole('button', { name: '2× speed' }).click();
  await expect(bar.getByRole('button', { name: '2× speed' })).toHaveAttribute('aria-pressed', 'true');
});
