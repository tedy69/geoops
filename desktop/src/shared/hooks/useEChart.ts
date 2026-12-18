import { init, type EChartsCoreOption, type EChartsType } from 'echarts/core';
import { useEffect, useEffectEvent, useLayoutEffect, useRef, useState } from 'react';

type UseEChartOptions = {
  enabled: boolean;
  version: string;
  buildOption: (width: number, height: number) => EChartsCoreOption;
};

export function useEChart({ enabled, version, buildOption }: UseEChartOptions) {
  const hostRef = useRef<HTMLDivElement>(null);
  const instanceRef = useRef<EChartsType | null>(null);
  const fontsReady = useRef(false);
  const lastRender = useRef<{ signature: string } | null>(null);
  const [ready, setReady] = useState(false);
  const [failed, setFailed] = useState(false);

  const renderChart = useEffectEvent(() => {
    const element = hostRef.current;
    if (!element || !enabled || !fontsReady.current) return;
    const width = element.clientWidth;
    const height = element.clientHeight;
    if (!width || !height) return;
    const signature = `${version}:${width}x${height}`;
    if (lastRender.current?.signature === signature) return;
    try {
      const instance = instanceRef.current ?? init(element, undefined, { renderer: 'canvas', width, height });
      instanceRef.current = instance;
      if (instance.getWidth() !== width || instance.getHeight() !== height) {
        instance.resize({ width, height });
      }
      instance.setOption(buildOption(width, height), { notMerge: true });
      lastRender.current = { signature };
      setFailed(false);
      setReady(true);
    } catch {
      setFailed(true);
    }
  });

  useEffect(() => {
    const element = hostRef.current;
    if (!element) return;
    let alive = true;
    const observer = new ResizeObserver(() => { if (alive) renderChart(); });
    observer.observe(element);
    void document.fonts.ready.then(() => {
      if (!alive) return;
      fontsReady.current = true;
      renderChart();
    }).catch(() => { if (alive) setFailed(true); });
    return () => {
      alive = false;
      observer.disconnect();
      instanceRef.current?.dispose();
      instanceRef.current = null;
      lastRender.current = null;
    };
  }, []);

  useLayoutEffect(() => { renderChart(); }, [enabled, version]);

  return { hostRef, instanceRef, ready, failed };
}
