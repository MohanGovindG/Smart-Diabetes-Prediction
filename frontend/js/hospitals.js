/**
 * Module 7: Nearby Hospital & Diabetes Specialist Finder.
 * Works independently of login or ML prediction!
 * Merges database directory entries (which can carry admin-verified specialist badges)
 * with optional live OpenStreetMap Overpass listings (explicitly marked unverified).
 */
let currentLoc = { lat: 13.0604, lng: 80.2496, label: 'Chennai (default demo center)' };
let currentHospitals = [];

document.addEventListener('DOMContentLoaded', () => {
    renderNavbar('hospitals');
    renderFooter();
    HospitalMap.init('hospitalMap', currentLoc.lat, currentLoc.lng);

    document.getElementById('useGpsBtn').addEventListener('click', detectGpsLocation);
    document.getElementById('searchCityBtn').addEventListener('click', searchByCity);
    document.getElementById('cityQuery').addEventListener('keydown', (e) => {
        if (e.key === 'Enter') {
            e.preventDefault();
            searchByCity();
        }
    });
    document.getElementById('radiusSelect').addEventListener('change', loadHospitals);
    document.getElementById('verifiedOnlyToggle').addEventListener('change', loadHospitals);
    document.getElementById('includeOsmToggle').addEventListener('change', loadHospitals);

    // Quick preset buttons for easy demo
    document.querySelectorAll('[data-preset-lat]').forEach((btn) => {
        btn.addEventListener('click', () => {
            currentLoc = {
                lat: Number(btn.dataset.presetLat),
                lng: Number(btn.dataset.presetLng),
                label: btn.dataset.presetLabel,
            };
            updateLocationDisplay();
            loadHospitals();
        });
    });

    updateLocationDisplay();
    loadHospitals();
});

function updateLocationDisplay() {
    document.getElementById('activeLocationText').textContent =
        `${currentLoc.label} (${currentLoc.lat.toFixed(4)}, ${currentLoc.lng.toFixed(4)})`;
}

async function detectGpsLocation() {
    const btn = document.getElementById('useGpsBtn');
    btn.disabled = true;
    btn.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span>Detecting...';
    try {
        currentLoc = await LocationService.getCurrentPosition();
        showAlert('hospitalAlert', 'Current location detected. Searching nearby hospitals...', 'success');
        updateLocationDisplay();
        await loadHospitals();
    } catch (err) {
        showAlert('hospitalAlert', err.message, 'warning');
    } finally {
        btn.disabled = false;
        btn.innerHTML = '<i class="bi bi-crosshair me-1"></i>Use My Location';
    }
}

async function searchByCity() {
    const q = document.getElementById('cityQuery').value.trim();
    if (!q) return;
    const btn = document.getElementById('searchCityBtn');
    btn.disabled = true;
    try {
        currentLoc = await LocationService.geocodeCity(q);
        showAlert('hospitalAlert', `Location set to: ${currentLoc.label}`, 'info');
        updateLocationDisplay();
        await loadHospitals();
    } catch (err) {
        showAlert('hospitalAlert', err.message, 'warning');
    } finally {
        btn.disabled = false;
    }
}

async function loadHospitals() {
    const radiusKm = Number(document.getElementById('radiusSelect').value);
    const verifiedOnly = document.getElementById('verifiedOnlyToggle').checked;
    const includeOsm = document.getElementById('includeOsmToggle').checked;
    const listEl = document.getElementById('hospitalList');

    listEl.innerHTML = '<div class="text-center text-muted py-4"><span class="spinner-border spinner-border-sm me-2"></span>Searching hospitals...</div>';
    HospitalMap.setUserLocation(currentLoc.lat, currentLoc.lng, radiusKm);

    let dbResults = [];
    try {
        dbResults = await apiRequest(
            `/api/hospitals/nearby?lat=${currentLoc.lat}&lng=${currentLoc.lng}&radiusKm=${radiusKm}&verifiedOnly=${verifiedOnly}`
        );
    } catch (err) {
        showAlert('hospitalAlert', `Could not reach backend hospital directory (${err.message}).`, 'warning');
    }

    let combined = [...dbResults];

    if (includeOsm && !verifiedOnly) {
        try {
            const osmResults = await fetchOsmHospitals(currentLoc.lat, currentLoc.lng, Math.min(radiusKm, 25));
            const existingNames = new Set(combined.map((h) => h.hospitalName.toLowerCase()));
            osmResults.forEach((o) => {
                if (!existingNames.has(o.hospitalName.toLowerCase())) {
                    combined.push(o);
                }
            });
        } catch {
            // Overpass is best-effort
        }
    }

    combined.sort((a, b) => (a.distanceKm ?? 9999) - (b.distanceKm ?? 9999));
    currentHospitals = combined;

    document.getElementById('hospitalCount').textContent = `${combined.length} result${combined.length === 1 ? '' : 's'}`;
    renderHospitalList(combined);
    HospitalMap.renderHospitals(combined, selectHospital);
}

async function fetchOsmHospitals(lat, lng, radiusKm) {
    const radiusMeters = Math.round(radiusKm * 1000);
    const query = `
        [out:json][timeout:12];
        (
          node["amenity"="hospital"](around:${radiusMeters},${lat},${lng});
          way["amenity"="hospital"](around:${radiusMeters},${lat},${lng});
        );
        out center 25;`;
    const res = await fetch('https://overpass-api.de/api/interpreter', {
        method: 'POST',
        body: query,
    });
    if (!res.ok) return [];
    const data = await res.json();
    return (data.elements || [])
        .map((el) => {
            const hLat = el.lat ?? el.center?.lat;
            const hLng = el.lon ?? el.center?.lon;
            const tags = el.tags || {};
            if (!hLat || !hLng || !tags.name) return null;
            const dist = Math.round(LocationService.haversineKm(lat, lng, hLat, hLng) * 100) / 100;
            return {
                hospitalId: `osm-${el.id}`,
                hospitalName: tags.name,
                address: [tags['addr:street'], tags['addr:suburb'], tags['addr:city']].filter(Boolean).join(', ') || 'See map location (OpenStreetMap)',
                phone: tags.phone || tags['contact:phone'] || null,
                latitude: hLat,
                longitude: hLng,
                website: tags.website || tags['contact:website'] || null,
                source: 'OPENSTREETMAP_OVERPASS',
                verificationStatus: 'GENERAL_LISTING',
                hasVerifiedDiabetesSpecialist: false,
                distanceKm: dist,
                googleMapsUrl: `https://www.google.com/maps/dir/?api=1&destination=${hLat},${hLng}`,
                services: [{ serviceName: 'General Hospital (specialist unverified)', verified: false }],
            };
        })
        .filter(Boolean);
}

function renderHospitalList(hospitals) {
    const listEl = document.getElementById('hospitalList');
    if (!hospitals.length) {
        listEl.innerHTML = `
            <div class="text-center text-muted py-5">
                <i class="bi bi-hospital fs-2 d-block mb-2"></i>
                No hospitals matched within this radius. Try increasing the radius, unchecking "Verified Specialists Only", or enabling live OpenStreetMap listings.
            </div>`;
        return;
    }

    listEl.innerHTML = hospitals.map((h, idx) => {
        const verified = Boolean(h.hasVerifiedDiabetesSpecialist);
        const servicesHtml = (h.services || []).map((s) =>
            `<span class="badge me-1 mb-1 ${s.verified ? 'bg-success-subtle text-success border border-success-subtle' : 'bg-light text-secondary border'}">
                ${s.verified ? '<i class="bi bi-patch-check-fill me-1"></i>' : ''}${escapeHtml(s.serviceName)}
            </span>`
        ).join('');

        return `
        <div class="hospital-card mb-2" data-idx="${idx}" id="hcard-${idx}">
            <div class="d-flex justify-content-between align-items-start gap-2 mb-1">
                <div class="fw-bold">${escapeHtml(h.hospitalName)}</div>
                <span class="badge bg-light text-dark border text-nowrap">${h.distanceKm !== null && h.distanceKm !== undefined ? `${Number(h.distanceKm).toFixed(2)} km` : '—'}</span>
            </div>
            <div class="mb-2 d-flex flex-wrap align-items-center gap-1">
                ${verified
                    ? '<span class="badge-verified"><i class="bi bi-patch-check-fill me-1"></i>Verified Diabetes Specialist</span>'
                    : '<span class="badge-general"><i class="bi bi-building me-1"></i>General Hospital Listing</span>'}
                <span class="badge bg-light text-muted border" style="font-size:0.7rem">${escapeHtml(h.source || 'DIRECTORY')}</span>
            </div>
            <div class="small text-muted mb-1"><i class="bi bi-geo-alt me-1"></i>${escapeHtml(h.address || 'Address not listed')}</div>
            ${h.phone ? `<div class="small text-muted mb-2"><i class="bi bi-telephone me-1"></i>${escapeHtml(h.phone)}</div>` : ''}
            <div class="mb-2">${servicesHtml}</div>
            <div class="d-flex flex-wrap gap-2 mt-2">
                <button class="btn btn-sm btn-brand" onclick="event.stopPropagation(); selectHospitalByIdx(${idx})">
                    <i class="bi bi-sign-turn-right me-1"></i>Show Route
                </button>
                <a class="btn btn-sm btn-outline-secondary" href="${escapeHtml(h.googleMapsUrl)}" target="_blank" rel="noopener" onclick="event.stopPropagation()">
                    <i class="bi bi-box-arrow-up-right me-1"></i>Google Maps
                </a>
                ${h.website ? `<a class="btn btn-sm btn-outline-brand" href="${escapeHtml(h.website)}" target="_blank" rel="noopener" onclick="event.stopPropagation()">Website</a>` : ''}
            </div>
        </div>`;
    }).join('');

    listEl.querySelectorAll('.hospital-card').forEach((card) => {
        card.addEventListener('click', () => selectHospitalByIdx(Number(card.dataset.idx)));
    });
}

function selectHospitalByIdx(idx) {
    const h = currentHospitals[idx];
    if (!h) return;
    document.querySelectorAll('.hospital-card').forEach((el) => el.classList.remove('selected'));
    const card = document.getElementById(`hcard-${idx}`);
    if (card) {
        card.classList.add('selected');
        card.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
    }
    selectHospital(h);
}

function selectHospital(h) {
    HospitalMap.showRoute(currentLoc.lat, currentLoc.lng, Number(h.latitude), Number(h.longitude), h.hospitalName);
}
