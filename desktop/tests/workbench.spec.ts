import { mkdirSync } from 'node:fs';
import { join } from 'node:path';
import { expect, test, type Page } from '@playwright/test';
import { mockDesktop, type MockWindow } from './bridge';

const ui = (page: Page) => ({
  form: page.getByRole('form', { name: 'Workspace filters' }),
  totals: page.getByRole('definition').first(),
  table: page.getByRole('table', { name: 'Activity records' }),
  map: page.getByRole('region', { name: 'Activity map', exact: true }),
  network: page.getByRole('region', { name: 'Network', exact: true }),
});

const screenshot = async (page: Page, name: string) => {
  const directory = process.env.GEOOPS_CAPTURE;
  if (!directory) return;
  mkdirSync(directory, { recursive: true });
  await page.screenshot({ path: join(directory, name + '.png'), fullPage: true, animations: 'disabled' });
};

async function start(page: Page, width = 1440, height = 900) {
  await page.setViewportSize({ width, height });
  await mockDesktop(page);
  await page.goto('/');
  await expect(ui(page).totals).toHaveText('2,000');
  await expect(page.locator('.chart-canvas canvas').first()).toBeVisible();
  await expect(page.locator('#map-widget .maplibregl-canvas')).toBeVisible();
  await expect(page.locator('.map-cluster').first()).toBeVisible();
  await expect(page.locator('#network-widget canvas').first()).toBeVisible();
  await page.waitForTimeout(420);
}

test('browser IPC stand-in: populated workbench reflows and maximizes panels', async ({ page }) => {
  const pageErrors: Error[] = [];
  page.on('pageerror', (error) => pageErrors.push(error));
  await start(page);
  await expect(ui(page).map).toContainText('2,000 activity locations');
  await expect(ui(page).network).toContainText('399 links');
  await expect(ui(page).table.getByRole('row')).toHaveCount(26);
  await screenshot(page, 'browser-1440x900-populated');

  const area = page.getByRole('region', { name: 'Scrollable activity records' });
  const trend = page.locator('[data-chart=trend] canvas');
  const chartNode = await trend.elementHandle();
  const initialCanvasWidth = await trend.evaluate((canvas) => canvas.width);
  await page.setViewportSize({ width: 1920, height: 1080 });
  await expect.poll(() => trend.evaluate((canvas) => canvas.width)).toBeGreaterThan(initialCanvasWidth);
  await expect(page.getByRole('button', { name: 'Next page' })).toBeInViewport();
  await expect.poll(() => page.locator('main').evaluate((element) => element.scrollHeight - element.clientHeight)).toBe(0);
  await screenshot(page, 'browser-1920x1080-populated');

  await page.setViewportSize({ width: 1024, height: 768 });
  await expect(page.getByRole('region', { name: 'Activity trend', exact: true })).toBeVisible();
  await expect(page.getByRole('button', { name: 'Next page' })).toBeInViewport();
  await expect(ui(page).table.getByRole('button', { name: 'Sort by Status' })).toBeInViewport();
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBe(1024);
  await ui(page).map.getByRole('button', { name: 'Fit activity locations' }).click();
  await page.waitForTimeout(380);
  await screenshot(page, 'browser-1024x768-populated');

  await area.evaluate((element) => { element.scrollTop = 123; });
  const tableTop = await area.evaluate((element) => element.getBoundingClientRect().top);
  const headerTop = await ui(page).table.locator('thead th').first().evaluate((element) => element.getBoundingClientRect().top);
  expect(headerTop).toBeCloseTo(tableTop, 0);
  await page.getByRole('button', { name: 'Maximize Activity trend' }).click();
  await expect(ui(page).map).toBeHidden();
  await expect(page.getByRole('heading', { name: 'Records' })).toBeHidden();
  await expect(page.getByRole('button', { name: 'Restore Activity trend' })).toBeVisible();
  await screenshot(page, 'browser-1024x768-maximized-charts');
  await page.keyboard.press('Escape');
  await expect(ui(page).map).toBeVisible();
  await expect.poll(() => area.evaluate((element) => element.scrollTop)).toBe(123);
  expect(await trend.evaluate((canvas, previous) => canvas === previous, chartNode)).toBe(true);
  await page.getByRole('button', { name: 'Maximize Records' }).click();
  await expect(page.getByRole('heading', { name: 'Activity trend' })).toBeHidden();
  await expect(page.getByRole('button', { name: 'Restore Records' })).toBeVisible();
  await screenshot(page, 'browser-1024x768-maximized-records');
  await page.getByRole('button', { name: 'Restore Records' }).click();
  await expect(page.getByRole('heading', { name: 'Activity trend' })).toBeVisible();
  await expect.poll(() => area.evaluate((element) => element.scrollTop)).toBe(123);
  await page.getByRole('button', { name: 'Next page' }).click();
  await expect(page.locator('.record-footer')).toContainText('26–50');
  await expect.poll(() => area.evaluate((element) => element.scrollTop)).toBe(0);

  await page.setViewportSize({ width: 480, height: 820 });
  await expect.poll(() => page.evaluate(() => document.documentElement.scrollWidth)).toBe(480);
  await expect(page.getByRole('heading', { name: 'GeoOps', exact: true })).toBeVisible();
  await expect(page.getByText('Operations workspace')).toHaveCount(0);
  expect(pageErrors).toEqual([]);
});

test('browser IPC stand-in: redundant scope summary removed and unapplied changes stay contextual', async ({ page }) => {
  const pageErrors: Error[] = [];
  page.on('pageerror', (error) => pageErrors.push(error));
  await start(page);
  const { form, totals, map } = ui(page);
  await expect(page.getByRole('group', { name: 'Applied scope' })).toHaveCount(0);
  await expect(page.getByText('1 Jul 2025 to 1 Oct 2025')).toHaveCount(0);
  await expect(page.getByText('Unapplied changes', { exact: true })).toBeHidden();

  await form.getByRole('combobox', { name: 'Category' }).click();
  await page.getByRole('option', { name: 'Inspection' }).click();
  await expect(page.getByText('Unapplied changes', { exact: true })).toBeVisible();
  await expect(totals).toHaveText('2,000');
  await expect(map).toContainText('2,000 activity locations');

  await form.getByRole('combobox', { name: 'Category' }).click();
  await page.getByRole('option', { name: 'All categories' }).click();
  await expect(page.getByText('Unapplied changes', { exact: true })).toBeHidden();

  await form.getByRole('combobox', { name: 'Category' }).click();
  await page.getByRole('option', { name: 'Inspection' }).click();
  await form.getByRole('button', { name: 'Apply filters' }).click();
  await expect.poll(() => totals.textContent()).not.toBe('2,000');
  await expect(page.getByText('Unapplied changes', { exact: true })).toBeHidden();
  await expect(map).not.toContainText('2,000 activity locations');

  await form.getByRole('button', { name: 'Clear filters' }).click();
  await expect(totals).toHaveText('2,000');
  await expect(page.getByText('Unapplied changes', { exact: true })).toBeHidden();
  await expect(page.getByRole('group', { name: 'Applied scope' })).toHaveCount(0);
  expect(pageErrors).toEqual([]);
});

test('browser IPC stand-in: global filters, table-local controls, inspector and empty recovery', async ({ page }) => {
  await start(page);
  const { form, totals, table } = ui(page);
  const trend = page.locator('[data-chart=trend] canvas');
  const chartNode = await trend.elementHandle();
  await form.getByRole('combobox', { name: 'Category' }).click();
  await page.getByRole('option', { name: 'Inspection' }).click();
  await form.getByRole('button', { name: 'Toggle region options' }).click();
  await page.getByRole('option', { name: 'Jakarta Raya' }).click();
  await form.getByRole('button', { name: 'Apply filters' }).click();
  await expect.poll(() => totals.textContent()).not.toBe('2,000');
  const scopedCount = await totals.textContent();
  expect(await trend.evaluate((canvas, previous) => canvas === previous, chartNode)).toBe(true);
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
  await page.getByRole('button', { name: 'Maximize Records' }).click();
  for (const column of ['Region', 'Value']) {
    await table.getByRole('button', { name: `Sort by ${column}` }).click();
    await expect(table.getByRole('columnheader', { name: `Sort by ${column}` })).toHaveAttribute('aria-sort', 'ascending');
  }
  await expect(table.getByRole('row').nth(1)).toContainText('Jakarta Raya');
  await expect(table.locator('td[data-column="value"]').first()).toHaveText(/^\d+ (items|minutes)$/);
  const values = await table.locator('td[data-column="value"]').allTextContents();
  expect(values).toEqual([...values].sort((a, b) => {
    const [aValue, aUnit] = a.split(' ');
    const [bValue, bUnit] = b.split(' ');
    return aUnit.localeCompare(bUnit) || Number(aValue) - Number(bValue);
  }));
  await page.getByRole('button', { name: 'Columns', exact: true }).click();
  await page.getByRole('checkbox', { name: 'Value' }).uncheck();
  await expect(table.getByRole('button', { name: 'Sort by Value' })).toBeHidden();
  await page.getByRole('checkbox', { name: 'Value' }).check();
  await page.keyboard.press('Escape');
  await expect(page.getByRole('button', { name: 'Restore Records' })).toBeVisible();
  await expect(table.getByRole('columnheader', { name: 'Sort by Value' })).toHaveAttribute('aria-sort', 'ascending');
  await page.getByRole('button', { name: 'Restore Records' }).click();
  await table.getByRole('button', { name: 'Sort by Record' }).click();
  await page.getByRole('button', { name: 'Columns', exact: true }).click();
  await page.getByRole('checkbox', { name: 'Value' }).uncheck();
  await page.keyboard.press('Escape');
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
  await expect(page.getByText('No activities match these filters.').first()).toBeVisible();
  await screenshot(page, 'browser-empty');
  await form.getByRole('button', { name: 'Clear filters' }).click();
  await expect(totals).toHaveText('2,000');
  expect(await trend.evaluate((canvas, previous) => canvas === previous, chartNode)).toBe(true);
});

test('browser IPC stand-in: calendar, searchable region, dataset sheet and compact workspace scrolling', async ({ page }) => {
  const pageErrors: Error[] = [];
  page.on('pageerror', (error) => pageErrors.push(error));
  await start(page);
  const { form, totals, table } = ui(page);

  await form.getByRole('button', { name: 'Open from calendar' }).click();
  await page.getByRole('button', { name: /Wednesday, July 2nd, 2025/ }).click();
  await expect(form.getByLabel('From date')).toHaveValue('2025-07-02');
  await expect(page.getByRole('dialog')).toBeHidden();

  await form.getByRole('combobox', { name: 'Region' }).click();
  await page.keyboard.type('Jak');
  await expect(page.getByRole('option', { name: 'Jakarta Raya' })).toBeVisible();
  await expect(page.getByRole('option', { name: 'Bali' })).toBeHidden();
  await page.getByRole('option', { name: 'Jakarta Raya' }).click();
  await expect(form.getByRole('combobox', { name: 'Region' })).toHaveValue('Jakarta Raya');

  await form.getByRole('combobox', { name: 'Category' }).click();
  await page.getByRole('option', { name: 'Inspection' }).click();
  await expect(totals).toHaveText('2,000');

  await form.getByRole('button', { name: 'Apply filters' }).click();
  await expect.poll(() => totals.textContent()).not.toBe('2,000');
  const filter = await page.evaluate(() => {
    const calls = (window as MockWindow).geoopsTest.calls;
    const call = [...calls].reverse().find(({ command }) => command === 'query_workspace');
    return (call?.args.scope as { filter: unknown } | undefined)?.filter;
  });
  expect(filter).toEqual({ startInclusive: '2025-07-02', endExclusive: '2025-10-02', categories: ['inspection'], regionCodes: ['ID-JK'] });
  await screenshot(page, 'browser-1440x900-filtered');

  const row = table.getByRole('button', { name: /^Open record/ }).first();
  await row.click();
  await expect(page.getByRole('complementary', { name: 'Activity details' })).toBeVisible();
  await screenshot(page, 'browser-1440x900-inspector');
  await page.getByRole('button', { name: 'Close record inspector' }).click();
  await expect(row).toBeFocused();

  const datasetButton = page.getByRole('button', { name: 'Synthetic dataset details', exact: true });
  await datasetButton.click();
  const sheet = page.getByRole('dialog', { name: 'Dataset details' });
  await expect(sheet).toContainText('Indonesia facility operations');
  await screenshot(page, 'browser-1440x900-dataset');
  await page.keyboard.press('Escape');
  await expect(sheet).toBeHidden();
  await expect(datasetButton).toBeFocused();

  for (const id of ['trend', 'categories']) {
    const chartData = page.locator(`#${id}-widget`).getByRole('button', { name: 'Chart data' });
    await chartData.click();
    await expect(page.getByRole('dialog', { name: 'Chart data' }).getByRole('table')).toHaveCount(2);
    await page.keyboard.press('Escape');
    await expect(page.getByRole('dialog', { name: 'Chart data' })).toBeHidden();
    await expect(chartData).toBeFocused();
  }

  await page.setViewportSize({ width: 480, height: 820 });
  await expect.poll(() => page.evaluate(() => document.documentElement.scrollWidth)).toBe(480);
  const main = page.locator('main');
  await expect.poll(() => main.evaluate((element) => element.scrollHeight > element.clientHeight)).toBe(true);
  await page.getByRole('heading', { name: 'Records' }).scrollIntoViewIfNeeded();
  await expect(page.getByRole('region', { name: 'Scrollable activity records' })).toBeVisible();
  await expect.poll(() => page.getByRole('region', { name: 'Scrollable activity records' }).evaluate(
    (element) => element.scrollWidth > element.clientWidth,
  )).toBe(true);
  expect(pageErrors).toEqual([]);
});

test('browser IPC stand-in: header keeps primary actions direct and groups file actions when narrow', async ({ page }) => {
  const pageErrors: Error[] = [];
  page.on('pageerror', (error) => pageErrors.push(error));
  await start(page);
  const header = page.getByRole('banner');
  const appearance = header.getByRole('button', { name: 'Appearance', exact: true });
  await expect(header.getByRole('button', { name: 'Import data', exact: true })).toBeVisible();
  await expect(header.getByRole('button', { name: 'Export CSV', exact: true })).toBeVisible();
  await expect(header.getByRole('button', { name: 'Files', exact: true })).toHaveCount(0);
  await expect(header).toContainText('Synthetic dataset');
  await expect(header).not.toContainText('Indonesia facility operations');
  await screenshot(page, 'browser-1440x900-header');

  await appearance.focus();
  await page.keyboard.press('Enter');
  const appearanceMenu = page.getByRole('menu');
  const systemMode = appearanceMenu.getByRole('menuitemradio', { name: 'System', exact: true });
  const lightMode = appearanceMenu.getByRole('menuitemradio', { name: 'Light', exact: true });
  await expect(systemMode).toHaveAttribute('aria-checked', 'true');
  await expect(systemMode).toBeFocused();
  await page.keyboard.press('ArrowDown');
  await expect(lightMode).toBeFocused();
  await page.keyboard.press('Enter');
  await expect.poll(() => page.evaluate(() => localStorage.getItem('geoops.theme'))).toBe('light');
  await expect(appearance).toBeFocused();
  await appearance.click();
  await expect(appearanceMenu.getByRole('menuitemradio', { name: 'Light', exact: true })).toHaveAttribute('aria-checked', 'true');
  await page.keyboard.press('Escape');
  await expect(appearance).toBeFocused();

  await header.getByRole('button', { name: 'Synthetic dataset details', exact: true }).click();
  await expect(page.getByRole('dialog', { name: 'Dataset details' })).toContainText('Indonesia facility operations');
  await page.keyboard.press('Escape');

  await page.setViewportSize({ width: 600, height: 820 });
  const files = header.getByRole('button', { name: 'Files', exact: true });
  await expect(files).toBeVisible();
  await expect(header.getByRole('button', { name: 'Import data', exact: true })).toHaveCount(0);
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBe(600);
  await screenshot(page, 'browser-600x820-header');
  await files.focus();
  await page.keyboard.press('Enter');
  const filesMenu = page.getByRole('menu');
  await screenshot(page, 'browser-600x820-files-menu');
  const importItem = filesMenu.getByRole('menuitem', { name: 'Import data', exact: true });
  const exportItem = filesMenu.getByRole('menuitem', { name: 'Export CSV', exact: true });
  await expect(importItem).toBeVisible();
  await expect(importItem).toBeFocused();
  await expect(exportItem).toBeEnabled();
  await page.keyboard.press('Enter');
  const preview = page.getByRole('dialog', { name: 'Import preview' });
  await expect(preview).toContainText('36');
  await page.setViewportSize({ width: 1024, height: 768 });
  await page.keyboard.press('Escape');
  await expect(header.getByRole('button', { name: 'Import data', exact: true })).toBeFocused();

  await page.setViewportSize({ width: 600, height: 820 });
  await expect(files).toBeVisible();
  await files.click();
  await expect(filesMenu.getByRole('menuitem', { name: 'Export CSV', exact: true })).toBeVisible();
  await filesMenu.getByRole('menuitem', { name: 'Export CSV', exact: true }).click();
  await expect(page.getByText('Saved 2,000 activities to CSV.')).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBe(600);
  await page.setViewportSize({ width: 480, height: 820 });
  await expect(files).toBeVisible();
  await expect(header.getByRole('heading', { name: 'GeoOps', exact: true })).toBeVisible();
  await expect(header).not.toContainText('Operations workspace');
  await screenshot(page, 'browser-480x820-header');
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBe(480);
  expect(pageErrors).toEqual([]);
})

test('browser IPC stand-in: failure recovery, native adapters, import preview and chart image bytes', async ({ page }) => {
  await page.setViewportSize({ width: 1024, height: 768 });
  await mockDesktop(page, true);
  await page.goto('/');
  await expect(page.getByText('Loading workspace…')).toBeVisible();
  await screenshot(page, 'browser-loading');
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

  await page.locator('#trend-widget').getByRole('button', { name: 'Chart data' }).click();
  await expect(page.getByRole('dialog', { name: 'Chart data' }).getByRole('table')).toHaveCount(2);
  await page.getByRole('button', { name: 'Close Chart data' }).click();
  await page.getByRole('button', { name: 'Save trend PNG' }).click();
  await expect(page.getByText('Chart saved as PNG.')).toBeVisible();
  await page.getByRole('button', { name: 'Save category PNG' }).click();
  const imageCalls = await page.evaluate(() => (window as MockWindow).geoopsTest.calls
    .filter(({ command }) => command === 'save_chart_png').map(({ args }) => {
      const bytes = args.bytes as number[];
      const header = new DataView(Uint8Array.from(bytes.slice(0, 24)).buffer);
      const surface = document.querySelector(`#${args.chart as string}-widget .chart-canvas`)!;
      return {
        chart: args.chart, signature: bytes.slice(0, 8),
        width: header.getUint32(16), height: header.getUint32(20),
        expectedWidth: surface.clientWidth * 2, expectedHeight: (surface.clientHeight + 32) * 2,
      };
    }));
  expect(imageCalls.map(({ chart }) => chart)).toEqual(['trend', 'categories']);
  for (const image of imageCalls) {
    expect(image.signature).toEqual([137, 80, 78, 71, 13, 10, 26, 10]);
    expect(image.width).toBe(image.expectedWidth);
    expect(image.height).toBe(image.expectedHeight);
  }

  await page.getByRole('button', { name: 'Export CSV' }).click();
  await expect(page.getByText('Saved 36 activities to CSV.')).toBeVisible();
  await page.getByRole('button', { name: 'Synthetic dataset details', exact: true }).click();
  await expect(page.getByRole('dialog', { name: 'Dataset details' })).toContainText('WIB');
  await page.getByRole('button', { name: 'Restore bundled demo' }).click();
  await expect(totals).toHaveText('2,000');
});
