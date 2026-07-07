document.addEventListener('DOMContentLoaded', async function () {
  const resultsPage = document.getElementById('resultsPage');
  const sortSelect = document.getElementById('sortSelect');
  const priceFilter = document.getElementById('priceFilter');
  const priceValue = document.getElementById('priceValue');
  const resetBtn = document.getElementById('resetFiltersBtn');
  const stopFilters = Array.from(document.querySelectorAll('input[type="checkbox"][id^="stop"]'));
  const timeFilters = Array.from(document.querySelectorAll('.time-filter'));
  const routeTypeFilters = Array.from(document.querySelectorAll('.route-type-filter'));
  const airportSearch = document.getElementById('airportSearch');
  const airlineFilters = Array.from(document.querySelectorAll('.airline-filter'));
  const flightGrid = document.getElementById('flightResultsGrid');
  const noFlightsMsg = document.getElementById('noFlightsMessage');
  const resultsSummary = document.getElementById('resultsSummary');
  const connectionFlightBtn = document.getElementById('connectionFlightBtn');
  const progress = document.getElementById('resultsProgress');
  const progressBar = document.getElementById('resultsProgressBar');

  if (!resultsPage) return;

  const departure = resultsPage.dataset.departure;
  const arrival = resultsPage.dataset.arrival;
  const date = resultsPage.dataset.date;
  let sort = resultsPage.dataset.sort || 'cheapest';

  let allCards = [];
  let randomFlightMode = false;

  const icons = {
    plane: '<svg viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg"><path d="M2 12h20" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/><path d="M12 2v20" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" opacity="0.5"/></svg>',
    location: '<svg viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg"><path d="M12 21s7-4.5 7-10a7 7 0 1 0-14 0c0 5.5 7 10 7 10Z" stroke="currentColor" stroke-width="1.8" stroke-linejoin="round"/><circle cx="12" cy="11" r="2.5" fill="currentColor"/></svg>',
    clock: '<svg viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg"><circle cx="12" cy="12" r="9" stroke="currentColor" stroke-width="1.8"/><path d="M12 7v5l3 2" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/></svg>',
    price: '<svg viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg"><path d="M12 3v18" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/><path d="M17 6H9a3 3 0 0 0 0 6h4a3 3 0 0 1 0 6H7" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"/></svg>'
  };

  async function fetchAndRender() {
    progress.classList.remove('d-none');
    progressBar.style.width = '10%';
    let pct = 10;
    const interval = setInterval(() => {
      pct = Math.min(90, pct + Math.random() * 20);
      progressBar.style.width = pct + '%';
    }, 150);

    try {
      const maxPrice = priceFilter.value;
      const airlines = airlineFilters.filter(c => c.checked).map(c => c.value).join(',');
      const stops = stopFilters.filter(c => c.checked).map(c => c.value).join(',');
      const timeSlots = timeFilters.filter(c => c.checked).map(c => c.value).join(',');

      const params = new URLSearchParams({
        departureCity: departure,
        arrivalCity: arrival,
        departureDate: date,
        sort,
        maxPrice,
        ...(airlines && { airlines }),
        ...(stops && { stops }),
        ...(timeSlots && { timeSlots })
      });

      const res = await fetch(`/api/search/results?${params}`);
      if (!res.ok) throw new Error(`API error: ${res.status}`);

      const { directFlights, connectingFlights } = await res.json();
      allCards = [...directFlights, ...connectingFlights];

      const visibleCards = applyClientFilters(allCards);
      randomFlightMode = false;
      renderCards(visibleCards);
      resultsSummary.textContent = `${visibleCards.length} flight${visibleCards.length !== 1 ? 's' : ''} available`;

      clearInterval(interval);
      progressBar.style.width = '100%';
      setTimeout(() => progress.classList.add('d-none'), 300);
    } catch (error) {
      console.error('Fetch error:', error);
      clearInterval(interval);
      progress.classList.add('d-none');
      resultsSummary.textContent = 'Error loading flights.';
    }
  }

  function normalizeText(value) {
    return (value || '').toString().toLowerCase();
  }

  function applyClientFilters(cards) {
    const routeTypes = routeTypeFilters.filter(c => c.checked).map(c => c.value);
    const searchTerm = normalizeText(airportSearch.value.trim());

    return cards.filter(card => {
      const isDirect = card.kind === 'direct';
      const isConnecting = !isDirect;
      if (routeTypes.length) {
        if (routeTypes.includes('direct') && !isDirect && !routeTypes.includes('connecting')) {
          return false;
        }
        if (routeTypes.includes('connecting') && !isConnecting && !routeTypes.includes('direct')) {
          return false;
        }
      }

      if (!searchTerm) return true;

      const haystack = [
        card.flightNumber,
        card.departureCode,
        card.arrivalCode,
        card.departureAirport,
        card.arrivalAirport,
        card.status
      ].concat((card.layovers || []).flatMap(l => [l.airportCode, l.airportName]))
        .map(normalizeText)
        .join(' ');

      return haystack.includes(searchTerm);
    });
  }

  function getStatusClass(status) {
    if (!status) return 'status-other';
    const key = status.toString().trim().toLowerCase();
    if (key.includes('cancel')) return 'status-cancelled';
    if (key.includes('delay')) return 'status-delayed';
    if (key.includes('sched')) return 'status-scheduled';
    return 'status-other';
  }

  function renderCards(cards) {
    flightGrid.innerHTML = '';

    if (!cards.length) {
      noFlightsMsg.classList.remove('d-none');
      return;
    }

    noFlightsMsg.classList.add('d-none');

    const cheapestPrice = Math.min(...cards.map(card => Number(card.price) || Infinity));

    cards.forEach(card => {
      const cheapest = Number(card.price) === cheapestPrice;
      const isConnecting = card.kind !== 'direct';
      const statusClass = getStatusClass(card.status);
      // Use backend-provided stopsLabel which already includes transit info
      const stopsLabel = card.stopsLabel || (isConnecting ? `${card.numStops} Stop${card.numStops === 1 ? '' : 's'}` : 'Non-Stop');
      const transitBadges = isConnecting && card.layovers && card.layovers.length
        ? card.layovers.map(l => {
            const loc = l.city ? `${l.airportCode} (${l.airportName}), ${l.city}, ${l.country || ''}` : `${l.airportCode} (${l.airportName})`;
            return `<div class="transit-badge">${icons.plane} Via ${loc} • ${l.label}</div>`;
          }).join('')
        : '';
      const durationBadge = `<span class="duration-badge" style="display:inline-block;background:${isConnecting ? '#fff3e0' : '#e8f5e9'};color:${isConnecting ? '#e65100' : '#2e7d32'};padding:4px 10px;border-radius:20px;font-weight:700;font-size:0.95rem;margin-left:6px;">${card.durationLabel}</span>`;

      // Build route steps: departure + transit stops + arrival
      const routeSteps = [];
      // Departure step
      routeSteps.push(`
        <div class="route-step">
          <div class="route-text">
            <span class="flight-detail-line">${icons.location}<strong>${card.departureCode}</strong><small>${card.departureAirport}</small></span>
          </div>
          <div class="flight-detail-line">${icons.clock}<strong>${card.departureTime}</strong></div>
        </div>
      `);
      // Transit stop(s) with city and country
      if (isConnecting && card.layovers && card.layovers.length) {
        card.layovers.forEach(layover => {
          const locationParts = [];
          if (layover.airportName) locationParts.push(layover.airportName);
          if (layover.city) locationParts.push(layover.city);
          if (layover.country) locationParts.push(layover.country);
          const locationStr = locationParts.length > 0 ? locationParts.join(', ') : layover.airportCode;
          routeSteps.push(`
            <div class="route-step route-step-transit">
              <div class="route-text">
                <span class="flight-detail-line">${icons.plane}<strong class="transit-code">${layover.airportCode}</strong><small class="transit-label">Transit: ${locationStr}</small></span>
              </div>
              <div class="flight-detail-line">${icons.clock}<strong>${layover.label || ''}</strong></div>
            </div>
          `);
        });
      }
      // Stops/duration step
      routeSteps.push(`
        <div class="route-step">
          <div class="route-text">
            <span class="flight-detail-line">${icons.plane}<strong>${stopsLabel}</strong><small>${card.durationLabel}</small></span>
          </div>
          <div class="flight-detail-line">${icons.clock}<strong>${card.arrivalTime}</strong></div>
        </div>
      `);
      // Arrival step
      routeSteps.push(`
        <div class="route-step">
          <div class="route-text">
            <strong>${card.arrivalCode}</strong>
            <small>${card.arrivalAirport}</small>
          </div>
          <div></div>
        </div>
      `);

      const column = document.createElement('div');
      column.className = 'col';

      const article = document.createElement('article');
      article.className = 'flight-card';
      article.innerHTML = `
        <div class="flight-card-top">
          <div class="flight-card-grid">
            <div class="flight-brand">
              <div class="airline-logo"><img src="${card.logoText}" alt="${card.airline} logo"></div>
              <div class="airline-meta">
                <div class="airline-name">${card.airline}</div>
                <div class="flight-number">${card.flightNumber}</div>
              </div>
            </div>

            <div class="route-summary">
              ${routeSteps.join('')}
            </div>

            <div class="flight-price">
              <span class="pill ${isConnecting ? 'pill-orange' : 'pill-green'}">${stopsLabel}</span>
              <div class="price-amount">$${Number(card.price).toFixed(2)}</div>
              <div class="price-note">${cheapest ? 'Lowest price' : 'Best available'}</div>
              <div class="flight-detail-line">${icons.price}<strong>${card.availableSeats ?? 0}</strong> / ${card.totalSeats ?? '--'} seats</div>
            </div>
          </div>
          <div class="flight-meta-row">
            <span class="status-pill ${statusClass}">${card.status || 'Scheduled'}</span>
            <span class="pill pill-soft">${stopsLabel}</span>
            ${durationBadge}
            ${cheapest ? '<span class="cheapest-badge">Cheapest</span>' : ''}
          </div>
          ${transitBadges}
        </div>

        <div class="flight-card-footer">
          <div class="seat-summary">${icons.location} Seats available <strong>${card.availableSeats ?? 0}/${card.totalSeats ?? '--'}</strong></div>
          <div class="action-column">
            <a href="${card.detailLink}" class="btn btn-sky-navy">${card.actionLabel}</a>
            <button type="button" class="btn btn-sky-navy booking-btn">Booking</button>
            <button class="btn btn-sky-navy connection-btn" data-flight-id="${card.primaryFlightId ?? card.flightId ?? ''}">Connections</button>
          </div>
        </div>
        <div class="connections-container d-none"></div>
      `;

      const bookingBtn = article.querySelector('.booking-btn');
      if (bookingBtn) {
        bookingBtn.addEventListener('click', () => {
          const flightId = card.primaryFlightId ?? card.flightId ?? card.legs?.[0]?.flightId;
          console.log('CARD DATA:', JSON.stringify(card, null, 2));
          const secondFlightId = card.secondaryFlightId ?? card.legs?.[1]?.flightId;
          const itinerary = card.legs?.map(l => l.flightId).filter(Boolean).join(',');

          // Persist selected flight data to localStorage for the booking flow
          try {
            // Handle both flat DTO (direct flights) and nested DTO (live flights)
            const depAirport = card.departureAirport || (card.departure && card.departure.airport) || '';
            const arrAirport = card.arrivalAirport || (card.arrival && card.arrival.airport) || '';
            const depCode = card.departureCode || (card.departure && card.departure.iata) || '';
            const arrCode = card.arrivalCode || (card.arrival && card.arrival.iata) || '';
            const depTime = card.departureTime || (card.departure && card.departure.time) || '';
            const arrTime = card.arrivalTime || (card.arrival && card.arrival.time) || '';

            const selected = {
              ...card,
              flightId: card.primaryFlightId ?? card.flightId ?? card.legs?.[0]?.flightId ?? null,
              firstFlightId: card.primaryFlightId ?? null,
              secondFlightId: card.secondaryFlightId ?? null,
              itinerary: card.legs?.map(l => l.flightId).filter(Boolean).join(',') ?? null,
              originFull: depAirport,
              destFull: arrAirport,
              origin: depCode,
              destination: arrCode,
              departureAirport: depAirport,
              arrivalAirport: arrAirport,
              departureCode: depCode,
              arrivalCode: arrCode,
              departure: depTime,
              arrival: arrTime,
              departureTime: depTime,
              arrivalTime: arrTime,
              duration: card.durationLabel || '',
              aircraft: card.aircraftType || '',
              travelClass: card.cabinClass || card.travelClass || 'Economy',
              price: Number(card.price ?? 0),
              status: card.status || 'Scheduled',
              kind: card.kind ?? 'direct',
              bookingSummary: `${depCode} → ${arrCode} (${card.flightNumber || ''})`,
              selectedAt: new Date().toISOString()
            };
            localStorage.setItem('selectedFlight', JSON.stringify(selected));
          } catch (e) {
            console.warn('Could not save selectedFlight to localStorage', e);
          }

          const travelClassParam = encodeURIComponent(selected.travelClass || 'Economy');
          if (flightId && secondFlightId) {
            window.location.href = `/booking/confirm?firstFlightId=${encodeURIComponent(flightId)}&secondFlightId=${encodeURIComponent(secondFlightId)}&travelClass=${travelClassParam}`;
          } else if (flightId) {
            window.location.href = `/booking/confirm?flightId=${encodeURIComponent(flightId)}&travelClass=${travelClassParam}`;
          } else if (itinerary) {
            window.location.href = `/booking/confirm?itinerary=${encodeURIComponent(itinerary)}&travelClass=${travelClassParam}`;
          } else if (card.detailLink && card.detailLink.includes('/booking/confirm')) {
            window.location.href = card.detailLink;
          } else {
            window.location.href = '/booking/confirm';
          }
        });
      }

      column.appendChild(article);
      flightGrid.appendChild(column);
    });

    const btnCount = flightGrid.querySelectorAll('.connection-btn').length;
    console.log(`[results] rendered ${cards.length} cards, connection buttons: ${btnCount}`);
  }

  function refreshAndRender() {
    randomFlightMode = false;
    const visibleCards = applyClientFilters(allCards);
    renderCards(visibleCards);
    resultsSummary.textContent = `${visibleCards.length} flight${visibleCards.length !== 1 ? 's' : ''} available`;
  }

  function getVisibleCards() {
    return applyClientFilters(allCards);
  }

  function renderRandomFlights() {
    const visible = getVisibleCards();
    if (!visible.length) {
      flightGrid.innerHTML = '';
      noFlightsMsg.classList.remove('d-none');
      resultsSummary.textContent = 'No flights available for random sample.';
      return;
    }

    const sampleSize = Math.min(visible.length, visible.length <= 4 ? visible.length : Math.floor(Math.random() * 2) + 3);
    const sample = shuffleArray(visible.slice()).slice(0, sampleSize);
    randomFlightMode = true;
    renderCards(sample);
    resultsSummary.textContent = '';
  }

  function shuffleArray(arr) {
    for (let i = arr.length - 1; i > 0; i--) {
      const j = Math.floor(Math.random() * (i + 1));
      [arr[i], arr[j]] = [arr[j], arr[i]];
    }
    return arr;
  }

  function renderMiniCard(card) {
    const isConnecting = card.kind !== 'direct';
    return `
      <div class="mini-conn-card">
        <div class="mini-airline">${card.airline} • ${card.flightNumber}</div>
        <div class="mini-route">${card.departureCode} → ${card.arrivalCode} • ${card.durationLabel}</div>
        <div class="mini-price">$${Number(card.price).toFixed(2)}</div>
      </div>
    `;
  }

  async function showRandomConnections(container, baseCardId) {
    const visible = applyClientFilters(allCards);
    const connecting = visible.filter(c => c.kind !== 'direct' && String(c.primaryFlightId ?? c.flightId ?? '') !== String(baseCardId));
    if (!connecting.length) {
      container.innerHTML = '<div class="no-conns">No connecting flights available from current results.</div>';
      container.classList.remove('d-none');
      return;
    }

    const sample = shuffleArray(connecting.slice()).slice(0, 4);
    container.innerHTML = sample.map(renderMiniCard).join('');
    container.classList.remove('d-none');
  }

  if (connectionFlightBtn) {
    connectionFlightBtn.addEventListener('click', () => {
      renderRandomFlights();
    });
  }

  sortSelect.addEventListener('change', () => {
    sort = sortSelect.value;
    fetchAndRender();
  });

  priceFilter.addEventListener('input', () => {
    priceValue.textContent = priceFilter.value;
    fetchAndRender();
  });

  stopFilters.forEach(f => f.addEventListener('change', fetchAndRender));
  timeFilters.forEach(f => f.addEventListener('change', fetchAndRender));
  airlineFilters.forEach(f => f.addEventListener('change', fetchAndRender));
  routeTypeFilters.forEach(f => f.addEventListener('change', refreshAndRender));
  airportSearch.addEventListener('input', refreshAndRender);

  resetBtn.addEventListener('click', () => {
    priceFilter.value = '5000';
    priceValue.textContent = '5000';
    stopFilters.forEach(f => f.checked = true);
    timeFilters.forEach(f => f.checked = true);
    airlineFilters.forEach(f => f.checked = true);
    routeTypeFilters.forEach(f => f.checked = true);
    airportSearch.value = '';
    fetchAndRender();
  });

  await fetchAndRender();

  // Delegate connection button clicks
  flightGrid.addEventListener('click', (ev) => {
    const btn = ev.target.closest && ev.target.closest('.connection-btn');
    if (!btn) return;
    const col = btn.closest('.col');
    if (!col) return;
    const container = col.querySelector('.connections-container');
    const flightId = btn.getAttribute('data-flight-id');
    if (!container) return;
    // Toggle: if already visible, hide
    if (!container.classList.contains('d-none')) {
      container.classList.add('d-none');
      container.innerHTML = '';
      return;
    }
    showRandomConnections(container, flightId);
  });
});
