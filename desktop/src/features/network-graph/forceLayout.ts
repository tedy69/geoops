import FA2Layout from 'graphology-layout-forceatlas2/worker';
import type Graph from 'graphology';
import { prefersReducedMotion } from '@/shared/lib/motion';

export function startForceLayout(displayGraph: Graph, onFinish: (layoutGraph: Graph) => void) {
  if (displayGraph.order <= 1 || displayGraph.size === 0) return () => {};
  const graph = displayGraph.copy();
  const layout = new FA2Layout(graph, {
    settings: {
      gravity: 1.1,
      scalingRatio: graph.order > 300 ? 16 : 10,
      linLogMode: true,
      slowDown: 2,
      edgeWeightInfluence: 0.6,
      barnesHutOptimize: graph.order > 100,
      barnesHutTheta: 0.5,
      adjustSizes: false,
    },
  });
  let active = true;
  let timer = 0;
  const cleanup = () => {
    if (!active) return;
    active = false;
    window.clearTimeout(timer);
    graph.removeListener('eachNodeAttributesUpdated', listener);
    layout.kill();
  };
  const finish = () => {
    if (!active) return;
    cleanup();
    onFinish(graph);
  };
  const maxIterations = graph.order > 600 ? 24 : 60;
  let iterations = 0;
  const listener = () => {
    iterations += 1;
    if (iterations >= maxIterations) {
      layout.stop();
      queueMicrotask(finish);
    }
  };
  graph.on('eachNodeAttributesUpdated', listener);
  timer = window.setTimeout(finish, prefersReducedMotion() ? 120 : 1600);
  try {
    layout.start();
  } catch {
    queueMicrotask(finish);
  }
  return cleanup;
}
