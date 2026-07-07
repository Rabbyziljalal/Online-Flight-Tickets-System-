document.addEventListener('DOMContentLoaded', function () {
  const form = document.getElementById('bookingFlowForm');
  if (!form) return;

  const tabs = Array.from(document.querySelectorAll('.booking-tab'));
  const panels = Array.from(document.querySelectorAll('.booking-step-panel'));
  const nextButtons = Array.from(document.querySelectorAll('.step-next'));
  const prevButtons = Array.from(document.querySelectorAll('.step-prev'));
  const stepIndicators = Array.from(document.querySelectorAll('[data-step-indicator]'));
  const summaryName = document.getElementById('summaryName');
  const summaryPassport = document.getElementById('summaryPassport');
  const summaryEmail = document.getElementById('summaryEmail');
  const summaryPhone = document.getElementById('summaryPhone');
  const reviewName = document.getElementById('reviewName');
  const reviewDob = document.getElementById('reviewDob');
  const reviewPassport = document.getElementById('reviewPassport');
  const reviewNationality = document.getElementById('reviewNationality');
  const reviewEmail = document.getElementById('reviewEmail');
  const reviewPhone = document.getElementById('reviewPhone');
  const bookingConfirmed = form.dataset.confirmed === 'true';

  const fields = {
    title: form.querySelector('[name="title"]'),
    firstName: form.querySelector('[name="firstName"]'),
    lastName: form.querySelector('[name="lastName"]'),
    dateOfBirth: form.querySelector('[name="dateOfBirth"]'),
    passportNumber: form.querySelector('[name="passportNumber"]'),
    nationality: form.querySelector('[name="nationality"]'),
    email: form.querySelector('[name="email"]'),
    phone: form.querySelector('[name="phone"]')
  };

  let currentStep = 1;

  function fullName() {
    const title = fields.title.value ? `${fields.title.value} ` : '';
    return `${title}${fields.firstName.value || ''} ${fields.lastName.value || ''}`.trim();
  }

  function syncSummaries() {
    const name = fullName() || '-';
    const passport = fields.passportNumber.value || '-';
    const email = fields.email.value || '-';
    const phone = fields.phone.value || '-';
    const dob = fields.dateOfBirth.value || '-';
    const nationality = fields.nationality.value || '-';

    if (summaryName) summaryName.textContent = name;
    if (summaryPassport) summaryPassport.textContent = passport;
    if (summaryEmail) summaryEmail.textContent = email;
    if (summaryPhone) summaryPhone.textContent = phone;
    if (reviewName) reviewName.textContent = name;
    if (reviewDob) reviewDob.textContent = dob;
    if (reviewPassport) reviewPassport.textContent = passport;
    if (reviewNationality) reviewNationality.textContent = nationality;
    if (reviewEmail) reviewEmail.textContent = email;
    if (reviewPhone) reviewPhone.textContent = phone;

    // Save passenger details to localStorage for PDF generation
    saveBookingData('passenger', {
      title: fields.title.value || '',
      firstName: fields.firstName.value || '',
      lastName: fields.lastName.value || '',
      fullName: name,
      dateOfBirth: dob,
      passportNumber: passport,
      nationality: nationality,
      email: email,
      phone: phone
    });
  }

  // Save booking data to localStorage
  function saveBookingData(key, data) {
    try {
      const existing = JSON.parse(localStorage.getItem('bookingData') || '{}');
      existing[key] = data;
      localStorage.setItem('bookingData', JSON.stringify(existing));
    } catch (e) { console.warn('Failed to save booking data', e); }
  }

  // Load booking data from localStorage
  function loadBookingData(key) {
    try {
      const existing = JSON.parse(localStorage.getItem('bookingData') || '{}');
      return existing[key] || {};
    } catch (e) { return {}; }
  }

  // Save payment details when entered
  function savePaymentData() {
    const cardholderName = form.querySelector('[name="cardholderName"]')?.value || '';
    const cardNumber = form.querySelector('[name="cardNumber"]')?.value || '';
    const cardExpiry = form.querySelector('[name="cardExpiry"]')?.value || '';
    const cardCvv = form.querySelector('[name="cardCvv"]')?.value || '';
    saveBookingData('payment', {
      cardholderName,
      cardNumber,
      cardExpiry,
      cardCvv
    });
  }

  // Attach payment field listeners
  const paymentFields = ['cardholderName', 'cardNumber', 'cardExpiry', 'cardCvv'];
  paymentFields.forEach(name => {
    const field = form.querySelector(`[name="${name}"]`);
    if (field) {
      field.addEventListener('input', savePaymentData);
      field.addEventListener('change', savePaymentData);
    }
  });

  // Clear stored passenger/payment data from localStorage for a fresh new booking.
  // Keep selectedFlight intact so flight details are available for PDF generation.
  function clearOldBookingData() {
    try {
      // Only remove passenger/payment data, keep selectedFlight for PDF use
      var existing = JSON.parse(localStorage.getItem('bookingData') || '{}');
      delete existing.passenger;
      delete existing.payment;
      delete existing.seat;
      localStorage.setItem('bookingData', JSON.stringify(existing));
      sessionStorage.removeItem('passengerDetails');
      sessionStorage.removeItem('bookingData');
      // Reset form fields to empty
      Object.values(fields).forEach(function (field) {
        if (field) {
          if (field.tagName === 'SELECT') {
            field.selectedIndex = 0;
          } else {
            field.value = '';
          }
        }
      });
      // Reset payment fields
      paymentFields.forEach(function (name) {
        var field = form.querySelector('[name="' + name + '"]');
        if (field) field.value = '';
      });
    } catch (e) { console.warn('Failed to clear old booking data', e); }
  }

  function restoreBookingState() {
    const passenger = loadBookingData('passenger');
    if (passenger) {
      if (fields.title && passenger.title) fields.title.value = passenger.title;
      if (fields.firstName && passenger.firstName) fields.firstName.value = passenger.firstName;
      if (fields.lastName && passenger.lastName) fields.lastName.value = passenger.lastName;
      if (fields.dateOfBirth && passenger.dateOfBirth) fields.dateOfBirth.value = passenger.dateOfBirth;
      if (fields.passportNumber && passenger.passportNumber) fields.passportNumber.value = passenger.passportNumber;
      if (fields.nationality && passenger.nationality) fields.nationality.value = passenger.nationality;
      if (fields.email && passenger.email) fields.email.value = passenger.email;
      if (fields.phone && passenger.phone) fields.phone.value = passenger.phone;
    }

    const payment = loadBookingData('payment');
    if (payment) {
      paymentFields.forEach((name) => {
        const field = form.querySelector(`[name="${name}"]`);
        if (field && payment[name]) field.value = payment[name];
      });
    }
  }

  function showStep(step) {
    currentStep = step;
    tabs.forEach((tab, idx) => tab.classList.toggle('active', idx + 1 === step));
    panels.forEach((panel, idx) => panel.classList.toggle('d-none', idx + 1 !== step));
    stepIndicators.forEach((dot, idx) => dot.classList.toggle('active', idx + 1 <= step));
    syncSummaries();
  }

  nextButtons.forEach((btn) => btn.addEventListener('click', () => {
    const panel = btn.closest('.booking-step-panel');
    if (!panel) return;
    if (currentStep === 1) {
      // Only validate required fields inside the current visible step panel
      const requiredFields = Array.from(panel.querySelectorAll('[required]'));
      const invalid = requiredFields.find(f => !f.value || !f.checkValidity());
      if (invalid) {
        invalid.reportValidity();
        return;
      }
    }
    showStep(Math.min(3, currentStep + 1));
  }));

  prevButtons.forEach((btn) => btn.addEventListener('click', () => showStep(Math.max(1, currentStep - 1))));

  tabs.forEach((tab) => tab.addEventListener('click', () => showStep(Number(tab.dataset.step))));
  Object.values(fields).forEach((field) => field.addEventListener('input', syncSummaries));
  Object.values(fields).forEach((field) => field.addEventListener('change', syncSummaries));

  form.addEventListener('submit', () => {
    savePaymentData();
    syncSummaries();
    if (!bookingConfirmed) {
      showStep(3);
    }
  });

  // Only restore saved passenger data when editing an existing confirmed booking.
  // For new bookings, clear any old stored data so the form starts blank.
  if (bookingConfirmed) {
    restoreBookingState();
    showStep(3);
  } else {
    clearOldBookingData();
    showStep(1);
  }

  syncSummaries();

  // ── PDF Download ─────────────────────────────────────────────────
  const downloadPdfBtn = document.getElementById('downloadPdfBtn');
  if (downloadPdfBtn) {
    downloadPdfBtn.addEventListener('click', function () {
      try {
        generateBookingPdf();
      } catch (err) {
        console.error('PDF generation failed:', err);
        alert('Unable to generate PDF. Please try again.');
      }
    });
  }

  function generateBookingPdf() {
    // @ts-ignore — jsPDF loaded locally
    const { jsPDF } = window.jspdf;
    if (!jsPDF) {
      alert('PDF library not loaded. Please refresh and try again.');
      return;
    }

    // ── Load all booking data from localStorage ──
    const selRaw = localStorage.getItem('selectedFlight');
    const sel = selRaw ? JSON.parse(selRaw) : {};
    const bookingData = loadBookingData('passenger') || {};
    const paymentData = loadBookingData('payment') || {};

    // ── Fallback: read passenger data from form fields if localStorage is empty ──
    if (!bookingData.fullName || bookingData.fullName === '-') {
      const fn = fields.firstName ? fields.firstName.value : '';
      const ln = fields.lastName ? fields.lastName.value : '';
      const ttl = fields.title ? fields.title.value : '';
      if (fn || ln) {
        bookingData.fullName = ((ttl ? ttl + ' ' : '') + fn + ' ' + ln).trim();
        bookingData.firstName = fn;
        bookingData.lastName = ln;
        bookingData.title = ttl;
      }
    }
    if (!bookingData.dateOfBirth || bookingData.dateOfBirth === '-') {
      bookingData.dateOfBirth = fields.dateOfBirth ? fields.dateOfBirth.value || '-' : '-';
    }
    if (!bookingData.passportNumber || bookingData.passportNumber === '-') {
      bookingData.passportNumber = fields.passportNumber ? fields.passportNumber.value || '-' : '-';
    }
    if (!bookingData.nationality || bookingData.nationality === '-') {
      bookingData.nationality = fields.nationality ? fields.nationality.value || '-' : '-';
    }
    if (!bookingData.email || bookingData.email === '-') {
      bookingData.email = fields.email ? fields.email.value || '-' : '-';
    }
    if (!bookingData.phone || bookingData.phone === '-') {
      bookingData.phone = fields.phone ? fields.phone.value || '-' : '-';
    }

    // ── Fallback: read payment data from form fields if localStorage is empty ──
    if (!paymentData.cardholderName) {
      const chField = form.querySelector('[name="cardholderName"]');
      if (chField) paymentData.cardholderName = chField.value || '';
    }
    if (!paymentData.cardNumber) {
      const cnField = form.querySelector('[name="cardNumber"]');
      if (cnField) paymentData.cardNumber = cnField.value || '';
    }
    if (!paymentData.cardExpiry) {
      const ceField = form.querySelector('[name="cardExpiry"]');
      if (ceField) paymentData.cardExpiry = ceField.value || '';
    }

    const doc = new jsPDF({ orientation: 'portrait', unit: 'mm', format: 'a4' });
    const pageW = 210;
    const margin = 20;
    const contentW = pageW - margin * 2;
    let y = margin;

    // Colors
    const navy = [27, 43, 94];
    const gold = [232, 160, 32];
    const dark = [24, 37, 68];
    const gray = [120, 130, 150];
    const white = [255, 255, 255];

    // ── Header band ──
    doc.setFillColor(...navy);
    doc.rect(0, 0, pageW, 42, 'F');
    doc.setTextColor(...white);
    doc.setFont('helvetica', 'bold');
    doc.setFontSize(22);
    doc.text('FlyNova.com', margin, 18);
    doc.setFont('helvetica', 'normal');
    doc.setFontSize(11);
    doc.text('Booking Confirmation', margin, 26);
    doc.setFontSize(9);
    doc.text('Generated: ' + new Date().toLocaleString(), margin, 34);

    // Gold accent line
    doc.setFillColor(...gold);
    doc.rect(0, 42, pageW, 1.5, 'F');
    y = 52;

    // ── Booking Reference ──
    const refEl = document.querySelector('.confirmation-summary .summary-line strong');
    const statusEl = document.querySelectorAll('.confirmation-summary .summary-line strong')[1];
    const totalEl = document.querySelectorAll('.confirmation-summary .summary-line strong')[2];

    const bookingRef = refEl ? refEl.textContent.trim() : 'N/A';
    const bookingStatus = statusEl ? statusEl.textContent.trim() : 'CONFIRMED';
    let bookingTotal = totalEl ? totalEl.textContent.trim() : '0.00';
    bookingTotal = bookingTotal.replace(/^\$/, '').trim();

    if (refEl) {
      doc.setFillColor(240, 244, 255);
      doc.roundedRect(margin, y, contentW, 22, 3, 3, 'F');
      doc.setFont('helvetica', 'bold');
      doc.setFontSize(10);
      doc.setTextColor(...gray);
      doc.text('BOOKING REFERENCE', margin + 6, y + 8);
      doc.setFontSize(16);
      doc.setTextColor(...navy);
      doc.text(bookingRef, margin + 6, y + 17);
      doc.setFont('helvetica', 'normal');
      doc.setFontSize(10);
      doc.setTextColor(...dark);
      doc.text('Status: ' + bookingStatus, margin + 100, y + 8);
      doc.text('Total: $' + bookingTotal, margin + 100, y + 17);
      y += 30;
    }

    // ── Helper to draw a section ──
    function drawSection(title, rows) {
      if (y > 250) { doc.addPage(); y = margin; }
      doc.setFillColor(...navy);
      doc.roundedRect(margin, y, contentW, 8, 2, 2, 'F');
      doc.setTextColor(...white);
      doc.setFont('helvetica', 'bold');
      doc.setFontSize(10);
      doc.text(title, margin + 5, y + 5.5);
      y += 11;

      rows.forEach(function (row, idx) {
        if (y > 275) { doc.addPage(); y = margin; }
        if (idx % 2 === 0) {
          doc.setFillColor(248, 250, 255);
          doc.rect(margin, y, contentW, 7, 'F');
        }
        doc.setFont('helvetica', 'bold');
        doc.setFontSize(9);
        doc.setTextColor(...gray);
        doc.text(row.label, margin + 5, y + 5);
        doc.setFont('helvetica', 'normal');
        doc.setTextColor(...dark);
        const val = row.value || '-';
        const lines = doc.splitTextToSize(val, contentW - 55);
        doc.text(lines[0], margin + 50, y + 5);
        y += 7 + (lines.length > 1 ? (lines.length - 1) * 5 : 0);
      });
      y += 4;
    }

    // ── Flight Details ──
    const depAirport = sel.departureAirport || sel.originFull || sel.origin || '';
    const arrAirport = sel.arrivalAirport || sel.destFull || sel.destination || '';
    const depTime = sel.departureTime || sel.departure || '';
    const arrTime = sel.arrivalTime || sel.arrival || '';

    drawSection('FLIGHT DETAILS', [
      { label: 'Airline', value: sel.airline || sel.airlineName || 'N/A' },
      { label: 'Flight Number', value: sel.flightNumber || 'N/A' },
      { label: 'Departure Airport', value: depAirport },
      { label: 'Arrival Airport', value: arrAirport },
      { label: 'Departure Time', value: depTime },
      { label: 'Arrival Time', value: arrTime },
      { label: 'Duration', value: sel.durationLabel || sel.duration || 'N/A' },
      { label: 'Flight Type', value: sel.kind === 'connecting' ? 'Connecting' : 'Direct' },
      { label: 'Travel Class', value: sel.travelClass || 'Economy' },
      { label: 'Aircraft', value: sel.aircraft || sel.aircraftType || 'Airbus A320' }
    ]);

    // ── Passenger Details (from localStorage) ──
    drawSection('PASSENGER DETAILS', [
      { label: 'Full Name', value: bookingData.fullName || 'N/A' },
      { label: 'Date of Birth', value: bookingData.dateOfBirth || 'N/A' },
      { label: 'Passport Number', value: bookingData.passportNumber || 'N/A' },
      { label: 'Nationality', value: bookingData.nationality || 'N/A' },
      { label: 'Email', value: bookingData.email || 'N/A' },
      { label: 'Phone', value: bookingData.phone || 'N/A' }
    ]);

    // ── Seat Selection ──
    drawSection('SEAT SELECTION', [
      { label: 'Selected Seat', value: 'Not selected - choose after check-in' },
      { label: 'Aircraft', value: sel.aircraft || sel.aircraftType || 'Airbus A320' },
      { label: 'Cabin Layout', value: '3-3 (A-B-C | D-E-F)' }
    ]);

    // ── Payment (from localStorage) ──
    const cardNumber = paymentData.cardNumber || '';
    const maskedCard = cardNumber ? '**** **** **** ' + cardNumber.replace(/\s/g, '').slice(-4) : 'N/A';
    const totalPriceInput = document.querySelector('input[name="totalPrice"]');
    const totalPriceValue = totalPriceInput?.value || bookingTotal || '0.00';
    drawSection('PAYMENT', [
      { label: 'Cardholder', value: paymentData.cardholderName || 'N/A' },
      { label: 'Card Number', value: maskedCard },
      { label: 'Expiry Date', value: paymentData.cardExpiry || 'N/A' },
      { label: 'Total Price', value: '$' + totalPriceValue.replace(/^\$/, '').trim() }
    ]);

    // ── Footer ──
    const footerY = 285;
    doc.setDrawColor(...gold);
    doc.setLineWidth(0.5);
    doc.line(margin, footerY, pageW - margin, footerY);
    doc.setFont('helvetica', 'normal');
    doc.setFontSize(8);
    doc.setTextColor(...gray);
    doc.text('FlyNova.com — This is an automatically generated booking confirmation.', margin, footerY + 5);
    doc.text('For support, visit www.flynova.com or contact support@flynova.com', margin, footerY + 10);

    // Save
    const refText = bookingRef.replace(/\s+/g, '_');
    doc.save('FlyNova_Booking_' + refText + '.pdf');
  }
});
