document.addEventListener('DOMContentLoaded', function () {
  const fromInput = document.getElementById('fromInput');
  const toInput = document.getElementById('toInput');
  const fromList = document.getElementById('fromList');
  const toList = document.getElementById('toList');
  const swapBtn = document.getElementById('swapBtn');
  const passengerBtn = document.getElementById('passengerBtn');
  const passengerPanel = document.getElementById('passengerPanel');
  const flightForm = document.getElementById('flightSearchForm');
  const progress = document.getElementById('searchProgress');
  const progressInner = document.getElementById('progressInner');
  const tripTypeInput = document.getElementById('tripTypeInput');
  const onewayBtn = document.getElementById('onewayBtn');
  const roundtripBtn = document.getElementById('roundtripBtn');
  const returnDateWrapper = document.getElementById('returnDateWrapper');
  const adultsInput = document.getElementById('adultsInput');
  const childrenInput = document.getElementById('childrenInput');
  const infantsInput = document.getElementById('infantsInput');
  const travelClassInput = document.getElementById('travelClassInput');
  const classSelect = document.getElementById('classSelect');

  let passengers = { adults: 1, children: 0, infants: 0 };

  function renderPassengerBtn() {
    const total = passengers.adults + passengers.children + passengers.infants;
    passengerBtn.textContent = `${total} Passenger${total>1? 's':''}`;
    if (adultsInput) adultsInput.value = String(passengers.adults);
    if (childrenInput) childrenInput.value = String(passengers.children);
    if (infantsInput) infantsInput.value = String(passengers.infants);
  }
  renderPassengerBtn();

  document.querySelectorAll('.passenger-increase').forEach(btn => {
    btn.addEventListener('click', () => {
      const type = btn.dataset.type;
      passengers[type] = Math.min((passengers[type]||0)+1, type==='infants'?2:9);
      document.getElementById(type+'Count').textContent = passengers[type];
      renderPassengerBtn();
    });
  });
  document.querySelectorAll('.passenger-decrease').forEach(btn => {
    btn.addEventListener('click', () => {
      const type = btn.dataset.type;
      passengers[type] = Math.max((passengers[type]||0)-1, type==='adults'?1:0);
      document.getElementById(type+'Count').textContent = passengers[type];
      renderPassengerBtn();
    });
  });

  passengerBtn.addEventListener('click', (e) => {
    passengerPanel.classList.toggle('d-none');
  });

  document.addEventListener('click', (e) => {
    if (!passengerPanel.contains(e.target) && e.target !== passengerBtn) {
      passengerPanel.classList.add('d-none');
    }
  });

  swapBtn.addEventListener('click', () => {
    const a = fromInput.value;
    fromInput.value = toInput.value;
    toInput.value = a;
  });

  function debounce(fn, wait) {
    let t;
    return function (...args) {
      clearTimeout(t);
      t = setTimeout(() => fn.apply(this, args), wait);
    };
  }

  async function fetchAirports(q) {
    try {
      const res = await fetch(`/api/airports?q=${encodeURIComponent(q)}`);
      if (!res.ok) return [];
      return await res.json();
    } catch (e) {
      return [];
    }
  }

  function renderList(container, items, input) {
    container.innerHTML = '';
    if (!items.length) {
      container.style.display = 'none';
      container.setAttribute('aria-hidden', 'true');
      return;
    }
    items.forEach(item => {
      const div = document.createElement('div');
      div.className = 'autocomplete-item';
      div.textContent = `${item.city} (${item.code}) — ${item.name}`;
      div.dataset.value = item.city;
      div.addEventListener('click', () => {
        input.value = div.dataset.value;
        container.innerHTML = '';
        container.style.display = 'none';
      });
      container.appendChild(div);
    });
    container.style.display = 'block';
    container.setAttribute('aria-hidden', 'false');
  }

  const handleInput = debounce(async (ev, listEl, inputEl) => {
    const q = inputEl.value.trim();
    if (q.length < 3) {
      listEl.innerHTML = '';
      listEl.style.display = 'none';
      return;
    }
    const hits = await fetchAirports(q);
    renderList(listEl, hits, inputEl);
  }, 300);

  fromInput.addEventListener('input', (e) => handleInput(e, fromList, fromInput));
  toInput.addEventListener('input', (e) => handleInput(e, toList, toInput));

  // recent searches
  function loadRecent() {
    try {
      return JSON.parse(localStorage.getItem('recentSearches')||'[]');
    } catch { return []; }
  }
  function saveRecent(obj) {
    const list = loadRecent();
    const key = `${obj.from}|${obj.to}|${obj.date}`;
    const filtered = list.filter(i=>i.key!==key);
    filtered.unshift({...obj, key});
    localStorage.setItem('recentSearches', JSON.stringify(filtered.slice(0,5)));
  }

  function showRecent(container, inputEl) {
    const recent = loadRecent().filter(r => r.from.toLowerCase().includes(inputEl.value.toLowerCase()) || r.to.toLowerCase().includes(inputEl.value.toLowerCase()));
    if (!recent.length) return;
    const items = recent.map(r => ({city: r.from, code: '', name: `Recent — ${r.date}`}));
    renderList(container, items, inputEl);
  }

  fromInput.addEventListener('focus', () => showRecent(fromList, fromInput));
  toInput.addEventListener('focus', () => showRecent(toList, toInput));

  // trip toggle
  onewayBtn.addEventListener('click', () => {
    tripTypeInput.value = 'oneway';
    onewayBtn.classList.add('active');
    roundtripBtn.classList.remove('active');
    returnDateWrapper.classList.add('d-none');
  });
  roundtripBtn.addEventListener('click', () => {
    tripTypeInput.value = 'roundtrip';
    roundtripBtn.classList.add('active');
    onewayBtn.classList.remove('active');
    returnDateWrapper.classList.remove('d-none');
  });

  classSelect.addEventListener('change', () => {
    if (travelClassInput) travelClassInput.value = classSelect.value;
  });

  // progress bar + submit handling
  flightForm.addEventListener('submit', (e) => {
    if (travelClassInput) travelClassInput.value = classSelect.value;
    // build recent search
    const payload = {
      from: fromInput.value,
      to: toInput.value,
      date: document.getElementById('departureDate').value,
      adults: passengers.adults,
      children: passengers.children,
      infants: passengers.infants,
      travelClass: classSelect.value
    };
    saveRecent(payload);

    progress.classList.remove('d-none');
    progressInner.style.width = '10%';
    let pct = 10;
    const iv = setInterval(() => {
      pct = Math.min(90, pct + Math.random()*15);
      progressInner.style.width = pct + '%';
    }, 250);

    // allow navigation to proceed after tiny delay so progress shows
    setTimeout(() => {
      clearInterval(iv);
      progressInner.style.width = '100%';
      flightForm.submit();
    }, 600);

    e.preventDefault();
  });

  // keyboard handling hide lists on esc
  document.addEventListener('keydown', (e) => {
    if (e.key === 'Escape') {
      fromList.innerHTML = '';
      toList.innerHTML = '';
    }
  });

});
