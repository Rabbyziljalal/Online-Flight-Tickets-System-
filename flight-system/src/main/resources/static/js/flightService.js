(() => {
  const LIVE_ENDPOINT = '/api/live-flights/search';
  const CACHE_TTL_MS = 10 * 60 * 1000;
  const cache = new Map();

  function buildCacheKey(params) {
    // include route and date in the cache key so results map to the selected search
    return [params.departureAirportCode || params.departureCity || '', params.arrivalAirportCode || params.arrivalCity || '', params.departureDate || '', params.travelClass || '', params.sort || '', params.page || 1, params.limit || 10].join('|');
  }

  function normalizeLiveResponse(payload) {
    if (!payload) {
      return { flights: [], source: 'unknown', fallbackUsed: true, message: 'No payload' };
    }
    if (Array.isArray(payload.flights) || Array.isArray(payload)) {
      return {
        flights: Array.isArray(payload) ? payload : payload.flights || [],
        source: payload.source || 'live',
        fallbackUsed: payload.fallbackUsed || false,
        message: payload.message || ''
      };
    }
    return { flights: [], source: payload.source || 'live', fallbackUsed: payload.fallbackUsed || false, message: payload.message || '' };
  }

  async function searchFlights(params) {
    const key = buildCacheKey(params);
    const cached = cache.get(key);
    if (cached && cached.expiresAt > Date.now()) {
      return cached.payload;
    }

    const qs = new URLSearchParams();
    if (params.departureCity) qs.set('departureCity', params.departureCity);
    if (params.arrivalCity) qs.set('arrivalCity', params.arrivalCity);
    if (params.departureAirportCode) qs.set('departureAirportCode', params.departureAirportCode);
    if (params.arrivalAirportCode) qs.set('arrivalAirportCode', params.arrivalAirportCode);
    if (params.departureDate) qs.set('departureDate', params.departureDate);
    if (params.adults) qs.set('adults', params.adults);
    if (params.children) qs.set('children', params.children);
    if (params.infants) qs.set('infants', params.infants);
    if (params.travelClass) qs.set('travelClass', params.travelClass);
    if (params.sort) qs.set('sort', params.sort);

    try {
      const url = `${LIVE_ENDPOINT}?${qs.toString()}`;
      const response = await fetch(url, {
        headers: {
          'Accept': 'application/json'
        }
      });

      if (!response.ok) {
        throw new Error(`Live flight search failed with ${response.status}`);
      }

      const payload = await response.json();
      const resolved = normalizeLiveResponse(payload);

      cache.set(key, {
        payload: resolved,
        expiresAt: Date.now() + CACHE_TTL_MS
      });

      return resolved;
    } catch (error) {
      const fallback = { flights: [], source: 'live', fallbackUsed: true, message: error.message };
      cache.set(key, {
        payload: fallback,
        expiresAt: Date.now() + CACHE_TTL_MS
      });
      return fallback;
    }
  }

  window.flightService = {
    searchFlights,
    getMockFlights: () => []
  };
})();
