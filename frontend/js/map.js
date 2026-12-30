/**
 * Module 8: Leaflet + OpenStreetMap + OSRM Route Display + Google Maps Navigation.
 */
const HospitalMap = {
    map: null,
    userMarker: null,
    radiusCircle: null,
    markersLayer: null,
    routeLayer: null,

    init(containerId = 'hospitalMap', defaultLat = 13.0604, defaultLng = 80.2496) {
        if (this.map) return;
        this.map = L.map(containerId).setView([defaultLat, defaultLng], 12);
        L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
            maxZoom: 19,
            attribution: '&copy; OpenStreetMap contributors',
        }).addTo(this.map);
        this.markersLayer = L.layerGroup().addTo(this.map);
        this.routeLayer = L.layerGroup().addTo(this.map);
    },

    setUserLocation(lat, lng, radiusKm) {
        this.init();
        if (this.userMarker) this.map.removeLayer(this.userMarker);
        if (this.radiusCircle) this.map.removeLayer(this.radiusCircle);

        this.userMarker = L.circleMarker([lat, lng], {
            radius: 9,
            fillColor: '#2563eb',
            color: '#ffffff',
            weight: 3,
            opacity: 1,
            fillOpacity: 1,
        }).addTo(this.map).bindPopup('<strong>Your Location</strong>');

        this.radiusCircle = L.circle([lat, lng], {
            radius: radiusKm * 1000,
            color: '#0f766e',
            fillColor: '#14b8a6',
            fillOpacity: 0.08,
            weight: 1.5,
            dashArray: '6, 6',
        }).addTo(this.map);

        this.map.fitBounds(this.radiusCircle.getBounds(), { padding: [24, 24] });
    },

    renderHospitals(hospitals, onSelect) {
        this.init();
        this.markersLayer.clearLayers();
        this.routeLayer.clearLayers();

        hospitals.forEach((h) => {
            const verified = Boolean(h.hasVerifiedDiabetesSpecialist);
            const color = verified ? '#059669' : '#d97706';
            const marker = L.circleMarker([Number(h.latitude), Number(h.longitude)], {
                radius: verified ? 9 : 7,
                fillColor: color,
                color: '#ffffff',
                weight: 2,
                opacity: 1,
                fillOpacity: 0.95,
            });

            const badge = verified
                ? '<span style="color:#166534;font-weight:600">Verified Diabetes Specialist</span>'
                : '<span style="color:#92400e;font-weight:600">General Listing (Unverified Specialist)</span>';

            marker.bindPopup(`
                <div style="min-width:200px">
                    <div class="fw-bold mb-1">${escapeHtml(h.hospitalName)}</div>
                    <div class="small mb-1">${badge}</div>
                    <div class="small text-muted mb-1">${escapeHtml(h.address || 'Address not listed')}</div>
                    ${h.distanceKm !== null && h.distanceKm !== undefined ? `<div class="small mb-2"><strong>${Number(h.distanceKm).toFixed(2)} km</strong> away</div>` : ''}
                    <a href="${escapeHtml(h.googleMapsUrl)}" target="_blank" rel="noopener" class="btn btn-sm btn-success text-white w-100">
                        Open in Google Maps
                    </a>
                </div>`);

            marker.on('click', () => {
                if (typeof onSelect === 'function') onSelect(h);
            });
            marker.addTo(this.markersLayer);
        });
    },

    async showRoute(userLat, userLng, destLat, destLng, hospitalName) {
        this.init();
        this.routeLayer.clearLayers();

        const routeInfoEl = document.getElementById('routeInfoBar');
        routeInfoEl.classList.remove('d-none');
        routeInfoEl.innerHTML = `<span class="spinner-border spinner-border-sm me-2"></span>Calculating route to <strong>${escapeHtml(hospitalName)}</strong>...`;

        const googleUrl = `https://www.google.com/maps/dir/?api=1&origin=${userLat},${userLng}&destination=${destLat},${destLng}`;

        try {
            const url = `https://router.project-osrm.org/route/v1/driving/${userLng},${userLat};${destLng},${destLat}?overview=full&geometries=geojson`;
            const res = await fetch(url);
            if (!res.ok) throw new Error('Routing service returned error');
            const data = await res.json();
            if (!data.routes || !data.routes.length) throw new Error('No driving route found');

            const route = data.routes[0];
            const distKm = (route.distance / 1000).toFixed(2);
            const mins = Math.max(1, Math.round(route.duration / 60));

            const line = L.geoJSON(route.geometry, {
                style: { color: '#0f766e', weight: 5, opacity: 0.85 },
            }).addTo(this.routeLayer);

            this.map.fitBounds(line.getBounds(), { padding: [40, 40] });

            routeInfoEl.innerHTML = `
                <div class="d-flex flex-wrap justify-content-between align-items-center gap-2">
                    <div>
                        <i class="bi bi-sign-turn-right-fill text-success me-1"></i>
                        Route to <strong>${escapeHtml(hospitalName)}</strong>:
                        <strong>${distKm} km</strong> &middot; approx. <strong>${mins} min</strong> driving (OSRM estimate)
                    </div>
                    <a href="${googleUrl}" target="_blank" rel="noopener" class="btn btn-sm btn-brand">
                        <i class="bi bi-navigation me-1"></i>Navigate in Google Maps
                    </a>
                </div>`;
        } catch {
            // Fallback: straight line indicator + Google Maps button
            const line = L.polyline([[userLat, userLng], [destLat, destLng]], {
                color: '#64748b',
                weight: 3,
                dashArray: '8, 8',
            }).addTo(this.routeLayer);
            this.map.fitBounds(line.getBounds(), { padding: [40, 40] });
            const straightKm = LocationService.haversineKm(userLat, userLng, destLat, destLng).toFixed(2);
            routeInfoEl.innerHTML = `
                <div class="d-flex flex-wrap justify-content-between align-items-center gap-2">
                    <div>
                        <i class="bi bi-info-circle me-1"></i>
                        Live road route unavailable — showing straight-line distance (~${straightKm} km) to <strong>${escapeHtml(hospitalName)}</strong>.
                    </div>
                    <a href="${googleUrl}" target="_blank" rel="noopener" class="btn btn-sm btn-brand">
                        <i class="bi bi-navigation me-1"></i>Navigate in Google Maps
                    </a>
                </div>`;
        }
    },
};
