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

async function openComparison(page: Page) {
  await page.setViewportSize({ width: 1440, height: 900 });
  await mockDesktop(page);
  await page.goto('/');
  await expect(page.getByRole('definition').first()).toHaveText('2,000');
  await page.getByRole('button', { name: 'Compare', exact: true }).click();
  await expect(page.getByRole('dialog')).toBeVisible();
}

test('desktop comparison supports periods, regions, zero baselines and responsive layout', async ({ page }) => {
  await openComparison(page);
  const dialog = page.getByRole('dialog');
  await dialog.getByRole('button', { name: 'Compare', exact: true }).click();
  await expect(dialog.getByRole('heading', { name: 'Cohort A', exact: true })).toBeVisible();
  await expect(dialog.getByRole('listitem')).toHaveCount(4);
  await expect(dialog.getByRole('table').first()).toBeVisible();
  await expect(dialog.locator('[data-chart=comparison] canvas')).toBeVisible();
  await capture(page, 'desktop-comparison-periods');

  // Independent period selection that yields zero on one side.
  await dialog.getByLabel('Cohort B from date').fill('2030-01-01');
  await dialog.getByLabel('Cohort B through date').fill('2030-01-31');
  await dialog.getByRole('button', { name: 'Compare', exact: true }).click();
  await expect(dialog.getByText('No activities in this cohort for the selected filters.')).toBeVisible();
  await expect(dialog.getByRole('listitem').first().getByText(/baseline 0/)).toBeVisible();

  // Region comparison uses the current date/category filter and independent region choices.
  await dialog.getByRole('button', { name: 'Regions', exact: true }).click();
  await dialog.getByRole('combobox', { name: 'Cohort A region' }).click();
  await page.getByRole('option', { name: 'Jakarta Raya', exact: true }).click();
  await dialog.getByRole('combobox', { name: 'Cohort B region' }).click();
  await page.getByRole('option', { name: 'Jawa Barat', exact: true }).click();
  await dialog.getByRole('button', { name: 'Compare', exact: true }).click();
  await expect(dialog.getByRole('region', { name: 'Cohort A summary' })).toContainText('Jakarta Raya');
  await expect(dialog.getByRole('region', { name: 'Cohort B summary' })).toContainText('Jawa Barat');
  await expect(dialog.locator('[data-chart=comparison] canvas')).toBeVisible();
  await capture(page, 'desktop-comparison-regions');

  await page.getByRole('button', { name: 'Close Compare cohorts' }).click();
  await page.getByRole('button', { name: 'Appearance', exact: true }).click();
  await page.getByRole('menuitemradio', { name: 'Dark', exact: true }).click();
  await page.getByRole('button', { name: 'Compare', exact: true }).click();
  const darkDialog = page.getByRole('dialog');
  await darkDialog.getByRole('button', { name: 'Regions', exact: true }).click();
  await darkDialog.getByRole('button', { name: 'Compare', exact: true }).click();
  await expect(darkDialog.locator('[data-chart=comparison] canvas')).toBeVisible();
  await page.waitForTimeout(300);
  await capture(page, 'desktop-comparison-regions-dark');

  await page.setViewportSize({ width: 1024, height: 768 });
  await expect(darkDialog).toBeInViewport();
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBe(1024);
});
