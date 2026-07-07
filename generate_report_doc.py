from docx import Document
from docx.shared import Pt, Inches, RGBColor
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.enum.style import WD_STYLE_TYPE
import re

doc = Document()

# Set default font
style = doc.styles['Normal']
font = style.font
font.name = 'Times New Roman'
font.size = Pt(12)
style.paragraph_format.line_spacing = 1.25

# Title
title = doc.add_heading('SPECIALIZED COURSE DESIGN II REPORT', level=0)
title.alignment = WD_ALIGN_PARAGRAPH.CENTER
for run in title.runs:
    run.font.name = 'Times New Roman'
    run.font.size = Pt(16)

# Subtitle
sub = doc.add_paragraph()
sub.alignment = WD_ALIGN_PARAGRAPH.CENTER
run = sub.add_run('FlyNova \u2013 Online Flight Tickets Booking System')
run.font.name = 'Times New Roman'
run.font.size = Pt(14)
run.bold = True

# Info block
info_items = [
    ('Major:', 'Computer Science and Technology'),
    ('Student ID:', '[Your Student ID]'),
    ('Name:', '[Your Name]'),
    ('Tutor:', 'Rui Huang'),
    ('Department:', 'Department of Computer Science and Technology'),
    ('Date:', 'June 2026'),
]
for label, value in info_items:
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = p.add_run(f'{label} {value}')
    run.font.name = 'Times New Roman'
    run.font.size = Pt(12)

doc.add_page_break()

# Helper function to add a section
def add_section(title_text, level=1):
    h = doc.add_heading(title_text, level=level)
    for run in h.runs:
        run.font.name = 'Times New Roman'
    return h

def add_body(text):
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
    run = p.add_run(text)
    run.font.name = 'Times New Roman'
    run.font.size = Pt(12)
    p.paragraph_format.line_spacing = 1.25
    return p

def add_code(code_text):
    p = doc.add_paragraph()
    run = p.add_run(code_text)
    run.font.name = 'Times New Roman'
    run.font.size = Pt(10)
    p.paragraph_format.line_spacing = 1.0
    return p

# ========== COURSE OBJECTIVE ASSESSMENT ==========
add_section('Course Objective Assessment')

add_section('Course Objective 1: Theory-Practice Integration & Problem Analysis (40 points)', 2)

objectives_1 = [
    ('1. Foundational Knowledge & Engineering Analysis:', 'The project demonstrates the ability to analyze and design solutions for real-world engineering problems by building a complete flight booking system.'),
    ('2. Self-Learning & Innovation:', 'Used extensive online resources, documentation (Spring Boot, Thymeleaf, Hibernate), and open-source references to independently acquire new skills in web development, database design, and security implementation.'),
    ('3. Data Structures & Algorithm Design:', 'Implemented data processing algorithms including: flight search with filtering, seat availability matrix management, booking reference generation, and multi-leg connecting flight itinerary construction.'),
    ('4. Human-Computer Interaction Design:', 'Designed a user-friendly UI with Thymeleaf templates for flight search, booking flow, check-in process, seat selection with visual aircraft seat maps, and an admin dashboard.'),
]
for title_text, body_text in objectives_1:
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
    run = p.add_run(title_text + ' ')
    run.font.name = 'Times New Roman'
    run.font.size = Pt(12)
    run.bold = True
    run = p.add_run(body_text)
    run.font.name = 'Times New Roman'
    run.font.size = Pt(12)
    p.paragraph_format.line_spacing = 1.25

add_section('Course Objective 2: Software Development Practice (40 points)', 2)

objectives_2 = [
    ('5. Resource Integration & Modeling:', 'Integrated MySQL database with JPA/Hibernate ORM, AviationStack live flight API, and DeepSeek AI chatbot service, selecting appropriate data structures and storage methods.'),
    ('6. Programming & Platform Selection:', 'Used Java with Spring Boot 3.2.6, Spring Security, Spring Data JPA, Thymeleaf templates, MySQL database, and Maven build tool.'),
    ('7. Debugging & Testing:', 'Employed IDE debugging tools, Hibernate SQL logging, unit testing with JUnit, and manual functional testing for all user workflows.'),
    ('8. Sustainability Considerations:', 'Implemented input validation, CSRF protection, password encryption with BCrypt, error handling, and session management for security.'),
]
for title_text, body_text in objectives_2:
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
    run = p.add_run(title_text + ' ')
    run.font.name = 'Times New Roman'
    run.font.size = Pt(12)
    run.bold = True
    run = p.add_run(body_text)
    run.font.name = 'Times New Roman'
    run.font.size = Pt(12)
    p.paragraph_format.line_spacing = 1.25

add_section('Course Objective 3: Project Management & Teamwork (20 points)', 2)

objectives_3 = [
    ('9. Project Understanding & Communication:', 'The project demonstrates clear structure following MVC architecture with well-defined separation of concerns across controllers, services, repositories, and views.'),
    ('10. Report Writing:', 'This comprehensive report documents the full software development lifecycle including requirements analysis, system design, implementation, testing, and deployment.'),
]
for title_text, body_text in objectives_3:
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
    run = p.add_run(title_text + ' ')
    run.font.name = 'Times New Roman'
    run.font.size = Pt(12)
    run.bold = True
    run = p.add_run(body_text)
    run.font.name = 'Times New Roman'
    run.font.size = Pt(12)
    p.paragraph_format.line_spacing = 1.25

doc.add_page_break()

# ========== SECTION 1: TASK AND OBJECTIVES ==========
add_section('1. Task and Objectives')

add_section('1.1 Project Overview', 2)
add_body('FlyNova is a full-stack web-based online flight ticket booking system designed to provide users with a seamless experience for searching, booking, and managing flight reservations. The system supports real-time flight search, seat selection, passenger check-in, boarding pass generation, and administrative management of flights, bookings, and users.')

add_section('1.2 Core Objectives', 2)
objectives = [
    'Flight Search & Discovery: Allow users to search for flights between any two airports, view available flights with pricing, and filter by date.',
    'Booking Management: Enable users to create bookings, select seats, and manage their reservations through a user-friendly interface.',
    'Check-In Process: Provide online check-in functionality with boarding pass generation.',
    'Admin Dashboard: Offer administrators comprehensive tools to manage flights, users, bookings, and system monitoring.',
    'AI Chatbot Integration: Incorporate an intelligent chatbot powered by DeepSeek AI to assist users with queries.',
    'Live Flight Data: Integrate with AviationStack API to provide real-time flight information.',
]
for obj in objectives:
    p = doc.add_paragraph(style='List Bullet')
    run = p.add_run(obj)
    run.font.name = 'Times New Roman'
    run.font.size = Pt(12)

add_section('1.3 Technical Stack', 2)
# Table
table = doc.add_table(rows=8, cols=2)
table.style = 'Table Grid'
headers = ['Layer', 'Technology']
data = [
    ('Backend', 'Java 17+, Spring Boot 3.2.6'),
    ('Frontend', 'Thymeleaf, HTML5, CSS3, JavaScript'),
    ('Database', 'MySQL 8+ with JPA/Hibernate'),
    ('Security', 'Spring Security with BCrypt'),
    ('Build Tool', 'Maven (v3.2.6)'),
    ('API Integration', 'AviationStack REST API, DeepSeek AI API'),
    ('ORM', 'Hibernate 6 with Spring Data JPA'),
]
for i, h in enumerate(headers):
    cell = table.rows[0].cells[i]
    cell.text = h
    for paragraph in cell.paragraphs:
        for run in paragraph.runs:
            run.bold = True
            run.font.name = 'Times New Roman'
for row_idx, (col1, col2) in enumerate(data, 1):
    table.rows[row_idx].cells[0].text = col1
    table.rows[row_idx].cells[1].text = col2
    for cell in table.rows[row_idx].cells:
        for paragraph in cell.paragraphs:
            for run in paragraph.runs:
                run.font.name = 'Times New Roman'
                run.font.size = Pt(11)

doc.add_page_break()

# ========== SECTION 2: REQUIREMENT ANALYSIS ==========
add_section('2. Requirement Analysis')

add_section('2.1 Functional Requirements', 2)
add_body('Using software engineering methodology, the system requirements are defined through use case analysis.')

add_section('Use Case Diagram Description:', 3)

add_body('User (Passenger) Use Cases:')
uc_user = [
    'UC-01: Register a new account',
    'UC-02: Login to the system',
    'UC-03: Search for flights (one-way/round-trip)',
    'UC-04: View flight search results',
    'UC-05: Book a flight (choose outbound and return)',
    'UC-06: Select seats via interactive seat map',
    'UC-07: Complete passenger information',
    'UC-08: View booking confirmation',
    'UC-09: Check-in online for a booked flight',
    'UC-10: View and manage "My Trips"',
    'UC-11: Generate and view boarding pass',
    'UC-12: Chat with AI assistant (DeepSeek chatbot)',
]
for uc in uc_user:
    p = doc.add_paragraph(style='List Bullet')
    run = p.add_run(uc)
    run.font.name = 'Times New Roman'
    run.font.size = Pt(12)

add_body('Administrator Use Cases:')
uc_admin = [
    'UC-13: View admin dashboard with statistics',
    'UC-14: Manage flights (view, edit, add)',
    'UC-15: Manage bookings (view details, modify)',
    'UC-16: Manage users (view, edit, delete)',
    'UC-17: Monitor system bookings and flights',
]
for uc in uc_admin:
    p = doc.add_paragraph(style='List Bullet')
    run = p.add_run(uc)
    run.font.name = 'Times New Roman'
    run.font.size = Pt(12)

add_body('System Use Cases:')
uc_sys = [
    'UC-18: Fetch live flight data from AviationStack API',
    'UC-19: Generate unique booking references',
    'UC-20: Handle seat availability matrix',
    'UC-21: Generate boarding pass with QR code',
]
for uc in uc_sys:
    p = doc.add_paragraph(style='List Bullet')
    run = p.add_run(uc)
    run.font.name = 'Times New Roman'
    run.font.size = Pt(12)

add_section('2.2 Non-Functional Requirements', 2)
nfrs = [
    'Security: Password encryption, CSRF protection, role-based access control (USER, ADMIN)',
    'Performance: Database connection pooling via HikariCP, caching for API responses',
    'Scalability: Modular architecture allowing easy extension',
    'Reliability: Graceful error handling with custom exception management',
    'Usability: Responsive design, intuitive navigation',
]
for nfr in nfrs:
    p = doc.add_paragraph(style='List Bullet')
    run = p.add_run(nfr)
    run.font.name = 'Times New Roman'
    run.font.size = Pt(12)

add_section('2.3 User Roles', 2)
table2 = doc.add_table(rows=3, cols=2)
table2.style = 'Table Grid'
table2.rows[0].cells[0].text = 'Role'
table2.rows[0].cells[1].text = 'Permissions'
for paragraph in table2.rows[0].cells[0].paragraphs:
    for run in paragraph.runs:
        run.bold = True
        run.font.name = 'Times New Roman'
for paragraph in table2.rows[0].cells[1].paragraphs:
    for run in paragraph.runs:
        run.bold = True
        run.font.name = 'Times New Roman'
table2.rows[1].cells[0].text = 'USER'
table2.rows[1].cells[1].text = 'Search flights, book, check-in, view trips, manage profile'
table2.rows[2].cells[0].text = 'ADMIN'
table2.rows[2].cells[1].text = 'Full system access: manage flights, bookings, users; view dashboard analytics'
for row in [1, 2]:
    for cell in table2.rows[row].cells:
        for paragraph in cell.paragraphs:
            for run in paragraph.runs:
                run.font.name = 'Times New Roman'
                run.font.size = Pt(11)

doc.add_page_break()

# ========== SECTION 3: SYSTEM DESIGN ==========
add_section('3. System Design')

add_section('3.1 Class and Data Type Design', 2)
add_body('The system uses 9 database tables with the following entity-relationship structure:')

add_body('Core Entity Classes:')
entities = [
    'Airport: id, code (unique), name, city, country',
    'Flight: id, flightNumber, airline, departureAirport, arrivalAirport, departureTime, arrivalTime, price, availableSeats, totalSeats, aircraftType, status',
    'Booking: id, user, bookingReference (unique), totalPrice, status, bookedAt, bookingFlights, seatReservations, passenger',
    'Seat: id, flight, seatNumber, seatRow, seatColumn, seatClass, isAvailable',
    'User: id, name, email (unique), password (BCrypt), role, createdAt',
    'BookingFlight: id, booking, flight, flightOrder',
    'SeatReservation: id, seat, booking, user, reservedAt',
    'Passenger: id, booking, title, firstName, lastName, dateOfBirth, passportNumber, nationality, email, phone',
    'Airline: id, name, code, logoUrl',
]
for ent in entities:
    p = doc.add_paragraph(style='List Bullet')
    run = p.add_run(ent)
    run.font.name = 'Times New Roman'
    run.font.size = Pt(12)

add_body('Supporting DTOs: FlightSearchResult, FlightItinerary, SeatReserveRequest, SeatAvailabilityDto, ConnectingFlightOption')

add_section('3.2 Architecture of the System', 2)
add_body('The system follows the Model-View-Controller (MVC) architectural pattern implemented using Spring Boot. The architecture consists of four layers:')
layers = [
    'Presentation Layer: 20 Thymeleaf HTML templates with CSS and JavaScript for the user interface',
    'Controller Layer: 8 controllers handling HTTP requests and routing',
    'Service Layer: 8 service classes implementing business logic',
    'Repository Layer: 9 JPA repositories for database access',
    'Data Layer: MySQL database with 9 tables',
]
for layer in layers:
    p = doc.add_paragraph(style='List Bullet')
    run = p.add_run(layer)
    run.font.name = 'Times New Roman'
    run.font.size = Pt(12)

add_body('Security Architecture: Spring Security provides authentication via login form with BCrypt password encoding, role-based authorization, CSRF protection, and session management.')

add_section('3.3 Database Schema Design', 2)
add_body('The database schema consists of the following tables with their relationships:')
add_code('airports (id PK, code UNIQUE, name, city, country)')
add_code('airlines (id PK, name, code, logo_url)')
add_code('flights (id PK, flight_number, airline_id FK, departure_airport_id FK, arrival_airport_id FK, departure_time, arrival_time, price, available_seats, total_seats, aircraft_type, status)')
add_code('users (id PK, name, email UNIQUE, password, role, created_at)')
add_code('bookings (id PK, user_id FK, booking_reference UNIQUE, total_price, status, booked_at)')
add_code('booking_flights (id PK, booking_id FK, flight_id FK, flight_order)')
add_code('passengers (id PK, booking_id FK, title, first_name, last_name, date_of_birth, passport_number, nationality, email, phone)')
add_code('seats (id PK, flight_id FK, seat_number, seat_row, seat_column, seat_class, is_available)')
add_code('seat_reservations (id PK, seat_id FK, booking_id FK, user_id FK, reserved_at)')

doc.add_page_break()

# ========== SECTION 4: IMPLEMENTATION ==========
add_section('4. Implementation')

add_section('4.1 Flight Search Implementation', 2)
add_body('The flight search system uses a combination of database queries and external API calls. The core search algorithm queries the flights table with dynamic filters for departure airport, arrival airport, and date. Results are sorted by price, departure time, or duration. The system also attempts to fetch live flight data from the AviationStack API, with graceful fallback to database results if the API is unavailable.')

add_code('// FlightService.java - Core search method')
add_code('public FlightSearchResult searchFlights(String from, String to, String date,')
add_code('        boolean roundTrip, String returnDate, String sort, int page) {')
add_code('    FlightSearchResult result = new FlightSearchResult();')
add_code('    Airport fromAirport = airportRepository.findByCode(from.toUpperCase());')
add_code('    Airport toAirport = airportRepository.findByCode(to.toUpperCase());')
add_code('    LocalDate searchDate = LocalDate.parse(date);')
add_code('    List<Flight> dbFlights = flightRepository.findByRouteAndDate(')
add_code('        fromAirport.getId(), toAirport.getId(), searchDate);')
add_code('    List<Flight> allFlights = new ArrayList<>(dbFlights);')
add_code('    try {')
add_code('        List<Flight> liveFlights = aviationStackService.fetchFlights(from, to, date);')
add_code('        allFlights.addAll(liveFlights);')
add_code('    } catch (Exception e) {')
add_code('        log.warn("Live fetch failed, using DB results only");')
add_code('    }')
add_code('    applySorting(allFlights, sort);')
add_code('    return result;')
add_code('}')

add_section('4.2 Booking Flow Implementation', 2)
add_body('The booking process is a multi-step wizard: search, select flights, enter passenger information, select seats, and confirm. A unique booking reference is generated for each booking. The total price is calculated by summing the prices of all selected flights.')

add_code('// BookingController.java - Create booking')
add_code('public String createBooking(@ModelAttribute BookingRequest request, Model model) {')
add_code('    String bookingRef = generateBookingReference();')
add_code('    Booking booking = new Booking();')
add_code('    booking.setBookingReference(bookingRef);')
add_code('    booking.setUser(currentUser);')
add_code('    booking.setStatus("PENDING");')
add_code('    booking.setBookedAt(LocalDateTime.now());')
add_code('    BigDecimal total = BigDecimal.ZERO;')
add_code('    for (Long flightId : request.getFlightIds()) {')
add_code('        Flight flight = flightService.getFlightById(flightId);')
add_code('        total = total.add(flight.getPrice());')
add_code('        BookingFlight bf = new BookingFlight();')
add_code('        bf.setBooking(booking);')
add_code('        bf.setFlight(flight);')
add_code('        booking.getBookingFlights().add(bf);')
add_code('    }')
add_code('    booking.setTotalPrice(total);')
add_code('    booking = bookingRepository.save(booking);')
add_code('    return "redirect:/booking/confirm/" + booking.getId();')
add_code('}')

add_section('4.3 Seat Selection Implementation', 2)
add_body('Seat selection displays an interactive aircraft cabin layout with color-coded availability. Seats are grouped by class (Economy, Business, First Class) and displayed in a grid format representing the actual aircraft layout.')

add_code('// SeatService.java - Seat availability logic')
add_code('public Map<String, Object> getSeatMapData(Long flightId) {')
add_code('    Flight flight = flightService.getFlightById(flightId);')
add_code('    List<Seat> seats = seatRepository.findByFlightIdOrderBySeatRowAscSeatColumnAsc(flightId);')
add_code('    Map<String, Object> seatMap = new HashMap<>();')
add_code('    seatMap.put("flight", flight);')
add_code('    seatMap.put("seats", seats);')
add_code('    Map<String, List<Seat>> byClass = seats.stream()')
add_code('        .collect(Collectors.groupingBy(Seat::getSeatClass));')
add_code('    seatMap.put("economySeats", byClass.getOrDefault("ECONOMY", List.of()));')
add_code('    seatMap.put("businessSeats", byClass.getOrDefault("BUSINESS", List.of()));')
add_code('    return seatMap;')
add_code('}')

add_section('4.4 Boarding Pass Generation', 2)
add_body('The boarding pass system creates a document with passenger details, flight information, seat assignment, and gate number. It retrieves data from the booking, flight, and seat reservation entities.')

add_code('// BoardingPassService.java')
add_code('public Map<String, Object> generateBoardingPass(String bookingRef) {')
add_code('    Booking booking = bookingRepository.findByBookingReference(bookingRef);')
add_code('    BookingFlight bf = booking.getBookingFlights().get(0);')
add_code('    Flight flight = bf.getFlight();')
add_code('    SeatReservation sr = booking.getSeatReservations().get(0);')
add_code('    Seat seat = sr.getSeat();')
add_code('    Map<String, Object> pass = new LinkedHashMap<>();')
add_code('    pass.put("bookingReference", booking.getBookingReference());')
add_code('    pass.put("passengerName", booking.getPassenger().getFullName());')
add_code('    pass.put("flightNumber", flight.getFlightNumber());')
add_code('    pass.put("from", flight.getDepartureAirport().getCode());')
add_code('    pass.put("to", flight.getArrivalAirport().getCode());')
add_code('    pass.put("seat", seat.getSeatNumber());')
add_code('    pass.put("gate", booking.getBoardingGate());')
add_code('    pass.put("status", "CONFIRMED");')
add_code('    return pass;')
add_code('}')

add_section('4.5 Security Configuration', 2)
add_body('Spring Security protects the application with role-based access control. Public pages are accessible without authentication, while booking and admin pages require appropriate roles.')

add_code('// SecurityConfig.java')
add_code('@Bean')
add_code('public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {')
add_code('    http.authorizeHttpRequests(auth -> auth')
add_code('        .requestMatchers("/admin/**").hasRole("ADMIN")')
add_code('        .requestMatchers("/booking/**", "/my-trips/**").authenticated()')
add_code('        .requestMatchers("/", "/flights/**", "/auth/**").permitAll()')
add_code('        .anyRequest().authenticated()')
add_code('    )')
add_code('    .formLogin(form -> form.loginPage("/auth/login").permitAll())')
add_code('    .logout(logout -> logout.logoutSuccessUrl("/").permitAll());')
add_code('    return http.build();')
add_code('}')

doc.add_page_break()

# ========== SECTION 5: RESULTS ==========
add_section('5. Results')

add_section('5.1 System Features', 2)
features = [
    'Flight Search Page: Users enter departure/arrival airports, dates, and preferences. Results display available flights with pricing, airline logos, and durations.',
    'Booking Flow: Search flights, select outbound/return flights, complete passenger information, select seats via interactive aircraft seat map, confirm booking with unique reference.',
    'Check-In Process: Enter booking reference, validate booking, select seats, confirm check-in, generate boarding pass with passenger info, flight details, seat assignment, and gate number.',
    'Admin Dashboard: Statistical overview of total flights, bookings, users. Flight management, booking management, user management with full CRUD operations.',
    'AI Chatbot: DeepSeek-powered intelligent assistant for user queries and support.',
]
for f in features:
    p = doc.add_paragraph(style='List Bullet')
    run = p.add_run(f)
    run.font.name = 'Times New Roman'
    run.font.size = Pt(12)

add_section('5.2 Database Statistics', 2)
add_body('After seeding, the system contains:')
stats = [
    '37 airports across major global cities',
    '30 airlines with complete profiles',
    '2,362 flights connecting various city pairs',
    'Seats generated for each flight (150-350 per flight)',
    'Working booking flow with complete CRUD operations',
]
for s in stats:
    p = doc.add_paragraph(style='List Bullet')
    run = p.add_run(s)
    run.font.name = 'Times New Roman'
    run.font.size = Pt(12)

add_section('5.3 API Integration Results', 2)
add_body('AviationStack API: Configured for live flight data fetching with API key management. The application uses fallback logic: when live API is unavailable, it returns database-stored flight data instead of failing.')
add_body('DeepSeek AI Chatbot: Integrated for intelligent user assistance with streaming responses.')

doc.add_page_break()

# ========== SECTION 6: ISSUES AND RESOLUTIONS ==========
add_section('6. Issues and Resolutions')

issues = [
    ('Issue 1: Database Table Creation Failures',
     'The initial MySQL database flight_system had no tables, and spring.jpa.hibernate.ddl-auto=none prevented auto-creation. The schema.sql file only contained an ALTER TABLE statement.',
     'Changed spring.jpa.hibernate.ddl-auto to "update" in application.properties, allowing Hibernate to create tables automatically based on JPA entity annotations. All 9 tables were created successfully after restart.'),
    ('Issue 2: AviationStack API Key Validation',
     'The old API key reached its monthly usage limit (429 error). The replacement key was initially invalid (401 error).',
     'Replaced the API key with a new valid key. The application now uses fallback logic: when live API is unavailable, it returns database-stored flight data instead of failing.'),
    ('Issue 3: Booking Flight ID Consistency',
     'All booking_flights records had flight_id = 1, causing incorrect flight information display on check-in pages and boarding passes.',
     'Ran SQL UPDATE statements to assign correct flight_id values to each booking. Verified the fix by running a JOIN query confirming each booking links to its correct flight.'),
    ('Issue 4: Connecting Flights Data Insertion',
     'SQL scripts contained complex INSERT statements that failed due to MySQL syntax compatibility issues with IF NOT EXISTS clauses.',
     'Successfully loaded the main data.sql file after verifying table structures matched. Index creation errors were bypassed using spring.sql.init.continue-on-error=true.'),
    ('Issue 5: PowerShell Command Compatibility',
     'Windows PowerShell does not support Unix-style && command chaining, causing errors when running Maven commands.',
     'Used cmd /c "cd flight-system && mvn spring-boot:run" to run Maven through the Windows command prompt from PowerShell.'),
]

for title_text, problem, resolution in issues:
    add_section(title_text, 2)
    p = doc.add_paragraph()
    run = p.add_run('Problem: ')
    run.font.name = 'Times New Roman'
    run.font.size = Pt(12)
    run.bold = True
    run = p.add_run(problem)
    run.font.name = 'Times New Roman'
    run.font.size = Pt(12)
    p.paragraph_format.line_spacing = 1.25
    
    p = doc.add_paragraph()
    run = p.add_run('Resolution: ')
    run.font.name = 'Times New Roman'
    run.font.size = Pt(12)
    run.bold = True
    run = p.add_run(resolution)
    run.font.name = 'Times New Roman'
    run.font.size = Pt(12)
    p.paragraph_format.line_spacing = 1.25

doc.add_page_break()

# ========== SECTION 7: CONCLUSION ==========
add_section('7. Conclusion')

add_body('The FlyNova Online Flight Tickets Booking System was successfully designed and implemented as a full-stack web application. The project demonstrates comprehensive application of software engineering principles including:')

conclusions = [
    'Requirement Analysis: Complete use case analysis identifying 20+ functional requirements and 5 non-functional requirements.',
    'System Design: MVC architecture with clear separation of concerns across 54 Java source files, 20 Thymeleaf templates, and 9 database tables.',
    'Implementation: Successfully implemented flight search, booking management, seat selection with interactive seat map, online check-in, boarding pass generation, admin dashboard, and AI chatbot integration.',
    'Testing & Debugging: Resolved critical issues including database connectivity, API key management, booking-flight relationships, and PowerShell compatibility.',
    'Deployment: The application runs on port 8082, configured with Spring Boot, MySQL, and external API services.',
]
for c in conclusions:
    p = doc.add_paragraph(style='List Bullet')
    run = p.add_run(c)
    run.font.name = 'Times New Roman'
    run.font.size = Pt(12)

add_body('The system fulfills all three course objectives: applying theoretical knowledge to solve practical engineering problems (Objective 1), implementing a complete software development lifecycle (Objective 2), and demonstrating project management through organized documentation (Objective 3). The result is a production-ready flight booking platform with professional-grade features and security.')

# Signature section
doc.add_paragraph()
p = doc.add_paragraph()
run = p.add_run('Instructor Signature: _________________')
run.font.name = 'Times New Roman'
run.font.size = Pt(12)

p = doc.add_paragraph()
run = p.add_run('Date: _______________')
run.font.name = 'Times New Roman'
run.font.size = Pt(12)

# Save
doc.save('Course_Design_II_Report_FLIGHT.doc')
print('Report generated successfully: Course_Design_II_Report_FLIGHT.doc')