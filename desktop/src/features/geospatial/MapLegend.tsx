import { WidgetFooter } from '@/shared/components/layout/Widget';
import type { MapColors, MapLayerMode, RegionBin } from './mapData';

export function MapLegend({ mode, bins, colors }: {
  mode: MapLayerMode;
  bins: RegionBin[];
  colors: MapColors;
}) {
  return (
    <WidgetFooter className="map-footer">
      <div className="map-legend" data-mode={mode} aria-label="Map legend">
        {mode === 'markers' && (
          <>
            <span className="legend-item"><span className="legend-cluster-swatch" aria-hidden>12</span>Cluster of activities</span>
            <span className="legend-item"><span className="legend-dot-swatch" aria-hidden />Single activity</span>
          </>
        )}
        {mode === 'density' && (
          <>
            <span className="legend-title">Relative activity density</span>
            <span className="legend-ramp" aria-hidden />
            <span className="text-label text-text-secondary">Low to High</span>
            <span className="text-label text-text-secondary">Relative to visible activities</span>
          </>
        )}
        {mode === 'regions' && (
          <>
            <span className="legend-title">Activities by region</span>
            <ul className="legend-list">
              {bins.map((bin) => (
                <li key={bin.label} className="legend-item">
                  <span className="legend-swatch" style={{ background: bin.color }} aria-hidden />{bin.label}
                </li>
              ))}
              <li className="legend-item"><span className="legend-swatch" style={{ background: colors.land }} aria-hidden />0</li>
            </ul>
          </>
        )}
      </div>
      <p className="map-attribution">Boundaries: Made with Natural Earth.</p>
    </WidgetFooter>
  );
}
