import countryUrl from '../../../../shared/map-styles/indonesia-country.geojson?url';
import provincesUrl from '../../../../shared/map-styles/indonesia-provinces.geojson?url';
import type { BoundaryCollection } from './mapData';

export type Boundaries = { country: BoundaryCollection; provinces: BoundaryCollection };

let pending: Promise<Boundaries> | null = null;

async function readCollection(url: string): Promise<BoundaryCollection> {
  const response = await fetch(url);
  if (!response.ok) throw new Error('Boundary data unavailable');
  return await response.json() as BoundaryCollection;
}

export function loadBoundaries(): Promise<Boundaries> {
  if (!pending) {
    pending = Promise.all([readCollection(countryUrl), readCollection(provincesUrl)])
      .then(([country, provinces]) => ({ country, provinces }))
      .catch((error: unknown) => {
        pending = null;
        throw error;
      });
  }
  return pending;
}
