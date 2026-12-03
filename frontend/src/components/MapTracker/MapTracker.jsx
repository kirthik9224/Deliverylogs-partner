import { useState } from 'react';
import { Compass, LocateFixed, MapPin, Navigation, AlertTriangle } from 'lucide-react';

export default function MapTracker({ tracking, onUpdateLocation, updatingLocation }) {
  const [geoMessage, setGeoMessage] = useState('');
  const [geoStatus, setGeoStatus] = useState('demo'); // demo | live | denied

  const order = tracking?.order;
  const current = tracking?.currentLocation;

  const pLat = Number(order?.pickupLat || 12.9718);
  const pLng = Number(order?.pickupLng || 77.6412);
  const dLat = Number(order?.dropoffLat || 12.9352);
  const dLng = Number(order?.dropoffLng || 77.6245);
  const cLat = Number(current?.latitude || pLat);
  const cLng = Number(current?.longitude || pLng);

  // Normalize coordinates onto a clean 400x220 route canvas
  const lats = [pLat, dLat, cLat];
  const lngs = [pLng, dLng, cLng];
  const minLat = Math.min(...lats) - 0.006;
  const maxLat = Math.max(...lats) + 0.006;
  const minLng = Math.min(...lngs) - 0.006;
  const maxLng = Math.max(...lngs) + 0.006;

  const toX = (lng) => 40 + ((lng - minLng) / Math.max(0.0001, maxLng - minLng)) * 320;
  const toY = (lat) => 190 - ((lat - minLat) / Math.max(0.0001, maxLat - minLat)) * 150;

  const px = toX(pLng);
  const py = toY(pLat);
  const dx = toX(dLng);
  const dy = toY(dLat);
  const cx = toX(cLng);
  const cy = toY(cLat);

  const osmUrl = `https://www.openstreetmap.org/?mlat=${cLat}&mlon=${cLng}#map=15/${cLat}/${cLng}`;

  const handleRequestGps = () => {
    if (!navigator.geolocation) {
      setGeoStatus('denied');
      setGeoMessage('Browser geolocation is unavailable on this device. Continuing in Demo GPS Mode.');
      return;
    }
    setGeoMessage('Requesting device location permission...');
    navigator.geolocation.getCurrentPosition(
      async (pos) => {
        setGeoStatus('live');
        setGeoMessage('Device GPS location received and logged.');
        await onUpdateLocation({
          latitude: Number(pos.coords.latitude.toFixed(7)),
          longitude: Number(pos.coords.longitude.toFixed(7)),
          sourceMode: 'GPS',
          speedKmh: pos.coords.speed ? Number((pos.coords.speed * 3.6).toFixed(2)) : 24.0,
        });
      },
      (err) => {
        setGeoStatus('denied');
        setGeoMessage(
          err.code === 1
            ? 'Location permission denied. Using Demo GPS Mode instead.'
            : 'Unable to acquire device GPS signal. Continuing in Demo GPS Mode.'
        );
      },
      { enableHighAccuracy: true, timeout: 8000 }
    );
  };

  const handleSimulateStep = async () => {
    const nextLat = Number(((cLat + dLat) / 2).toFixed(7));
    const nextLng = Number(((cLng + dLng) / 2).toFixed(7));
    setGeoStatus('demo');
    setGeoMessage('Simulated demo waypoint updated toward destination.');
    await onUpdateLocation({
      latitude: nextLat,
      longitude: nextLng,
      sourceMode: 'DEMO',
      speedKmh: 28.0,
    });
  };

  return (
    <div className="dl-card" style={{ display: 'flex', flexDirection: 'column', gap: '12px' }}>
      <div className="dl-alert dl-alert-warning" style={{ padding: '10px 12px', fontSize: '0.82rem' }}>
        <AlertTriangle size={17} style={{ flexShrink: 0, marginTop: 1 }} />
        <div>
          <strong>{tracking?.trackingMode === 'GPS' ? 'Device GPS Active' : 'DEMO GPS MODE'}:</strong>{' '}
          {tracking?.trackingNotice}
        </div>
      </div>

      {/* Interactive SVG Route Visualization over OpenStreetMap grid */}
      <div
        style={{
          position: 'relative',
          borderRadius: '14px',
          border: '1px solid var(--dl-border)',
          background: 'linear-gradient(135deg, #F5F8FA 0%, #E9F1F7 100%)',
          overflow: 'hidden',
        }}
      >
        <svg viewBox="0 0 400 220" width="100%" height="230" role="img" aria-label="Delivery route map">
          <defs>
            <pattern id="dlGrid" width="32" height="32" patternUnits="userSpaceOnUse">
              <path d="M 32 0 L 0 0 0 32" fill="none" stroke="#DCE3E8" strokeWidth="1" />
            </pattern>
          </defs>
          <rect width="400" height="220" fill="url(#dlGrid)" />

          {/* Planned route pickup -> dropoff */}
          <line
            x1={px}
            y1={py}
            x2={dx}
            y2={dy}
            stroke="#8FACC3"
            strokeWidth="4"
            strokeDasharray="7 6"
          />

          {/* Active leg from current location */}
          <line x1={cx} y1={cy} x2={dx} y2={dy} stroke="#45749B" strokeWidth="3.5" />

          {/* Pickup Marker */}
          <g transform={`translate(${px}, ${py})`}>
            <circle r="10" fill="#45749B" stroke="#FFFFFF" strokeWidth="2.5" />
            <text y="-14" textAnchor="middle" fontSize="11" fontWeight="700" fill="#222222">
              Pickup
            </text>
          </g>

          {/* Drop-off Marker */}
          <g transform={`translate(${dx}, ${dy})`}>
            <circle r="10" fill="#1F8A5B" stroke="#FFFFFF" strokeWidth="2.5" />
            <text y="22" textAnchor="middle" fontSize="11" fontWeight="700" fill="#222222">
              Drop-off
            </text>
          </g>

          {/* Current Partner Marker */}
          <g transform={`translate(${cx}, ${cy})`}>
            <circle r="14" fill="rgba(69,116,155,0.22)" />
            <circle r="8" fill="#B86E00" stroke="#FFFFFF" strokeWidth="2.5" />
            <text x="14" y="4" fontSize="10.5" fontWeight="700" fill="#824D00">
              Partner ({tracking?.trackingMode || 'DEMO'})
            </text>
          </g>
        </svg>

        <div
          style={{
            position: 'absolute',
            bottom: 10,
            right: 10,
            background: 'rgba(255,255,255,0.94)',
            border: '1px solid var(--dl-border)',
            borderRadius: '10px',
            padding: '5px 10px',
            fontSize: '0.75rem',
          }}
        >
          <a href={osmUrl} target="_blank" rel="noreferrer" style={{ color: 'var(--dl-primary)', fontWeight: 600 }}>
            Open in OpenStreetMap ↗
          </a>
        </div>
      </div>

      <div className="dl-grid-3">
        <div style={{ padding: '10px 12px', background: 'var(--dl-bg-light)', borderRadius: '12px' }}>
          <div style={{ fontSize: '0.75rem', color: 'var(--dl-text-muted)' }}>Remaining Distance</div>
          <div style={{ fontWeight: 700, fontSize: '1.05rem', marginTop: 2 }}>
            {tracking?.remainingDistanceKm ?? order?.estimatedDistanceKm} km
          </div>
        </div>
        <div style={{ padding: '10px 12px', background: 'var(--dl-bg-light)', borderRadius: '12px' }}>
          <div style={{ fontSize: '0.75rem', color: 'var(--dl-text-muted)' }}>Estimated Arrival</div>
          <div style={{ fontWeight: 700, fontSize: '1.05rem', marginTop: 2 }}>
            {tracking?.estimatedArrivalMinutes ?? order?.estimatedDurationMin} min
          </div>
        </div>
        <div style={{ padding: '10px 12px', background: 'var(--dl-bg-light)', borderRadius: '12px' }}>
          <div style={{ fontSize: '0.75rem', color: 'var(--dl-text-muted)' }}>Current Coordinates</div>
          <div style={{ fontWeight: 600, fontSize: '0.84rem', marginTop: 4 }}>
            {cLat.toFixed(4)}, {cLng.toFixed(4)}
          </div>
        </div>
      </div>

      <div style={{ display: 'flex', flexWrap: 'wrap', gap: '8px' }}>
        <button
          type="button"
          className="dl-btn dl-btn-secondary dl-btn-sm"
          onClick={handleRequestGps}
          disabled={updatingLocation}
        >
          <LocateFixed size={15} /> Share Device GPS
        </button>
        <button
          type="button"
          className="dl-btn dl-btn-outline dl-btn-sm"
          onClick={handleSimulateStep}
          disabled={updatingLocation}
        >
          <Compass size={15} /> Advance Demo Waypoint
        </button>
      </div>

      {geoMessage && (
        <div style={{ fontSize: '0.8rem', color: geoStatus === 'denied' ? 'var(--dl-warning)' : 'var(--dl-primary-dark)' }}>
          {geoMessage}
        </div>
      )}

      <div style={{ display: 'flex', flexDirection: 'column', gap: '6px', fontSize: '0.84rem', borderTop: '1px solid var(--dl-border)', paddingTop: '10px' }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
          <MapPin size={15} style={{ color: 'var(--dl-primary)' }} />
          <span><strong>Pickup:</strong> {order?.pickupName} — {order?.pickupAddress}</span>
        </div>
        <div style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
          <Navigation size={15} style={{ color: 'var(--dl-success)' }} />
          <span><strong>Drop-off:</strong> {order?.customerName} — {order?.dropoffAddress}</span>
        </div>
      </div>
    </div>
  );
}
