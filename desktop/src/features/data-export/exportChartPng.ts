import type { EChartsType } from 'echarts/core';
import { pngBytes } from '@/shared/lib/format';

export function exportChartPng(instance: EChartsType, title: string, { paper, ink }: { paper: string; ink: string }) {
  instance.dispatchAction({ type: 'hideTip' });
  const headingHeight = 32;
  const pixelRatio = Math.min(2, 4096 / Math.max(instance.getWidth(), instance.getHeight() + headingHeight));
  const chart = instance.renderToCanvas({ pixelRatio, backgroundColor: paper });
  const image = document.createElement('canvas');
  const headingPixels = Math.floor(headingHeight * pixelRatio);
  image.width = chart.width;
  image.height = chart.height + headingPixels;
  const context = image.getContext('2d');
  if (!context) throw new Error('Chart image canvas is unavailable.');
  context.fillStyle = paper;
  context.fillRect(0, 0, image.width, headingPixels);
  context.fillStyle = ink;
  context.font = `600 ${16 * pixelRatio}px "Plus Jakarta Sans", sans-serif`;
  context.textBaseline = 'middle';
  context.fillText(title, 8 * pixelRatio, headingPixels / 2);
  context.drawImage(chart, 0, headingPixels);
  return pngBytes(image.toDataURL('image/png'));
}
