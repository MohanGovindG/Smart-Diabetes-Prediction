/**
 * Module 6: Browser Geolocation + Manual Fallback + Geocoding via Nominatim.
 * Coordinates are kept in memory only and NEVER permanently stored in the DB.
 */
const LocationService = {
    getCurrentPosition() {
        return new Promise((resolve, reject) => {
            if (!navigator.geolocation) {
                reject(new Error('Geolocation is not supported by your browser.'));
                return;
            }
            navigator.geolocation.getCurrentPosition(
                (pos) => resolve({
                    lat: pos.coords.latitude,
                    lng: pos.coords.longitude,
                    accuracy: pos.coords.accuracy,
                    label: 'Current GPS location',
                }),
                (err) => {
                    let msg = 'Unable to retrieve your location.';
                    if (err.code === err.PERMISSION_DENIED) {
                        msg = 'Location access was denied. Please use manual city/coordinate search below.';
                    } else if (err.code === err.POSITION_UNAVAILABLE) {
                        msg = 'Location information is unavailable.';
                    } else if (err.code === err.TIMEOUT) {
                        msg = 'Location request timed out.';
                    }
                    reject(new Error(msg));
                },
                { enableHighAccuracy: true, timeout: 10000, maximumAge: 60000 }
            );
        });
    },

    async geocodeCity(query) {
        const url = `https://nominatim.openstreetmap.org/search?format=json&limit=1&q=${encodeURIComponent(query)}`;
        const res = await fetch(url, { headers: { Accept: 'application/json' } });
        if (!res.ok) throw new Error('Geocoding lookup failed.');
        const data = await res.json();
        if (!data || !data.length) throw new Error(`No location found for "${query}".`);
        return {
            lat: Number(data[0].lat),
            lng: Number(data[0].lon),
            label: data[0].display_name,
        };
    },

    haversineKm(lat1, lon1, lat2, lon2) {
        const R = 6371;
        const dLat = ((lat2 - lat1) * Math.PI) / 180;
        const dLon = ((lon2 - lon1) * Math.PI) / 180;
        const a = Math.sin(dLat / 2) ** 2
            + Math.cos((lat1 * Math.PI) / 180)
            * Math.cos((lat2 * Math.PI) / 180)
            * Math.sin(dLon / 2) ** 2;
        return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    },
};
