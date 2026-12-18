import { mkdirSync } from 'node:fs';
import { join } from 'node:path';
import { expect, test, type Locator, type Page } from '@playwright/test';
import { mockDesktop } from './bridge';

const widgets = [
  { id: 'map', title: 'Activity map', content: '.map-canvas' },
  { id: 'network', title: 'Network', content: '.graph-canvas' },
  { id: 'trend', title: 'Activity trend', content: '.chart-canvas' },
  { id: 'categories', title: 'Activity by category', content: '.chart-canvas' },
  { id: 'records', title: 'Records', content: '.table-scroll' },
] as const;

async function box(locator: Locator) {
  const bounds = await locator.boundingBox();
  if (!bounds) throw new Error('Expected a rendered element.');
  return bounds;
}

async function screenshot(page: Page, name: string) {
  const directory = process.env.GEOOPS_LAYOUT_CAPTURE;
  if (!directory) return;
  mkdirSync(directory, { recursive: true });
  await page.screenshot({ path: join(directory, `${name}.png`), animations: 'disabled' });
}

async function expectCanvasSize(surface: Locator) {
  await expect.poll(() => surface.locator('canvas').first().evaluate((canvas) => {
    const host = canvas.closest<HTMLElement>('.chart-canvas, .map-canvas, .graph-canvas')!;
    return Math.abs(canvas.width / devicePixelRatio - host.clientWidth) <= 1
      && Math.abs(canvas.height / devicePixelRatio - host.clientHeight) <= 1;
  })).toBe(true);
}

async function expectMapClustersFramed(map: Locator) {
  await expect.poll(() => map.locator('.map-cluster').evaluateAll((markers) => {
    if (markers.length < 2) return false;
    const viewport = markers[0].closest('.map-canvas')!.getBoundingClientRect();
    return markers.every((marker) => {
      const bounds = marker.getBoundingClientRect();
      return bounds.left >= viewport.left && bounds.right <= viewport.right
        && bounds.top >= viewport.top && bounds.bottom <= viewport.bottom;
    });
  })).toBe(true);
}

async function graphCoverage(graph: Locator, page: Page) {
  const pixels = await graph.screenshot({ scale: 'css' });
  return page.evaluate(async (png) => {
    const image = new Image();
    image.src = `data:image/png;base64,${png}`;
    await image.decode();
    const canvas = document.createElement('canvas');
    const { width, height } = image;
    canvas.width = width;
    canvas.height = height;
    const ctx = canvas.getContext('2d')!;
    ctx.drawImage(image, 0, 0);
    const rgba = ctx.getImageData(0, 0, width, height).data;
    let left = width;
    let right = 0;
    let top = height;
    let bottom = 0;
    for (let y = 0; y < height; y += 1) {
      for (let x = 0; x < width; x += 1) {
        if (rgba[(y * width + x) * 4] > 80) continue;
        left = Math.min(left, x);
        right = Math.max(right, x);
        top = Math.min(top, y);
        bottom = Math.max(bottom, y);
      }
    }
    return {
      width: (right - left) / width, height: (bottom - top) / height,
      margin: Math.min(left, width - right - 1, top, height - bottom - 1),
    };
  }, pixels.toString('base64'));
}

for (const [width, height] of [[1920, 1080], [1440, 900], [1280, 800], [1024, 768], [480, 820]]) {
  test(`all five widgets fill, resize and restore at ${width}×${height}`, async ({ page }) => {
    test.setTimeout(65_000);
    const errors: string[] = [];
    page.on('pageerror', (error) => errors.push(error.message));
    page.on('console', (message) => { if (message.type() === 'error') errors.push(message.text()); });
    await page.emulateMedia({ reducedMotion: 'reduce' });
    await page.setViewportSize({ width, height });
    await mockDesktop(page);
    await page.goto('/');
    const main = page.getByRole('main');
    const filters = page.getByRole('form', { name: 'Workspace filters' });
    const panels = page.locator('.workbench-panels');
    await expect(page.getByRole('definition').first()).toHaveText('2,000');
    await expectMapClustersFramed(page.locator('#map-widget'));
    const cards = await page.locator('.kpi-band > div').evaluateAll((elements) =>
      elements.map((element) => [element.clientWidth, element.clientHeight]),
    );
    expect(cards).toHaveLength(4);
    for (const card of cards) expect(card).toEqual(cards[0]);
    expect(await main.evaluate((element) => element.scrollWidth - element.clientWidth)).toBe(0);
    const records = page.locator('#records-widget');
    await expect(records.getByRole('button', { name: 'Sort by Region' })).toBeHidden();
    const dimensions: Record<string, string[]> = {};
    for (const { id, content } of widgets) {
      const surface = page.locator(`#${id}-widget ${content}`);
      if (id !== 'records') await expectCanvasSize(surface);
      const normal = await box(surface);
      dimensions[id] = [`${Math.round(normal.width)}×${Math.round(normal.height)}`];
      if (width > 480) {
        await expect(surface).toBeInViewport({ ratio: 1 });
        if (id === 'map') expect(normal.height).toBeGreaterThan(150);
        if (id === 'network') expect(normal.height).toBeGreaterThan(125);
      }
    }
    await screenshot(page, `${width}x${height}-dashboard`);

    const graph = page.locator('#network-widget .graph-canvas');
    const normalCoverage = await graphCoverage(graph, page);
    expect(normalCoverage.width).toBeGreaterThan(0.8);
    expect(normalCoverage.height).toBeGreaterThan(0.7);
    expect(normalCoverage.margin).toBeGreaterThan(0);

    for (const { id, title, content } of widgets) {
      const widget = page.locator(`#${id}-widget`);
      const surface = widget.locator(content);
      const canvas = surface.locator('canvas').first();
      const originalCanvas = id === 'records' ? null : await canvas.elementHandle();
      const maximize = widget.getByRole('button', { name: `Maximize ${title}`, exact: true });
      await maximize.click();
      await expect(panels.locator('.widget:visible')).toHaveCount(1);
      await expect(filters.getByRole('button', { name: 'Apply filters' })).toBeInViewport();
      await expect.poll(() => widget.evaluate((element) => {
        const area = element.closest('.workbench-panels')!.getBoundingClientRect();
        const bounds = element.getBoundingClientRect();
        return area.x === bounds.x && area.y === bounds.y && area.width === bounds.width && area.height === bounds.height;
      })).toBe(true);
      const fullscreen = await box(widget);
      const surfaceBounds = await box(surface);
      dimensions[id].push(`${Math.round(surfaceBounds.width)}×${Math.round(surfaceBounds.height)}`);
      expect(surfaceBounds.width).toBeGreaterThan(fullscreen.width - 28);
      expect(surfaceBounds.height / fullscreen.height).toBeGreaterThan(0.72);
      const footer = widget.locator('.widget-footer').first();
      if (await footer.count()) {
        expect(surfaceBounds.y + surfaceBounds.height).toBeCloseTo((await box(footer)).y, 0);
      } else {
        expect(surfaceBounds.y + surfaceBounds.height + 9).toBeCloseTo(fullscreen.y + fullscreen.height, 0);
      }
      if (id === 'records') {
        await expect(widget.getByRole('button', { name: 'Sort by Region' })).toBeVisible();
        await expect(widget.getByRole('button', { name: 'Sort by Value' })).toBeVisible();
        await expect(widget.getByRole('row').nth(1)).toContainText(/minutes|items/);
        await expect(widget.getByRole('button', { name: 'Next page' })).toBeInViewport();
        expect(await surface.evaluate((element) => element.scrollHeight > element.clientHeight)).toBe(true);
      } else {
        await expectCanvasSize(surface);
        expect(await canvas.evaluate((element, original) => element === original, originalCanvas)).toBe(true);
      }
      if (id === 'map') await expectMapClustersFramed(widget);
      if (id === 'network') {
        const coverage = await graphCoverage(surface, page);
        expect(coverage.width).toBeGreaterThan(0.85);
        expect(coverage.height).toBeGreaterThan(0.85);
        expect(coverage.margin).toBeGreaterThan(0);
      }
      await screenshot(page, `${width}x${height}-${title.toLowerCase().replaceAll(' ', '-')}`);
      if (id === 'records') {
        await surface.evaluate((element) => { element.scrollTop = element.scrollHeight; });
        await expect(widget.getByRole('row').last()).toBeInViewport();
        expect(await surface.evaluate((element) =>
          element.querySelector('th')!.getBoundingClientRect().top - element.getBoundingClientRect().top,
        )).toBeCloseTo(0, 0);
      }
      await page.keyboard.press('Escape');
      await expect(maximize).toBeFocused();
      if (id !== 'records') {
        await expectCanvasSize(surface);
        expect(await canvas.evaluate((element, original) => element === original, originalCanvas)).toBe(true);
      }
    }
    console.log(`${width}×${height} surfaces (dashboard → fullscreen):`, dimensions,
      `graph ink coverage ${Math.round(normalCoverage.width * 100)}% × ${Math.round(normalCoverage.height * 100)}%`);
    if (width === 480) {
      await page.setViewportSize({ width, height: 420 });
      await records.getByRole('button', { name: 'Maximize Records' }).click();
      await expect(filters.getByRole('button', { name: 'Apply filters' })).toBeInViewport();
      const next = records.getByRole('button', { name: 'Next page' });
      await next.scrollIntoViewIfNeeded();
      await expect(next).toBeInViewport();
      await expect(records.getByRole('region', { name: 'Scrollable activity records' })).toBeInViewport();
    }
    expect(errors).toEqual([]);
  });
}
