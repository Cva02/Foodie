
import { useEffect, useMemo, useRef } from 'react';
import {
  MapContainer,
  TileLayer,
  Marker,
  Popup,
  useMap,
} from 'react-leaflet';
import L from 'leaflet';
import 'leaflet/dist/leaflet.css';
import './DeliveryTrackingMap.css';

function validPoint(latitude, longitude) {
  return (
    typeof latitude === 'number' &&
    typeof longitude === 'number' &&
    Number.isFinite(latitude) &&
    Number.isFinite(longitude) &&
    latitude >= -90 &&
    latitude <= 90 &&
    longitude >= -180 &&
    longitude <= 180 &&
    !(latitude === 0 && longitude === 0)
  );
}

function createMarkerIcon(label, type) {
  return L.divIcon({
    className: 'foodie-tracking-marker',
    html: `<span class="foodie-marker-${type}">${label}</span>`,
    iconSize: [38, 38],
    iconAnchor: [19, 19],
    popupAnchor: [0, -19],
  });
}


function FitMapToMarkers({ points }) {
  const map = useMap();
  const hasFitted = useRef(false);

  useEffect(() => {
    if (hasFitted.current || points.length === 0) return;

    if (points.length === 1) {
      map.setView(points[0].position, 15);
    } else {
      map.fitBounds(
        points.map((point) => point.position),
        { padding: [40, 40], maxZoom: 15 }
      );
    }

    hasFitted.current = true;
  }, [map, points]);

  return null;
}

export default function DeliveryTrackingMap({ tracking, restaurantName }) {
  const points = useMemo(() => {
    if (!tracking?.available) return [];

    const result = [];

    if (validPoint(tracking.restaurantLatitude, tracking.restaurantLongitude)) {
      result.push({
        id: 'restaurant',
        label: 'Restaurant',
        name: restaurantName || 'Restaurant',
        position: [
          tracking.restaurantLatitude,
          tracking.restaurantLongitude,
        ],
        icon: createMarkerIcon('R', 'restaurant'),
      });
    }

    if (validPoint(tracking.riderLatitude, tracking.riderLongitude)) {
      result.push({
        id: 'rider',
        label: 'Delivery rider',
        name: 'Your rider',
        position: [
          tracking.riderLatitude,
          tracking.riderLongitude,
        ],
        icon: createMarkerIcon('D', 'rider'),
      });
    }

    if (validPoint(tracking.customerLatitude, tracking.customerLongitude)) {
      result.push({
        id: 'customer',
        label: 'Delivery destination',
        name: 'Your delivery address',
        position: [
          tracking.customerLatitude,
          tracking.customerLongitude,
        ],
        icon: createMarkerIcon('H', 'customer'),
      });
    }

    return result;
  }, [tracking, restaurantName]);

  if (!tracking?.available || points.length === 0) {
    return null;
  }

  return (
    <section className="delivery-tracking">
      <div className="delivery-tracking-heading">
        <div>
          <h4>Live delivery tracking</h4>
          <p>Your rider's latest shared location</p>
        </div>
        <span className="tracking-live-indicator">
          <span />
          LIVE
        </span>
      </div>

      <MapContainer
        center={points[0].position}
        zoom={13}
        scrollWheelZoom={false}
        className="delivery-tracking-map"
      >
        <TileLayer
          attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
          url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png"
        />

        <FitMapToMarkers points={points} />

        {points.map((point) => (
          <Marker
            key={point.id}
            position={point.position}
            icon={point.icon}
          >
            <Popup>
              <strong>{point.name}</strong>
              <br />
              {point.label}
            </Popup>
          </Marker>
        ))}
      </MapContainer>

      <div className="delivery-tracking-legend">
        {points.map((point) => (
          <span key={point.id}>
            <i className={`legend-dot legend-${point.id}`} />
            {point.label}
          </span>
        ))}
      </div>

      <p className="tracking-refresh-note">
        Rider location refreshes automatically.
      </p>
    </section>
  );
}
