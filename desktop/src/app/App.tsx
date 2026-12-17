import { useEffect, useState } from 'react';
import { z } from 'zod';
import metadataUrl from '../../../shared/datasets/demo.metadata.json?url&no-inline';

const metadataSchema = z.strictObject({
  schemaVersion: z.literal(1),
  datasetId: z.string().min(1),
  datasetVersion: z.number().int().positive(),
  label: z.string().trim().min(1),
  synthetic: z.boolean(),
  provenance: z.string().trim().min(1),
  timeZone: z.literal('Asia/Jakarta'),
});

type Dataset = z.infer<typeof metadataSchema>;
type DatasetState = { status: 'loading' | 'error' } | { status: 'ready'; dataset: Dataset };

export function App() {
  const [state, setState] = useState<DatasetState>({ status: 'loading' });
  const [attempt, setAttempt] = useState(0);

  useEffect(() => {
    const controller = new AbortController();

    async function loadDataset() {
      try {
        const response = await fetch(metadataUrl, { signal: controller.signal });
        if (!response.ok) throw new Error('Bundled dataset metadata is unavailable');
        const dataset = metadataSchema.parse(await response.json());
        if (!controller.signal.aborted) setState({ status: 'ready', dataset });
      } catch {
        if (!controller.signal.aborted) setState({ status: 'error' });
      }
    }

    void loadDataset();
    return () => controller.abort();
  }, [attempt]);

  return (
    <>
      <header className="app-header">
        <strong>GeoOps</strong>
        <span>Operations workspace</span>
      </header>
      <main className="workspace">
        {state.status === 'ready' ? (
          <section className="dataset" aria-labelledby="dataset-title">
            <div className="dataset-title">
              <p className="quiet-label">Bundled dataset</p>
              <h1 id="dataset-title">{state.dataset.label}</h1>
            </div>
            <div>
              <dl className="dataset-fields">
                <div><dt>Source</dt><dd>{state.dataset.synthetic ? 'Synthetic dataset' : 'Local dataset'}</dd></div>
                <div><dt>Display time</dt><dd>{state.dataset.timeZone} (WIB)</dd></div>
              </dl>
              <details>
                <summary>Data provenance</summary>
                <p>{state.dataset.provenance}</p>
              </details>
            </div>
          </section>
        ) : (
          <section className="dataset-message" aria-labelledby="dataset-title">
            <h1 id="dataset-title">Bundled dataset</h1>
            {state.status === 'loading' ? (
              <p role="status">Loading dataset details…</p>
            ) : (
              <>
                <p role="alert">Couldn’t open the bundled dataset details.</p>
                <button type="button" onClick={() => {
                  setState({ status: 'loading' });
                  setAttempt((value) => value + 1);
                }}>Retry</button>
              </>
            )}
          </section>
        )}
      </main>
    </>
  );
}
