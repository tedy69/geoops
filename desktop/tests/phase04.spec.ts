import { mkdirSync } from 'node:fs';
import { join } from 'node:path';
import { expect, test, type Page } from '@playwright/test';
import { mockDesktop, type MockWindow } from './bridge';

type WorkerLifecycle = { blobCreated: number; blobTerminated: number };
type LifecycleWindow = Window & { __geoopsWorkerLifecycle?: WorkerLifecycle };

const screenshot = async (page: Page, name: string) => {
  const directory = process.env.GEOOPS_CAPTURE;
  if (!directory) return;
  mkdirSync(directory, { recursive: true });
  await page.screenshot({ path: join(directory, name + '.png'), fullPage: true, animations: 'disabled' });
};

const ui = (page: Page) => ({
  form: page.getByRole('form', { name: 'Workspace filters' }),
  totals: page.getByRole('definition').first(),
  map: page.getByRole('region', { name: 'Activity map', exact: true }),
  network: page.getByRole('region', { name: 'Network', exact: true }),
  mapCanvas: page.locator('#map-widget .maplibregl-canvas'),
  networkCanvas: page.locator('#network-widget canvas').first(),
});

async function trackWorkers(page: Page) {
  await page.addInitScript(() => {
    const Original = window.Worker;
    const lifecycle: WorkerLifecycle = { blobCreated: 0, blobTerminated: 0 };
    (window as LifecycleWindow).__geoopsWorkerLifecycle = lifecycle;
    window.Worker = class extends Original {
      private readonly blobWorker: boolean;
      constructor(url: string | URL, options?: WorkerOptions) {
        super(url, options);
        this.blobWorker = String(url).startsWith('blob:');
        if (this.blobWorker) lifecycle.blobCreated += 1;
      }
      override terminate() {
        if (this.blobWorker) lifecycle.blobTerminated += 1;
        super.terminate();
      }
    };
  });
}

async function start(page: Page, options: { width?: number; height?: number; trackWorkers?: boolean } = {}) {
  await page.setViewportSize({ width: options.width ?? 1440, height: options.height ?? 900 });
  if (options.trackWorkers) await trackWorkers(page);
  await mockDesktop(page);
  await page.goto('/');
  await expect(ui(page).totals).toHaveText('2,000');
  await expect(ui(page).mapCanvas).toBeVisible();
  await expect(page.locator('.map-cluster').first()).toBeVisible();
  await expect(ui(page).networkCanvas).toBeVisible();
  await page.waitForTimeout(450);
}

test('desktop map layers, cluster expansion, marker selection and scope update', async ({ page }) => {
  const pageErrors: Error[] = [];
  page.on('pageerror', (error) => pageErrors.push(error));
  await start(page);
  const { form, totals, map, mapCanvas } = ui(page);

  await expect(map).toContainText('2,000 activity locations');
  await expect(map).toContainText('Boundaries: Made with Natural Earth.');
  await expect(map.getByLabel('Map legend')).toContainText('Cluster of activities');
  await expect(map.getByLabel('Map legend')).toContainText('Single activity');
  const mapNode = await mapCanvas.elementHandle();
  const initialClusters = await page.locator('.map-cluster').count();
  expect(initialClusters).toBeGreaterThan(0);

  await map.getByRole('button', { name: 'Density' }).click();
  await expect(map.getByRole('button', { name: 'Density' })).toHaveAttribute('aria-pressed', 'true');
  await expect(map.getByLabel('Map legend')).toContainText('Relative activity density');
  await expect(map.getByLabel('Map legend')).toContainText('Low');
  await expect(map.getByLabel('Map legend')).toContainText('High');
  await expect.poll(() => page.locator('.map-cluster').count()).toBe(0);
  expect(await mapCanvas.evaluate((element, previous) => element === previous, mapNode)).toBe(true);
  await screenshot(page, 'browser-1440x900-map-density');

  await map.getByRole('button', { name: 'Regions' }).click();
  await expect(map.getByLabel('Map legend')).toContainText('Activities by region');
  await expect(map.getByLabel('Map legend')).toContainText('160 to 163');
  await expect(map.getByLabel('Map legend')).toContainText('0');
  expect(await mapCanvas.evaluate((element, previous) => element === previous, mapNode)).toBe(true);
  await screenshot(page, 'browser-1440x900-map-regions');

  await map.getByRole('button', { name: 'Markers' }).click();
  await expect.poll(() => page.locator('.map-cluster').count()).toBe(initialClusters);
  await page.locator('.map-cluster').first().click();
  await expect.poll(() => page.locator('.map-cluster').count(), { timeout: 8000 }).toBeGreaterThan(initialClusters);
  await map.getByRole('button', { name: 'Fit activity locations' }).click();
  await page.waitForTimeout(420);
  await screenshot(page, 'browser-1440x900-map-cluster-expanded');

  await page.getByRole('button', { name: /^Open record EV-240$/ }).click();
  const popup = map.getByLabel('Activity map details');
  await expect(popup).toBeVisible();
  await expect(popup).toContainText('EV-240');
  await expect(popup).toContainText('Backup unit 40');
  await expect(popup).toContainText('WIB');
  await expect(page.getByRole('complementary', { name: 'Activity details' })).toBeVisible();
  await screenshot(page, 'browser-1440x900-map-detail');
  await map.getByRole('button', { name: 'Close map popup' }).click();
  await expect(popup).toBeHidden();
  await expect(page.getByRole('complementary', { name: 'Activity details' })).toBeHidden();

  await form.getByLabel('From date').fill('2025-09-23');
  await form.getByLabel('Through date').fill('2025-09-23');
  await form.getByRole('combobox', { name: 'Category' }).click();
  await page.getByRole('option', { name: 'Inspection' }).click();
  await form.getByRole('combobox', { name: 'Region' }).click();
  await page.keyboard.type('Yogyakarta');
  await page.getByRole('option', { name: 'Yogyakarta' }).click();
  await form.getByRole('button', { name: 'Apply filters' }).click();
  await expect(totals).toHaveText('1');
  await expect.poll(() => page.locator('.map-cluster').count()).toBe(0);
  await map.getByRole('button', { name: 'Fit activity locations' }).click();
  await page.waitForTimeout(600);
  const canvasBox = await mapCanvas.boundingBox();
  expect(canvasBox).not.toBeNull();
  await mapCanvas.click({ position: { x: canvasBox!.width / 2, y: canvasBox!.height / 2 } });
  const markerPopup = map.getByLabel('Activity map details');
  await expect(markerPopup).toBeVisible();
  await expect(markerPopup).toContainText('EV-4');
  await expect(page.getByRole('complementary', { name: 'Activity details' })).toContainText('EV-4');
  await screenshot(page, 'browser-1440x900-map-marker-detail');
  await map.getByRole('button', { name: 'Close map popup' }).click();
  await map.getByRole('button', { name: 'Zoom in', exact: true }).click();
  await page.waitForTimeout(220);
  const center = { x: canvasBox!.x + canvasBox!.width / 2, y: canvasBox!.y + canvasBox!.height / 2 };
  await page.mouse.move(center.x - 72, center.y);
  await page.mouse.down();
  await page.mouse.move(center.x - 32, center.y, { steps: 6 });
  await page.mouse.up();
  await page.waitForTimeout(600);
  await page.getByRole('button', { name: 'Open record EV-4', exact: true }).click();
  const markerOffset = () => markerPopup.evaluate((popup) => {
    const stage = popup.closest<HTMLElement>('.map-stage')!;
    return Number.parseFloat((popup as HTMLElement).style.left) - stage.clientWidth / 2;
  });
  const offset = await markerOffset();
  expect(Math.abs(offset)).toBeGreaterThan(24);
  await map.getByRole('button', { name: 'Maximize Activity map' }).click();
  await expect.poll(markerOffset).toBeCloseTo(offset, 0);
  await map.getByRole('button', { name: 'Restore Activity map' }).click();
  await expect.poll(markerOffset).toBeCloseTo(offset, 0);
  await map.getByRole('button', { name: 'Zoom out', exact: true }).click();
  await expect.poll(markerOffset).not.toBeCloseTo(offset, 0);
  await map.getByRole('button', { name: 'Close map popup' }).click();
  await map.getByRole('button', { name: 'Fit activity locations' }).click();
  expect(await mapCanvas.evaluate((element, previous) => element === previous, mapNode)).toBe(true);
  await form.getByRole('button', { name: 'Clear filters' }).click();
  await expect(totals).toHaveText('2,000');

  await form.getByLabel('From date').fill('2030-06-01');
  await form.getByLabel('Through date').fill('2030-06-01');
  await form.getByRole('button', { name: 'Apply filters' }).click();
  await expect(totals).toHaveText('0');
  await expect(map.getByRole('status')).toContainText('No activities match these filters.');
  await expect(ui(page).network.getByRole('status')).toContainText('No entities in this scope.');
  await screenshot(page, 'browser-1440x900-map-network-empty');
  await map.getByRole('button', { name: 'Clear filters' }).click();
  await expect(totals).toHaveText('2,000');
  await expect(page.locator('.map-cluster').first()).toBeVisible();
  expect(pageErrors).toEqual([]);
});

test('desktop network search, neighbor inspector, filter updates and isolated dataset', async ({ page }) => {
  const pageErrors: Error[] = [];
  page.on('pageerror', (error) => pageErrors.push(error));
  await start(page, { trackWorkers: true });
  const { form, totals, network, networkCanvas } = ui(page);
  const networkNode = await networkCanvas.elementHandle();

  await expect(network).toContainText('224 entities');
  await expect(network).toContainText('399 links');
  await expect(network.getByLabel('Network legend')).toContainText('Asset');
  await expect(network.getByLabel('Network legend')).toContainText('Facility');
  await expect(network.getByLabel('Network legend')).toContainText('Shared service');
  await expect(network.getByLabel('Network legend')).toContainText('Coordination');

  const search = network.getByRole('combobox', { name: 'Find node' });
  await search.fill('Jakarta service hub 1');
  const results = page.getByRole('listbox', { name: 'Node search results' }).getByRole('option');
  await expect(results).toHaveCount(1);
  await expect(results.first()).toContainText('Facility F-1');
  await screenshot(page, 'browser-1440x900-network-search');
  await results.first().click();
  const inspector = network.getByRole('complementary', { name: 'Network node details' });
  await expect(inspector).toBeVisible();
  await expect(inspector).toContainText('Jakarta service hub 1');
  await expect(inspector).toContainText('Degree');
  await expect(inspector).toContainText('9');
  await expect(inspector).toContainText('Component');
  await expect(inspector).toContainText('224 entities');
  await expect(inspector).toContainText('Connections (9)');
  await expect(inspector).toContainText('Power cabinet 1');
  await expect(inspector).toContainText('Asset A-1');
  await expect(page.getByRole('complementary', { name: 'Facility details' })).toContainText('Jakarta service hub 1');
  await screenshot(page, 'browser-1440x900-network-selected');
  const calls = await page.evaluate(() => (window as MockWindow).geoopsTest.calls.map(({ command }) => command));
  expect(calls).toEqual(expect.arrayContaining(['get_record_detail', 'get_node_detail']));

  await inspector.getByRole('button', { name: /^Power cabinet 1\s+Asset A-1$/ }).click();
  await expect(inspector).toContainText('Asset A-1');
  await expect(inspector).toContainText('Connections (2)');
  await expect(inspector).toContainText('Jakarta service hub 1');
  await expect(page.getByRole('complementary', { name: 'Asset details' })).toContainText('Power cabinet 1');

  await form.getByRole('combobox', { name: 'Category' }).click();
  await page.getByRole('option', { name: 'Inspection' }).click();
  await form.getByRole('combobox', { name: 'Region' }).click();
  await page.keyboard.type('Bali');
  await page.getByRole('option', { name: 'Bali' }).click();
  await form.getByRole('button', { name: 'Apply filters' }).click();
  await expect.poll(() => totals.textContent()).not.toBe('2,000');
  await expect(inspector).toBeHidden();
  await expect(page.getByRole('complementary', { name: 'Asset details' })).toBeHidden();
  await expect(network).not.toContainText('224 entities');
  await expect(networkCanvas).toBeVisible();
  expect(await networkCanvas.evaluate((element, previous) => element === previous, networkNode)).toBe(true);
  await expect(ui(page).map).toBeVisible();
  await form.getByRole('button', { name: 'Clear filters' }).click();
  await expect(totals).toHaveText('2,000');
  await expect(network).toContainText('224 entities');

  await network.getByRole('button', { name: 'Zoom network in' }).click();
  await network.getByRole('button', { name: 'Zoom network out' }).click();
  await network.getByRole('button', { name: 'Fit network to view' }).click();
  expect(await networkCanvas.evaluate((element, previous) => element === previous, networkNode)).toBe(true);

  await page.evaluate(() => { (window as MockWindow).geoopsTest.importMode = 'isolated'; });
  await page.getByRole('button', { name: 'Import data' }).click();
  const preview = page.getByRole('dialog', { name: 'Import preview' });
  await expect(preview).toContainText('36');
  await preview.getByRole('button', { name: 'Apply import' }).click();
  await expect(totals).toHaveText('36');
  await expect(network).toContainText('18 entities');
  await expect(network).toContainText('0 links');
  await expect(network.getByRole('status')).toContainText('No explicit links in this scope.');
  await expect(networkCanvas).toBeVisible();
  await expect(page.locator('.map-cluster').first()).toBeVisible();
  await screenshot(page, 'browser-1440x900-network-isolated');
  expect(await page.evaluate(() => (window as LifecycleWindow).__geoopsWorkerLifecycle?.blobCreated)).toBe(0);
  await page.evaluate(() => { (window as MockWindow).geoopsTest.importMode = 'coordination'; });
  await page.getByRole('button', { name: 'Import data' }).click();
  await preview.getByRole('button', { name: 'Apply import' }).click();
  await expect(network.getByText('No explicit links in this scope.')).toBeHidden();
  await expect(networkCanvas).toBeVisible();
  await expect.poll(() => page.evaluate(() => (window as LifecycleWindow).__geoopsWorkerLifecycle?.blobTerminated ?? 0))
    .toBeGreaterThanOrEqual(1);
  const lifecycle = await page.evaluate(() => (window as LifecycleWindow).__geoopsWorkerLifecycle);
  expect(lifecycle?.blobTerminated).toBe(lifecycle?.blobCreated);
  await network.getByRole('button', { name: 'Maximize Network' }).click();
  await network.getByRole('button', { name: 'Restore Network' }).click();
  expect(await page.evaluate(() => (window as LifecycleWindow).__geoopsWorkerLifecycle)).toEqual(lifecycle);
  expect(pageErrors).toEqual([]);
});

test('benchmark dataset smoke run keeps all four panels responsive', async ({ page }) => {
  test.setTimeout(60_000);
  const pageErrors: Error[] = [];
  page.on('pageerror', (error) => pageErrors.push(error.message));
  await page.setViewportSize({ width: 1440, height: 900 });
  await mockDesktop(page, false, 'benchmark');
  await page.goto('/');
  const { totals, map, network, mapCanvas, networkCanvas } = ui(page);
  await expect(totals).toHaveText('12,000');
  await expect(network).toContainText('1,284 entities');
  await expect(network).toContainText('2,399 links');
  await expect(mapCanvas).toBeVisible();
  await expect(networkCanvas).toBeVisible();
  await expect(map).toContainText('12,000 activity locations');
  await expect(page.locator('.map-cluster').first()).toBeVisible({ timeout: 15_000 });
  await page.waitForTimeout(800);
  await map.getByRole('button', { name: 'Density' }).click();
  await expect(map.getByLabel('Map legend')).toContainText('Relative activity density');
  await map.getByRole('button', { name: 'Markers' }).click();
  const search = network.getByRole('combobox', { name: 'Find node' });
  await search.fill('Backup unit 1200');
  await expect(page.getByRole('option', { name: /Backup unit 1200/ })).toBeVisible({ timeout: 10_000 });
  await screenshot(page, 'browser-1440x900-benchmark-smoke');
  expect(pageErrors).toEqual([]);
});

test('widget fullscreen and 1280x800 viewport', async ({ page }) => {
  const pageErrors: Error[] = [];
  page.on('pageerror', (error) => pageErrors.push(error.message));
  await start(page, { width: 1280, height: 800 });
  const { map, network } = ui(page);
  await expect(map).toBeVisible();
  await expect(network).toBeVisible();
  await screenshot(page, 'browser-1280x800-populated');

  const mapBox = await page.locator('#map-widget').boundingBox();
  const mapCanvasBox = await ui(page).mapCanvas.boundingBox();
  await map.getByRole('button', { name: 'Maximize Activity map' }).click();
  await expect(network).toBeHidden();
  await expect(page.getByRole('region', { name: 'Records', exact: true })).toBeHidden();
  const fullMapBox = await page.locator('#map-widget').boundingBox();
  expect(fullMapBox!.height).toBeGreaterThan(mapBox!.height * 1.5);
  await expect.poll(async () => (await ui(page).mapCanvas.boundingBox())?.width ?? 0)
    .toBeGreaterThan((mapCanvasBox?.width ?? 0) * 1.5);
  await page.waitForTimeout(300);
  await screenshot(page, 'browser-1280x800-fullscreen-map');
  await page.keyboard.press('Escape');
  await expect(network).toBeVisible();

  await network.getByRole('button', { name: 'Maximize Network' }).click();
  await expect(map).toBeHidden();
  await page.waitForTimeout(300);
  await screenshot(page, 'browser-1280x800-fullscreen-network');
  await page.keyboard.press('Escape');
  await expect(map).toBeVisible();

  await page.getByRole('button', { name: 'Maximize Activity by category' }).click();
  await expect(map).toBeHidden();
  await expect(page.getByRole('region', { name: 'Records', exact: true })).toBeHidden();
  await page.waitForTimeout(300);
  await screenshot(page, 'browser-1280x800-fullscreen-categories');
  await page.keyboard.press('Escape');
  await expect(map).toBeVisible();
  expect(pageErrors).toEqual([]);
});

test('desktop workbench uses the 1920x1080 viewport without overflow', async ({ page }) => {
  const pageErrors: Error[] = [];
  page.on('pageerror', (error) => pageErrors.push(error));
  await start(page, { width: 1920, height: 1080 });
  const { map, network, mapCanvas, networkCanvas } = ui(page);
  await expect(map).toBeVisible();
  await expect(network).toBeVisible();
  await expect(mapCanvas).toBeVisible();
  await expect(networkCanvas).toBeVisible();
  await expect(page.getByRole('region', { name: 'Activity trend', exact: true })).toBeVisible();
  await expect(page.getByRole('region', { name: 'Activity by category', exact: true })).toBeVisible();
  await expect(page.getByRole('region', { name: 'Records', exact: true })).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBe(1920);
  const mapBox = await map.boundingBox();
  expect(mapBox?.width ?? 0).toBeGreaterThan(900);
  expect(mapBox?.height ?? 0).toBeGreaterThan(240);
  await screenshot(page, 'browser-1920x1080-populated');
  expect(pageErrors).toEqual([]);
});

test('desktop workbench keeps map and network legible at compact width', async ({ page }) => {
  const pageErrors: Error[] = [];
  page.on('pageerror', (error) => pageErrors.push(error));
  await start(page, { width: 1024, height: 768 });
  await expect(ui(page).mapCanvas).toBeVisible();
  await expect(ui(page).networkCanvas).toBeVisible();
  await expect(page.locator('.map-cluster').first()).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBe(1024);
  const mapBox = await ui(page).map.boundingBox();
  expect(mapBox?.height ?? 0).toBeGreaterThan(150);
  await screenshot(page, 'browser-1024x768-map-network');
  await page.setViewportSize({ width: 480, height: 820 });
  await expect(ui(page).mapCanvas).toBeVisible();
  await expect(ui(page).networkCanvas).toBeVisible();
  await expect.poll(() => page.evaluate(() => document.documentElement.scrollWidth)).toBe(480);
  await page.waitForTimeout(300);
  await screenshot(page, 'browser-480x820-populated');
  expect(pageErrors).toEqual([]);
});
