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
  await page.getByRole('button', { name: 'Timeline', exact: true }).click();
  const bar = page.getByRole('region', { name: 'Timeline playback' });
  await expect(bar).toBeVisible();
  const slider = bar.getByLabel('Timeline window position');
  const sliderValue = () => slider.evaluate((element) => Number((element as HTMLInputElement).value));
  await expect.poll(sliderValue).toBe(0);
  await expect(bar).toContainText('7-day window (WIB)');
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

  await slider.focus();
  await page.keyboard.press('ArrowRight');
  await expect.poll(sliderValue).toBeGreaterThan(pausedAt);
  await bar.getByRole('button', { name: 'Reset timeline' }).click();
  await expect.poll(sliderValue).toBe(0);
  await bar.getByRole('combobox', { name: 'Playback speed' }).click();
  await page.getByRole('option', { name: '2x speed' }).click();
  await bar.getByRole('button', { name: 'Play timeline' }).click();
  await expect.poll(sliderValue, { timeout: 3000 }).not.toBe(0);
  await bar.getByRole('button', { name: 'Pause timeline' }).click();
  await capture(page, 'desktop-timeline-scrubbed');

  const lastCall = await page.evaluate(() => {
    const calls = (window as unknown as MockWindow).geoopsTest.calls.filter((call) => call.command === 'query_workspace');
    return calls[calls.length - 1]?.args as { scope?: { filter?: { startInclusive?: string; endExclusive?: string } } };
  });
  expect(lastCall?.scope?.filter?.startInclusive).toBeTruthy();
  expect(lastCall?.scope?.filter?.endExclusive).toBeTruthy();

  await bar.getByRole('button', { name: 'Close timeline playback' }).click();
  await expect(bar).toBeHidden();
  await expect(page.getByRole('definition').first()).toHaveText('2,000');
});
