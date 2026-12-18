import { mkdirSync } from 'node:fs';
import { join } from 'node:path';
import { expect, test, type Locator, type Page } from '@playwright/test';
import { mockDesktop, type MockWindow } from './bridge';

const controls = (page: Page) => ({
  network: page.getByRole('region', { name: 'Network', exact: true }),
  input: page.getByRole('combobox', { name: 'Find node' }),
  list: page.getByRole('listbox', { name: 'Node search results' }),
  inspector: page.getByRole('complementary', { name: 'Network node details' }),
});

async function capture(page: Page, name: string) {
  const directory = process.env.GEOOPS_NODE_SEARCH_CAPTURE;
  if (!directory) return;
  mkdirSync(directory, { recursive: true });
  await page.screenshot({ path: join(directory, `${name}.png`), animations: 'disabled' });
}

async function graphPixels(graph: Locator, page: Page) {
  const image = await graph.screenshot({
    scale: 'css',
    style: '.graph-search, .graph-search *, [data-slot=combobox-content], [data-slot=combobox-content] *, .viewport-controls, .viewport-controls *, .graph-inspector, .graph-inspector * { visibility: hidden !important; transition: none !important }',
  });
  return page.evaluate(async (png) => {
    const image = new Image();
    image.src = `data:image/png;base64,${png}`;
    await image.decode();
    const canvas = document.createElement('canvas');
    const { width, height } = image;
    canvas.width = width;
    canvas.height = height;
    const context = canvas.getContext('2d')!;
    context.drawImage(image, 0, 0);
    const pixels = context.getImageData(0, 0, width, height).data;
    const x = Math.round((width - Math.min(width * 0.52, 248) - 48) / 2);
    const y = Math.round(Math.max(56, height / 2));
    let darkPixels = 0;
    let focusedPixels = 0;
    let left = width;
    let right = 0;
    let top = height;
    let bottom = 0;
    for (let row = 0; row < height; row += 1) {
      for (let column = 0; column < width; column += 1) {
        if (pixels[(row * width + column) * 4] > 75) continue;
        darkPixels += 1;
        left = Math.min(left, column);
        right = Math.max(right, column);
        top = Math.min(top, row);
        bottom = Math.max(bottom, row);
        if (Math.abs(column - x) <= 3 && Math.abs(row - y) <= 3) focusedPixels += 1;
      }
    }
    return { darkPixels, focusedPixels, bounds: [left, right, top, bottom] };
  }, image.toString('base64'));
}

test('Find node can select the second match using the keyboard', async ({ page }) => {
  await page.setViewportSize({ width: 1024, height: 768 });
  await mockDesktop(page);
  await page.goto('/');
  const { input, list, inspector } = controls(page);
  await expect(input).toBeEnabled();
  await input.fill('Jakarta service hub');
  const first = list.getByRole('option').first();
  await expect(input).toHaveAttribute('aria-activedescendant', (await first.getAttribute('id'))!);
  await input.press('ArrowDown');
  await input.press('ArrowUp');
  await expect(input).toHaveAttribute('aria-activedescendant', (await first.getAttribute('id'))!);
  await input.press('ArrowDown');
  await input.press('Enter');
  await expect(inspector).toContainText('Jakarta service hub 2');
  await expect(inspector).toContainText('Facility F-13');
});

test('search uses the committed graph, focuses matches and preserves the camera on clear', async ({ page }) => {
  test.setTimeout(50_000);
  const errors: string[] = [];
  page.on('pageerror', (error) => errors.push(error.message));
  await page.emulateMedia({ reducedMotion: 'reduce' });
  await page.setViewportSize({ width: 1024, height: 768 });
  await mockDesktop(page);
  await page.goto('/');
  const { network, input, list, inspector } = controls(page);
  await expect(network).toContainText('224 entities');
  const graph = page.locator('#network-widget .graph-canvas');
  const canvas = graph.locator('canvas').first();
  await expect(canvas).toBeVisible();
  const original = await canvas.elementHandle();
  const detailCalls = () => page.evaluate(() => (window as MockWindow).geoopsTest.calls
    .filter(({ command }) => command === 'get_record_detail' || command === 'get_node_detail').length);
  const beforeSearch = await detailCalls();
  const beforeTyping = await graphPixels(graph, page);
  for (const query of ['Jakarta service hub 1', 'JAKARTA SERVICE HUB 1', 'f-1', 'facility f-1', 'service hub']) {
    await input.fill(query);
    await expect(list.getByRole('option').first()).toContainText(/Jakarta service hub 1.*Facility F-1/);
  }
  await input.fill('asset');
  await expect(list.getByRole('option').first()).toContainText('Asset A-1');
  const bounds = (await list.boundingBox())!;
  const widget = (await network.boundingBox())!;
  expect(bounds.y + bounds.height).toBeGreaterThan(widget.y + widget.height);
  await input.fill('Missing-node-12345');
  await expect(page.getByText('No nodes match this search.')).toBeVisible();
  await input.press('Escape');
  await expect(page.getByText('No nodes match this search.')).toBeHidden();
  await expect(input).toBeFocused();
  expect(await detailCalls()).toBe(beforeSearch);

  await input.fill('Jakarta service hub');
  const result = list.getByRole('option', { name: /^Jakarta service hub 1 Facility F-1$/ });
  await expect(result).toBeInViewport();
  await capture(page, '1024x768-node-search-results');
  const beforeFocus = await graphPixels(graph, page);
  for (const [index, edge] of beforeFocus.bounds.entries()) {
    expect(Math.abs(edge - beforeTyping.bounds[index])).toBeLessThanOrEqual(6);
  }
  await result.click();
  await expect(input).toHaveValue('Jakarta service hub 1');
  await expect(inspector.getByRole('heading', { name: 'Jakarta service hub 1' })).toBeVisible();
  await expect(inspector).toContainText('Facility F-1');
  await expect(inspector).toContainText('Connections (9)');
  await expect(inspector.getByRole('button', { name: /Power cabinet 1\s+Asset A-1/ })).toBeVisible();
  await expect.poll(async () => (await graphPixels(graph, page)).focusedPixels).toBeGreaterThan(30);
  expect(beforeFocus.focusedPixels).toBeLessThan(20);
  const focused = await graphPixels(graph, page);
  await network.getByRole('button', { name: 'Clear node search' }).click();
  await expect(inspector).toBeHidden();
  await expect(input).toHaveValue('');
  const cleared = await graphPixels(graph, page);
  expect(cleared.focusedPixels).toBeGreaterThan(30);
  expect(cleared.darkPixels).toBeGreaterThan(focused.darkPixels);
  expect(await detailCalls()).toBe(beforeSearch + 2);

  await network.getByRole('button', { name: 'Fit network to view' }).click();
  await input.fill('F-1');
  await list.getByRole('option').first().click();
  await network.getByRole('button', { name: 'Maximize Network' }).click();
  await expect(inspector).toContainText('Facility F-1');
  await expect(input).toHaveValue('Jakarta service hub 1');
  await page.setViewportSize({ width: 1440, height: 900 });
  await expect.poll(() => canvas.evaluate((element) => element.width / devicePixelRatio)).toBeGreaterThan(1300);
  expect(await canvas.evaluate((element, previous) => element === previous, original)).toBe(true);
  await capture(page, '1440x900-network-selected');
  await network.getByRole('button', { name: 'Restore Network' }).click();
  await expect(inspector).toContainText('Facility F-1');
  await expect(input).toHaveValue('Jakarta service hub 1');

  // Apply a global scope while the selected search remains, with the popup closed.
  await input.blur();
  await expect(list).toBeHidden();
  const filters = page.getByRole('form', { name: 'Workspace filters' });
  const region = filters.getByRole('combobox', { name: 'Region' });
  await region.click();
  await region.fill('Bali');
  await page.getByRole('option', { name: 'Bali', exact: true }).click();
  await filters.getByRole('button', { name: 'Apply filters' }).click();
  await expect(network).not.toContainText('224 entities');
  await expect(inspector).toBeHidden();
  await expect(input).toHaveValue('Jakarta service hub 1');
  await input.click();
  await expect(page.getByText('No nodes match this search.')).toBeVisible();
  await input.fill('DENPASAR');
  await expect(list.getByRole('option').first()).toContainText('Facility F-6');
  await list.getByRole('option').first().click();
  await expect(inspector).toContainText('Denpasar service hub 1');
  expect(errors).toEqual([]);
});

test('map and network share floating navigation controls and Records keeps Columns in its header', async ({ page }) => {
  await page.setViewportSize({ width: 1280, height: 800 });
  await mockDesktop(page);
  await page.goto('/');
  const { network, input } = controls(page);
  const mapControls = page.getByRole('group', { name: 'Map controls' });
  const networkControls = network.getByRole('group', { name: 'Network controls' });
  await expect(input).toBeEnabled();
  const geometry = (toolbar: Locator) => toolbar.evaluate((element) => {
    const stage = element.parentElement!.getBoundingClientRect();
    const area = element.getBoundingClientRect();
    return {
      top: area.top - stage.top,
      right: stage.right - area.right,
      buttons: Array.from(element.querySelectorAll('button'), (button) => {
        const rect = button.getBoundingClientRect();
        return { width: rect.width, height: rect.height, offset: rect.top - area.top, variant: button.dataset.variant };
      }),
    };
  });
  expect(await geometry(networkControls)).toEqual(await geometry(mapControls));
  expect((await geometry(networkControls)).buttons).toHaveLength(3);
  const inputOffsets = await input.evaluate((element) => {
    const bounds = element.getBoundingClientRect();
    const stage = element.closest('.graph-stage')!.getBoundingClientRect();
    return [bounds.left - stage.left, bounds.top - stage.top];
  });
  expect(inputOffsets).toEqual([9, 8]);
  const records = page.getByRole('region', { name: 'Records', exact: true });
  await expect(records.locator('header').getByRole('button').first()).toHaveAccessibleName('Columns');
  await expect(records.locator('header').getByRole('button').last()).toHaveAccessibleName('Maximize Records');
  await records.locator('header').getByRole('button', { name: 'Columns' }).click();
  await page.getByRole('checkbox', { name: 'Region' }).check();
  await page.keyboard.press('Escape');
  await expect(records.getByRole('button', { name: 'Sort by Region' })).toBeVisible();
  await expect(records.getByRole('searchbox', { name: 'Search records' })).toBeVisible();
  await capture(page, '1280x800-widget-controls');
});
