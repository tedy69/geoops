import { mkdirSync } from 'node:fs';
import { expect, test, type Page } from '@playwright/test';
import { mockDesktop, type MockWindow } from './bridge';

const ui = (page: Page) => ({
  form: page.getByRole('form', { name: 'Workspace filters' }),
  totals: page.getByRole('definition').first(),
  table: page.getByRole('table', { name: 'Activity records' }),
  map: page.getByRole('region', { name: 'Map' }),
  network: page.getByRole('region', { name: 'Network' }),
});

const screenshot = async (page: Page, name: string) => {
  if (!process.env.GEOOPS_CAPTURE) return;
  mkdirSync('../docs/screenshots/phase-03', { recursive: true });
  await page.screenshot({ path: '../docs/screenshots/phase-03/' + name + '.png', fullPage: true, animations: 'disabled' });
};

async function start(page: Page, width = 1440, height = 900) {
  await page.setViewportSize({ width, height });
  await mockDesktop(page);
  await page.goto('/');
  await expect(ui(page).totals).toHaveText('2,000');
  await expect(page.locator('.chart-canvas canvas').first()).toBeVisible();
}

test('browser IPC stand-in: populated workbench reflows and maximizes panels', async ({ page }) => {
  const pageErrors: Error[] = [];
  page.on('pageerror', (error) => pageErrors.push(error));
  await start(page);
  await expect(ui(page).map).toContainText('2,000 activity locations');
  await expect(ui(page).network).toContainText('399 links');
  await expect(ui(page).table.getByRole('row')).toHaveCount(26);
  await screenshot(page, 'browser-1440x900-populated');

  await page.setViewportSize({ width: 1024, height: 768 });
  await expect(page.getByRole('region', { name: 'Charts' })).toBeVisible();
  await expect(page.getByRole('button', { name: 'Next page' })).toBeInViewport();
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBe(1024);
  await screenshot(page, 'browser-1024x768-populated');

  await page.getByRole('button', { name: 'Maximize charts' }).click();
  await expect(ui(page).map).toBeHidden();
  await expect(page.getByRole('heading', { name: 'Records' })).toBeHidden();
  await page.keyboard.press('Escape');
  await expect(ui(page).map).toBeVisible();
  await page.getByRole('button', { name: 'Maximize records' }).click();
  await expect(page.getByRole('heading', { name: 'Charts' })).toBeHidden();
  await page.getByRole('button', { name: 'Restore records' }).click();
  await expect(page.getByRole('heading', { name: 'Charts' })).toBeVisible();

  await page.setViewportSize({ width: 480, height: 820 });
  await expect.poll(() => page.evaluate(() => document.documentElement.scrollWidth)).toBe(480);
  await expect(page.getByRole('heading', { name: 'Operations workspace' })).toBeVisible();
  expect(pageErrors).toEqual([]);
});

test('browser IPC stand-in: global filters, table-local controls, inspector and empty recovery', async ({ page }) => {
  await start(page);
  const { form, totals, table } = ui(page);
  await form.getByLabel('Category').selectOption('inspection');
  await form.getByLabel('Region').selectOption('ID-JK');
  await form.getByRole('button', { name: 'Apply filters' }).click();
  await expect.poll(() => totals.textContent()).not.toBe('2,000');
  const scopedCount = await totals.textContent();
  for (const column of ['Date (WIB)', 'Asset', 'Category', 'Status']) {
    await table.getByRole('button', { name: 'Sort by ' + column }).click();
    await expect(table.getByRole('columnheader', { name: 'Sort by ' + column })).toHaveAttribute('aria-sort', 'ascending');
  }
  await page.getByRole('button', { name: 'Sort by Record' }).click();
  await expect(table.getByRole('columnheader', { name: 'Sort by Record' })).toHaveAttribute('aria-sort', 'ascending');
  await page.getByRole('button', { name: 'Next page' }).click();
  await expect(page.locator('.record-footer')).toContainText('26–');
  await page.getByRole('button', { name: 'Previous page' }).click();
  await expect(page.locator('.record-footer')).toContainText('1–25');
  const row = table.getByRole('button', { name: /^Open record/ }).first();
  await row.focus();
  await page.keyboard.press('Enter');
  await expect(page.getByRole('complementary', { name: 'Activity details' })).toContainText('WIB');
  await page.getByRole('button', { name: 'View asset' }).click();
  await expect(page.getByRole('complementary', { name: 'Asset details' })).toContainText('Facility');
  await page.getByRole('button', { name: 'Back to record' }).click();
  await expect(page.getByRole('complementary', { name: 'Activity details' })).toBeVisible();
  await page.getByRole('button', { name: 'Close record inspector' }).click();
  await expect(row).toBeFocused();

  await page.getByRole('searchbox', { name: 'Search records' }).fill('zero-matches');
  await expect(page.getByText('No records match this search.')).toBeVisible();
  await expect(totals).toHaveText(scopedCount!);
  await page.getByRole('button', { name: 'Clear record search' }).click();
  await expect(row).toBeVisible();

  await form.getByLabel('From date').fill('2030-06-02');
  await form.getByLabel('Through date').fill('2030-06-01');
  await form.getByRole('button', { name: 'Apply filters' }).click();
  await expect(page.getByRole('alert')).toContainText('on or after');
  await form.getByLabel('Through date').fill('2030-06-03');
  await form.getByRole('button', { name: 'Apply filters' }).click();
  await expect(totals).toHaveText('0');
  await expect(page.getByText('No activities match these filters.')).toBeVisible();
  await screenshot(page, 'browser-empty');
  await form.getByRole('button', { name: 'Clear filters' }).click();
  await expect(totals).toHaveText('2,000');
});

test('browser IPC stand-in: failure recovery, native adapters, import preview and chart image bytes', async ({ page }) => {
  await page.setViewportSize({ width: 1024, height: 768 });
  await mockDesktop(page, true);
  await page.goto('/');
  await expect(page.getByText('Loading workspace…')).toBeVisible();
  await expect(page.getByRole('alert')).toContainText('could not load');
  await screenshot(page, 'browser-load-error');
  await page.getByRole('button', { name: 'Retry workspace' }).click();
  const { totals } = ui(page);
  await expect(totals).toHaveText('2,000');

  const open = page.getByRole('button', { name: 'Import data' });
  await page.evaluate(() => { (window as MockWindow).geoopsTest.importMode = 'cancel'; });
  await open.click();
  await expect(page.getByText('Import cancelled.')).toBeVisible();
  await page.evaluate(() => { (window as MockWindow).geoopsTest.importMode = 'invalid'; });
  await open.click();
  await expect(page.getByRole('alert')).toContainText('19 CSV columns');
  await expect(totals).toHaveText('2,000');
  await page.getByRole('button', { name: 'Dismiss message' }).click();
  await page.evaluate(() => { (window as MockWindow).geoopsTest.importMode = 'valid'; });
  await open.click();
  const preview = page.getByRole('dialog', { name: 'Import preview' });
  await expect(preview).toContainText('36');
  await page.keyboard.press('Escape');
  await expect(preview).toBeHidden();
  await expect(open).toBeFocused();
  await open.click();
  await preview.getByRole('button', { name: 'Apply import' }).click();
  await expect(totals).toHaveText('36');

  await page.getByRole('button', { name: 'Chart data' }).click();
  await expect(page.getByRole('dialog', { name: 'Chart data' }).getByRole('table')).toHaveCount(2);
  await page.getByRole('button', { name: 'Close Chart data' }).click();
  await page.getByRole('button', { name: 'Save trend PNG' }).click();
  await expect(page.getByText('Chart saved as PNG.')).toBeVisible();
  await page.getByRole('button', { name: 'Save category PNG' }).click();
  const imageCalls = await page.evaluate(() => (window as MockWindow).geoopsTest.calls
    .filter(({ command }) => command === 'save_chart_png').map(({ args }) => ({ chart: args.chart, bytes: (args.bytes as number[]).slice(0, 8) })));
  expect(imageCalls).toEqual(['trend', 'categories'].map((chart) => ({ chart, bytes: [137, 80, 78, 71, 13, 10, 26, 10] })));

  await page.getByRole('button', { name: 'Export CSV' }).click();
  await expect(page.getByText('Saved 36 activities to CSV.')).toBeVisible();
  await page.getByRole('button', { name: 'Dataset details' }).click();
  await expect(page.getByRole('dialog', { name: 'Dataset details' })).toContainText('WIB');
  await page.getByRole('button', { name: 'Restore bundled demo' }).click();
  await expect(totals).toHaveText('2,000');
});
