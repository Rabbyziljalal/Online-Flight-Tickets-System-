(() => {
  const rawAirports = Array.isArray(window.AIRPORTS_DATA) ? window.AIRPORTS_DATA : [];
  const airports = rawAirports
    .filter((airport) => airport && airport.code && airport.city && airport.country)
    .map((airport) => ({
      ...airport,
      code: String(airport.code).toUpperCase(),
      searchText: `${airport.code} ${airport.name} ${airport.city} ${airport.country}`.toLowerCase(),
    }));

  const popularCodes = [
    'DAC', 'DXB', 'LHR', 'JFK', 'SIN', 'HND', 'NRT', 'CDG', 'BKK', 'LAX',
    'FRA', 'AMS', 'ICN', 'DOH', 'DEL', 'BOM', 'HKG', 'PVG', 'SYD', 'MEL',
    'YYZ', 'YVR', 'GRU', 'SCL', 'JNB', 'CPT', 'CAI', 'MAD', 'BCN', 'FCO'
  ];

  const popularAirports = popularCodes
    .map((code) => airports.find((airport) => airport.code === code))
    .filter(Boolean);

  const state = {
    from: null,
    to: null,
  };

  function normalize(value) {
    return String(value || '').trim().toLowerCase().replace(/\s+/g, ' ');
  }

  function escapeHtml(value) {
    return String(value)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  function escapeRegex(value) {
    return String(value).replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
  }

  function highlight(value, query) {
    const safeValue = escapeHtml(value);
    const term = normalize(query);
    if (!term) {
      return safeValue;
    }
    const regex = new RegExp(`(${escapeRegex(term)})`, 'ig');
    return safeValue.replace(regex, '<mark>$1</mark>');
  }

  function scoreAirport(airport, query) {
    if (!query) {
      return 0;
    }

    const code = airport.code.toLowerCase();
    const city = String(airport.city).toLowerCase();
    const name = String(airport.name).toLowerCase();
    const country = String(airport.country).toLowerCase();

    let score = 0;

    if (code === query) score += 1000;
    else if (code.startsWith(query)) score += 700;
    else if (code.includes(query)) score += 350;

    if (city === query) score += 600;
    else if (city.startsWith(query)) score += 450;
    else if (city.includes(query)) score += 220;

    if (country === query) score += 400;
    else if (country.startsWith(query)) score += 260;
    else if (country.includes(query)) score += 120;

    if (name === query) score += 320;
    else if (name.startsWith(query)) score += 200;
    else if (name.includes(query)) score += 90;

    return score;
  }

  function searchAirports(query) {
    const term = normalize(query);
    if (!term) {
      return popularAirports.slice(0, 24);
    }

    const matches = [];
    for (const airport of airports) {
      const score = scoreAirport(airport, term);
      if (score > 0) {
        matches.push({ airport, score });
      }
    }

    matches.sort((left, right) => {
      if (right.score !== left.score) {
        return right.score - left.score;
      }
      const cityCompare = String(left.airport.city).localeCompare(String(right.airport.city));
      if (cityCompare !== 0) {
        return cityCompare;
      }
      return left.airport.code.localeCompare(right.airport.code);
    });

    return matches.slice(0, 40).map((entry) => entry.airport);
  }

  function airportPayload(airport) {
    return JSON.stringify({
      code: airport.code,
      name: airport.name,
      city: airport.city,
      country: airport.country,
      latitude: airport.latitude,
      longitude: airport.longitude,
    });
  }

  function readSelectedPayload(hiddenField) {
    if (!hiddenField || !hiddenField.value) {
      return null;
    }

    try {
      return JSON.parse(hiddenField.value);
    } catch (error) {
      return null;
    }
  }

  function setSelected(field, airport) {
    const { input, cityField, airportField, codeField, airportCodeField, dataField, dropdown } = field;
    const displayValue = `${airport.code} - ${airport.city}`;

    input.value = displayValue;
    input.dataset.airportCode = airport.code;
    input.dataset.airportCity = airport.city;
    input.dataset.airportCountry = airport.country;
    cityField.value = airport.city;
    if (airportField) {
      airportField.value = airport.code;
    }
    codeField.value = airport.code;
    if (airportCodeField) {
      airportCodeField.value = airport.code;
    }
    dataField.value = airportPayload(airport);
    dropdown.innerHTML = '';
    dropdown.style.display = 'none';
    input.setAttribute('aria-expanded', 'false');
  }

  function clearSelected(field) {
    const { input, cityField, airportField, codeField, airportCodeField, dataField } = field;
    delete input.dataset.airportCode;
    delete input.dataset.airportCity;
    delete input.dataset.airportCountry;
    cityField.value = '';
    if (airportField) {
      airportField.value = '';
    }
    codeField.value = '';
    if (airportCodeField) {
      airportCodeField.value = '';
    }
    dataField.value = '';
  }

  function renderDropdown(field, query) {
    const { dropdown } = field;
    const items = searchAirports(query);
    const term = normalize(query);
    dropdown.innerHTML = '';

    if (!items.length) {
      const empty = document.createElement('div');
      empty.className = 'airport-empty';
      empty.textContent = 'No airports found';
      dropdown.appendChild(empty);
      dropdown.style.display = 'block';
      return;
    }

    for (const airport of items) {
      const option = document.createElement('button');
      option.type = 'button';
      option.className = 'airport-item';
      option.setAttribute('data-code', airport.code);
      option.innerHTML = `
        <span class="airport-code">${escapeHtml(airport.code)}</span>
        <span class="airport-copy">
          <span class="airport-city">${highlight(airport.city, term)} <span class="text-muted fw-normal">${highlight(airport.country, term)}</span></span>
          <span class="airport-name">${highlight(airport.name, term)}</span>
          <span class="airport-country">${airport.latitude.toFixed(4)}, ${airport.longitude.toFixed(4)}</span>
        </span>
      `;

      option.addEventListener('mouseenter', () => {
        dropdown.querySelectorAll('.airport-item.is-active').forEach((active) => active.classList.remove('is-active'));
        option.classList.add('is-active');
      });

      option.addEventListener('click', () => {
        setSelected(field, airport);
      });

      dropdown.appendChild(option);
    }

    dropdown.style.display = 'block';
  }

  function createAutocomplete(field) {
    const { input, dropdown, cityField, codeField, dataField } = field;
    let closeTimer = null;

    function open() {
      window.clearTimeout(closeTimer);
      const selected = readSelectedPayload(dataField);
      const query = selected ? selected.city : input.value;
      renderDropdown(field, query);
      input.setAttribute('aria-expanded', 'true');
    }

    function closeSoon() {
      closeTimer = window.setTimeout(() => {
        dropdown.style.display = 'none';
        input.setAttribute('aria-expanded', 'false');
      }, 120);
    }

    input.addEventListener('focus', open);
    input.addEventListener('input', () => {
      clearSelected(field);
      renderDropdown(field, input.value);
      input.setAttribute('aria-expanded', 'true');
    });
    input.addEventListener('keydown', (event) => {
      if (event.key === 'Escape') {
        dropdown.style.display = 'none';
        input.setAttribute('aria-expanded', 'false');
      }
    });
    input.addEventListener('blur', closeSoon);
    dropdown.addEventListener('mouseenter', () => window.clearTimeout(closeTimer));
    dropdown.addEventListener('mouseleave', closeSoon);

    return { open, closeSoon, dropdown };
  }

  function setupAutocomplete(inputId, dropdownId, hiddenId) {
    const input = document.getElementById(inputId);
    const dropdown = document.getElementById(dropdownId);
    const hidden = document.getElementById(hiddenId);

    if (!input || !dropdown) {
      console.error('Element not found:', inputId, dropdownId);
      return;
    }

    if (hidden && !hidden.value) {
      hidden.value = '';
    }

    const field = inputId === 'fromInput'
      ? {
          input,
          dropdown,
          cityField: document.getElementById('departureCity'),
          airportField: document.getElementById('departureAirport'),
          codeField: document.getElementById('departureAirportCode'),
          airportCodeField: document.getElementById('departureAirport'),
          dataField: document.getElementById('departureAirportData'),
        }
      : {
          input,
          dropdown,
          cityField: document.getElementById('arrivalCity'),
          airportField: document.getElementById('arrivalAirport'),
          codeField: document.getElementById('arrivalAirportCode'),
          airportCodeField: document.getElementById('arrivalAirport'),
          dataField: document.getElementById('arrivalAirportData'),
        };

    createAutocomplete(field);
  }

  function normalizeTypedValue(value) {
    const text = String(value || '').trim();
    if (!text) {
      return '';
    }

    const dashIndex = text.indexOf(' - ');
    if (dashIndex > 0) {
      return text.slice(dashIndex + 3).trim();
    }

    return text;
  }

  document.addEventListener('DOMContentLoaded', () => {
    const fromInput = document.getElementById('fromInput');
    const toInput = document.getElementById('toInput');
    const fromDropdown = document.getElementById('fromDropdown');
    const toDropdown = document.getElementById('toDropdown');
    const departureCity = document.getElementById('departureCity');
    const arrivalCity = document.getElementById('arrivalCity');
    const departureAirport = document.getElementById('departureAirport');
    const arrivalAirport = document.getElementById('arrivalAirport');
    const departureAirportCode = document.getElementById('departureAirportCode');
    const arrivalAirportCode = document.getElementById('arrivalAirportCode');
    const departureAirportData = document.getElementById('departureAirportData');
    const arrivalAirportData = document.getElementById('arrivalAirportData');
    const flightForm = document.getElementById('flightSearchForm');

    if (!fromInput || !toInput || !fromDropdown || !toDropdown || !flightForm) {
      return;
    }

    const fromField = {
      input: fromInput,
      dropdown: fromDropdown,
      cityField: departureCity,
      airportField: departureAirport,
      codeField: departureAirportCode,
      airportCodeField: departureAirport,
      dataField: departureAirportData,
    };

    const toField = {
      input: toInput,
      dropdown: toDropdown,
      cityField: arrivalCity,
      airportField: arrivalAirport,
      codeField: arrivalAirportCode,
      airportCodeField: arrivalAirport,
      dataField: arrivalAirportData,
    };

    createAutocomplete(fromField);
    createAutocomplete(toField);
    console.log('Autocomplete initialized');

    flightForm.addEventListener('submit', () => {
      if (!departureCity.value) {
        departureCity.value = normalizeTypedValue(fromInput.value);
      }
      if (!arrivalCity.value) {
        arrivalCity.value = normalizeTypedValue(toInput.value);
      }
      if (!departureAirportCode.value) {
        departureAirportCode.value = fromInput.dataset.airportCode || '';
      }
      if (!arrivalAirportCode.value) {
        arrivalAirportCode.value = toInput.dataset.airportCode || '';
      }
    });

    document.addEventListener('click', (event) => {
      const clickedInsideFrom = event.target.closest('#fromInput, #fromDropdown');
      const clickedInsideTo = event.target.closest('#toInput, #toDropdown');

      if (!clickedInsideFrom) {
        fromDropdown.style.display = 'none';
        fromInput.setAttribute('aria-expanded', 'false');
      }

      if (!clickedInsideTo) {
        toDropdown.style.display = 'none';
        toInput.setAttribute('aria-expanded', 'false');
      }
    });

    if (fromInput.value) {
      fromInput.setAttribute('aria-expanded', 'false');
    }
    if (toInput.value) {
      toInput.setAttribute('aria-expanded', 'false');
    }
  });
})();