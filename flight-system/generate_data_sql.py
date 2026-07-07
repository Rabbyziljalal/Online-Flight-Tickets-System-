#!/usr/bin/env python3
"""Generate comprehensive data.sql for FlyNova flight booking system."""

import random
from datetime import datetime, timedelta

random.seed(42)

# 35 major international airports
airports = [
    (1,  "JFK", "John F. Kennedy International Airport", "New York", "United States"),
    (2,  "LHR", "Heathrow Airport", "London", "United Kingdom"),
    (3,  "DXB", "Dubai International Airport", "Dubai", "United Arab Emirates"),
    (4,  "SIN", "Singapore Changi Airport", "Singapore", "Singapore"),
    (5,  "NRT", "Narita International Airport", "Tokyo", "Japan"),
    (6,  "LAX", "Los Angeles International Airport", "Los Angeles", "United States"),
    (7,  "CDG", "Charles de Gaulle Airport", "Paris", "France"),
    (8,  "FRA", "Frankfurt Airport", "Frankfurt", "Germany"),
    (9,  "BKK", "Suvarnabhumi Airport", "Bangkok", "Thailand"),
    (10, "SYD", "Sydney Kingsford Smith Airport", "Sydney", "Australia"),
    (11, "HKG", "Hong Kong International Airport", "Hong Kong", "Hong Kong"),
    (12, "DOH", "Hamad International Airport", "Doha", "Qatar"),
    (13, "IST", "Istanbul Airport", "Istanbul", "Turkey"),
    (14, "AMS", "Amsterdam Airport Schiphol", "Amsterdam", "Netherlands"),
    (15, "YYZ", "Toronto Pearson International Airport", "Toronto", "Canada"),
    (16, "ORD", "O'Hare International Airport", "Chicago", "United States"),
    (17, "SFO", "San Francisco International Airport", "San Francisco", "United States"),
    (18, "BOM", "Chhatrapati Shivaji Maharaj International Airport", "Mumbai", "India"),
    (19, "DEL", "Indira Gandhi International Airport", "Delhi", "India"),
    (20, "FCO", "Leonardo da Vinci–Fiumicino Airport", "Rome", "Italy"),
    (21, "MAD", "Adolfo Suárez Madrid–Barajas Airport", "Madrid", "Spain"),
    (22, "GRU", "São Paulo/Guarulhos International Airport", "São Paulo", "Brazil"),
    (23, "JNB", "O. R. Tambo International Airport", "Johannesburg", "South Africa"),
    (24, "CAI", "Cairo International Airport", "Cairo", "Egypt"),
    (25, "ICN", "Incheon International Airport", "Seoul", "South Korea"),
    (26, "MEL", "Melbourne Airport", "Melbourne", "Australia"),
    (27, "KUL", "Kuala Lumpur International Airport", "Kuala Lumpur", "Malaysia"),
    (28, "MEX", "Mexico City International Airport", "Mexico City", "Mexico"),
    (29, "BCN", "Barcelona–El Prat Airport", "Barcelona", "Spain"),
    (30, "ZRH", "Zurich Airport", "Zurich", "Switzerland"),
    (31, "VIE", "Vienna International Airport", "Vienna", "Austria"),
    (32, "MUC", "Munich Airport", "Munich", "Germany"),
    (33, "DAC", "Hazrat Shahjalal International Airport", "Dhaka", "Bangladesh"),
    (34, "CMB", "Bandaranaike International Airport", "Colombo", "Sri Lanka"),
    (35, "MNL", "Ninoy Aquino International Airport", "Manila", "Philippines"),
    (37, "CAN", "Guangzhou Baiyun International Airport", "Guangzhou", "China"),
    (38, "PEK", "Beijing Capital International Airport", "Beijing", "China"),
]

# 30 real airlines
airlines = [
    (1,  "American Airlines", "AA", "https://www.aa.com"),
    (2,  "British Airways", "BA", "https://www.britishairways.com"),
    (3,  "Lufthansa", "LH", "https://www.lufthansa.com"),
    (4,  "Air France", "AF", "https://www.airfrance.com"),
    (5,  "Emirates", "EK", "https://www.emirates.com"),
    (6,  "Singapore Airlines", "SQ", "https://www.singaporeair.com"),
    (7,  "Qatar Airways", "QR", "https://www.qatarairways.com"),
    (8,  "Cathay Pacific", "CX", "https://www.cathaypacific.com"),
    (9,  "Delta Air Lines", "DL", "https://www.delta.com"),
    (10, "United Airlines", "UA", "https://www.united.com"),
    (11, "Turkish Airlines", "TK", "https://www.turkishairlines.com"),
    (12, "Qantas", "QF", "https://www.qantas.com"),
    (13, "Air Canada", "AC", "https://www.aircanada.com"),
    (14, "KLM", "KL", "https://www.klm.com"),
    (15, "Japan Airlines", "JL", "https://www.jal.com"),
    (16, "ANA", "NH", "https://www.ana.co.jp"),
    (17, "Korean Air", "KE", "https://www.koreanair.com"),
    (18, "Etihad Airways", "EY", "https://www.etihad.com"),
    (19, "Thai Airways", "TG", "https://www.thaiairways.com"),
    (20, "Malaysia Airlines", "MH", "https://www.malaysiaairlines.com"),
    (21, "Virgin Atlantic", "VS", "https://www.virgin-atlantic.com"),
    (22, "Swiss International Air Lines", "LX", "https://www.swiss.com"),
    (23, "Austrian Airlines", "OS", "https://www.austrian.com"),
    (24, "Saudia", "SV", "https://www.saudia.com"),
    (25, "EgyptAir", "MS", "https://www.egyptair.com"),
    (26, "Ethiopian Airlines", "ET", "https://www.ethiopianairlines.com"),
    (27, "LATAM Airlines", "LA", "https://www.latamairlines.com"),
    (28, "JetBlue", "B6", "https://www.jetblue.com"),
    (29, "Alaska Airlines", "AS", "https://www.alaskaair.com"),
    (30, "IndiGo", "6E", "https://www.goindigo.in"),
]

# Route definitions: (dep_id, arr_id, duration_hours, base_price_usd, [airline_ids])
routes = [
    # Transatlantic
    (1,  2,  7.5,  680, [1, 2, 21]),      # JFK-LHR
    (1,  7,  7.5,  650, [1, 4, 9]),       # JFK-CDG
    (1,  8,  8.0,  700, [3, 10]),         # JFK-FRA
    (6,  2,  10.5, 720, [1, 2, 21]),      # LAX-LHR
    (6,  7,  10.5, 690, [4, 9]),          # LAX-CDG
    (16, 2,  8.0,  660, [1, 2, 10]),      # ORD-LHR
    (16, 8,  8.5,  680, [3, 10]),         # ORD-FRA
    (17, 2,  10.0, 710, [2, 10]),         # SFO-LHR
    (15, 2,  7.0,  640, [2, 13]),         # YYZ-LHR
    (15, 8,  7.5,  660, [3, 13]),         # YYZ-FRA

    # Europe-Middle East
    (2,  3,  7.0,  580, [2, 5, 7]),       # LHR-DXB
    (2,  12, 6.5,  560, [2, 7]),          # LHR-DOH
    (7,  3,  6.5,  550, [4, 5]),          # CDG-DXB
    (8,  3,  6.0,  540, [3, 5]),          # FRA-DXB
    (14, 3,  6.5,  530, [5, 14]),         # AMS-DXB
    (13, 3,  4.5,  450, [5, 11]),         # IST-DXB

    # Europe-Asia
    (2,  4,  13.0, 850, [2, 6, 21]),      # LHR-SIN
    (2,  5,  11.5, 820, [2, 15, 16]),     # LHR-NRT
    (2,  11, 12.0, 840, [2, 8]),          # LHR-HKG
    (7,  4,  13.0, 830, [4, 6]),          # CDG-SIN
    (7,  9,  11.5, 780, [4, 19]),         # CDG-BKK
    (8,  4,  12.0, 820, [3, 6]),          # FRA-SIN
    (8,  5,  11.0, 800, [3, 16]),         # FRA-NRT
    (8,  25, 10.5, 760, [3, 17]),         # FRA-ICN

    # Middle East-Asia
    (3,  4,  7.5,  620, [5, 6, 7]),       # DXB-SIN
    (3,  5,  10.0, 700, [5, 15]),         # DXB-NRT
    (3,  9,  6.0,  480, [5, 19]),         # DXB-BKK
    (3,  11, 7.5,  600, [5, 8]),          # DXB-HKG
    (3,  18, 3.5,  350, [5, 30]),         # DXB-BOM
    (3,  19, 3.5,  360, [5, 30]),         # DXB-DEL
    (12, 4,  7.5,  610, [6, 7]),          # DOH-SIN
    (12, 2,  6.5,  570, [7]),             # DOH-LHR
    (12, 10, 14.0, 920, [7, 12]),         # DOH-SYD

    # Intra-Asia
    (4,  5,  6.5,  520, [6, 15, 16]),     # SIN-NRT
    (4,  9,  2.5,  280, [6, 19, 20]),     # SIN-BKK
    (4,  11, 3.5,  320, [6, 8]),          # SIN-HKG
    (4,  25, 6.5,  510, [6, 17]),         # SIN-ICN
    (4,  27, 1.0,  180, [6, 20]),         # SIN-KUL
    (4,  34, 3.5,  300, [6]),             # SIN-CMB
    (5,  6,  11.5, 780, [15, 16, 10]),    # NRT-LAX
    (5,  11, 4.5,  360, [8, 15, 16]),     # NRT-HKG
    (5,  25, 2.5,  290, [16, 17]),        # NRT-ICN
    (11, 18, 5.5,  450, [8]),             # HKG-BOM
    (9,  7,  11.5, 750, [4, 19]),         # BKK-CDG
    (25, 6,  11.0, 760, [17, 9]),         # ICN-LAX

    # Asia-Oceania
    (4,  10, 8.0,  650, [6, 12]),         # SIN-SYD
    (4,  26, 7.5,  620, [6]),             # SIN-MEL
    (5,  10, 9.5,  720, [12, 15, 16]),    # NRT-SYD
    (25, 10, 10.5, 740, [17, 12]),        # ICN-SYD

    # Europe regional (for connections)
    (2,  7,  1.5,  180, [2, 4, 14]),      # LHR-CDG
    (2,  8,  1.5,  190, [2, 3]),          # LHR-FRA
    (7,  8,  1.0,  170, [3, 4]),          # CDG-FRA
    (7,  20, 2.0,  200, [4]),             # CDG-FCO
    (8,  20, 1.5,  190, [3]),             # FRA-FCO
    (20, 21, 2.0,  180, [4]),             # FCO-MAD
    (21, 29, 1.5,  150, [21]),            # MAD-BCN
    (8,  30, 1.0,  160, [3, 22]),         # FRA-ZRH
    (8,  31, 1.5,  170, [3, 23]),         # FRA-VIE
    (8,  32, 1.0,  160, [3]),             # FRA-MUC

    # Americas
    (1,  6,  5.5,  380, [1, 9, 10]),      # JFK-LAX
    (1,  16, 2.5,  280, [1, 9, 10]),      # JFK-ORD
    (1,  17, 6.0,  400, [1, 10]),         # JFK-SFO
    (1,  28, 5.0,  420, [1, 27]),         # JFK-MEX
    (6,  17, 1.5,  180, [10, 28]),        # LAX-SFO
    (6,  22, 12.0, 850, [1, 27]),         # LAX-GRU
    (16, 6,  4.5,  320, [1, 9, 10]),      # ORD-LAX
    (28, 22, 9.5,  720, [27]),            # MEX-GRU

    # Africa / Middle East
    (2,  23, 11.0, 780, [2, 26]),         # LHR-JNB
    (2,  24, 5.0,  480, [2, 25]),         # LHR-CAI
    (3,  23, 8.0,  620, [5]),             # DXB-JNB
    (3,  24, 4.0,  400, [5, 25]),         # DXB-CAI
    (12, 24, 3.0,  350, [7, 25]),         # DOH-CAI
    (24, 23, 3.5,  320, [25, 26]),        # CAI-JNB
    (13, 24, 2.0,  280, [11, 25]),        # IST-CAI
    (13, 23, 8.0,  600, [11, 26]),        # IST-JNB

    # South Asia connections
    (18, 19, 2.0,  150, [30]),            # BOM-DEL
    (18, 4,  4.5,  380, [6, 8, 30]),      # BOM-SIN
    (19, 4,  5.0,  400, [6, 30]),         # DEL-SIN
    (33, 3,  5.0,  380, [5]),             # DAC-DXB
    (33, 18, 3.0,  250, [30]),            # DAC-BOM
    (35, 4,  3.5,  320, [6]),             # MNL-SIN
    (34, 4,  3.5,  300, [6]),             # CMB-SIN

    # Dhaka long-haul direct routes (8-12h)
    (33, 37,  9.0,  550, [5, 7, 8]),      # DAC-CAN (Guangzhou)
    (33, 38,  10.5, 680, [5, 11, 15]),    # DAC-PEK (Beijing)
    (33, 2,   11.0, 720, [2, 5, 7]),      # DAC-LHR (London)
    (33, 13,  9.0,  580, [5, 11]),        # DAC-IST (Istanbul)
    (33, 10,  10.0, 650, [5, 6, 12]),     # DAC-SYD (Sydney)
    (33, 15,  10.5, 680, [5, 13]),        # DAC-YYZ (Toronto)
    (33, 6,   12.0, 750, [1, 9, 10]),     # DAC-LAX (Los Angeles)
    (33, 25,  8.0,  520, [5, 17]),        # DAC-ICN (Seoul)
    (33, 5,   8.5,  560, [5, 15, 16]),    # DAC-NRT (Tokyo)
    (33, 11,  8.0,  500, [5, 8]),         # DAC-HKG (Hong Kong)
    (33, 4,   8.5,  540, [5, 6, 20]),     # DAC-SIN (Singapore)
    (33, 7,   10.0, 620, [4, 5]),         # DAC-CDG (Paris)
    (33, 8,   9.5,  600, [3, 5]),         # DAC-FRA (Frankfurt)
    (33, 14,  9.0,  580, [5, 14]),        # DAC-AMS (Amsterdam)
    (33, 20,  9.5,  590, [4, 5]),         # DAC-FCO (Rome)
    (33, 24,  8.0,  480, [5, 25]),        # DAC-CAI (Cairo)

    # Hub connection legs for 20-27h connecting flights
    (33, 12,  6.0,  420, [5, 7]),         # DAC-DOH (connection leg)
    (12, 2,   7.0,  520, [2, 7]),         # DOH-LHR
    (12, 37,  8.0,  480, [5, 7]),         # DOH-CAN
    (12, 38,  8.5,  520, [5, 7]),         # DOH-PEK
    (12, 15,  13.0, 750, [5, 7, 13]),     # DOH-YYZ
    (12, 1,   12.5, 720, [5, 7]),         # DOH-JFK
    (3,  15,  14.0, 820, [5, 13]),        # DXB-YYZ
    (3,  37,  8.0,  480, [5]),            # DXB-CAN
    (3,  38,  9.5,  560, [5, 15]),        # DXB-PEK
    (3,  1,   14.0, 780, [5]),            # DXB-JFK
    (3,  2,   7.0,  520, [5]),            # DXB-LHR
    (13, 1,   10.5, 680, [1, 11]),        # IST-JFK
    (13, 15,  10.5, 650, [11, 13]),       # IST-YYZ
    (13, 37,  9.0,  520, [5, 11]),        # IST-CAN
    (13, 38,  8.5,  500, [5, 11]),        # IST-PEK
    (13, 6,   12.0, 700, [11]),           # IST-LAX
    (12, 10,  11.5, 720, [7, 12]),        # DOH-SYD
    (3,  10,  13.0, 780, [5]),            # DXB-SYD
]

dates = [datetime(2026, 6, 10) + timedelta(days=i) for i in range(8)]  # 8 days
departure_slots = [
    (6, 30),   # 06:30 early morning
    (9, 0),    # 09:00 morning
    (11, 30),  # 11:30 late morning
    (14, 0),   # 14:00 afternoon
    (16, 30),  # 16:30 late afternoon
    (19, 0),   # 19:00 evening
    (21, 30),  # 21:30 late evening
    (23, 30),  # 23:30 red-eye
]

aircraft_types = [
    "Boeing 737-800", "Boeing 737 MAX 8", "Boeing 777-300ER", "Boeing 787-9 Dreamliner",
    "Boeing 747-8", "Airbus A320neo", "Airbus A321neo", "Airbus A330-300",
    "Airbus A350-900", "Airbus A380-800", "Boeing 767-300ER", "Airbus A319"
]

lines = []
lines.append("-- ========================================================")
lines.append("-- FlyNova Comprehensive Flight Database")
lines.append("-- 36 airports | 30 airlines | 300+ flights")
lines.append("-- ========================================================")
lines.append("")

# Truncate existing data to allow clean reload on startup
lines.append("SET FOREIGN_KEY_CHECKS = 0;")
lines.append("TRUNCATE TABLE seat_reservations;")
lines.append("TRUNCATE TABLE booking_flights;")
lines.append("TRUNCATE TABLE bookings;")
lines.append("TRUNCATE TABLE passengers;")
lines.append("TRUNCATE TABLE seats;")
lines.append("TRUNCATE TABLE flights;")
lines.append("TRUNCATE TABLE airlines;")
lines.append("TRUNCATE TABLE airports;")
lines.append("SET FOREIGN_KEY_CHECKS = 1;")
lines.append("")

# Airports
lines.append("INSERT INTO airports (id, code, name, city, country) VALUES")
airport_vals = []
for a in airports:
    airport_vals.append(f"({a[0]}, '{a[1]}', '{a[2].replace(chr(39), chr(39)+chr(39))}', '{a[3]}', '{a[4]}')")
lines.append(",\n".join(airport_vals) + ";")
lines.append("")

# Airlines
lines.append("INSERT INTO airlines (id, name, code, logo_url) VALUES")
airline_vals = []
for a in airlines:
    airline_vals.append(f"({a[0]}, '{a[1]}', '{a[2]}', '{a[3]}')")
lines.append(",\n".join(airline_vals) + ";")
lines.append("")

# Generate flights
flight_id = 1
flight_rows = []
for route in routes:
    dep_id, arr_id, duration_h, base_price, airline_ids = route
    for airline_id in airline_ids:
        for date in dates:
            # Pick 1-2 departure times per airline per day
            num_flights = random.choice([1, 1, 1, 2])
            chosen_slots = random.sample(departure_slots, min(num_flights, len(departure_slots)))
            for hour, minute in chosen_slots:
                dep_time = date.replace(hour=hour, minute=minute, second=0)
                # Add slight duration variation (±30 min)
                duration_mins = int(duration_h * 60) + random.randint(-30, 30)
                arr_time = dep_time + timedelta(minutes=duration_mins)
                # Price variation (±20%)
                price = int(base_price * random.uniform(0.8, 1.2))
                seats = random.choice([150, 180, 220, 280, 350])
                available = seats
                status = "SCHEDULED"
                flight_rows.append(
                    f"({flight_id}, '{airline_id*1000 + flight_id}', {airline_id}, {dep_id}, {arr_id}, "
                    f"'{dep_time.strftime('%Y-%m-%d %H:%M:%S')}', '{arr_time.strftime('%Y-%m-%d %H:%M:%S')}', "
                    f"{price}.00, {available}, {seats}, '{status}')"
                )
                flight_id += 1

lines.append("INSERT INTO flights (id, flight_number, airline_id, departure_airport_id, arrival_airport_id, departure_time, arrival_time, price, available_seats, total_seats, status) VALUES")
lines.append(",\n".join(flight_rows) + ";")
lines.append("")

# Generate seats via cross join (same as original)
lines.append("INSERT INTO seats (flight_id, seat_number, seat_row, seat_column, seat_class, is_available)")
lines.append("SELECT")
lines.append("    f.id,")
lines.append("    CONCAT(r.seat_row, c.seat_column),")
lines.append("    r.seat_row,")
lines.append("    c.seat_column,")
lines.append("    CASE")
lines.append("        WHEN r.seat_row <= 4 THEN 'FIRST'")
lines.append("        WHEN r.seat_row <= 8 THEN 'BUSINESS'")
lines.append("        WHEN r.seat_row <= 12 THEN 'PREMIUM'")
lines.append("        ELSE 'ECONOMY'")
lines.append("    END,")
lines.append("    TRUE")
lines.append("FROM flights f")
lines.append("CROSS JOIN (")
rows = " UNION ".join([f"SELECT {i} AS seat_row" for i in range(1, 31)])
lines.append("    " + rows)
lines.append(") r")
lines.append("CROSS JOIN (")
lines.append("    SELECT 'A' AS seat_column UNION SELECT 'B' UNION SELECT 'C' UNION SELECT 'D' UNION SELECT 'E' UNION SELECT 'F'")
lines.append(") c")
lines.append("ORDER BY f.id, r.seat_row, c.seat_column;")
lines.append("")

# Add indexes
lines.append("CREATE INDEX IF NOT EXISTS idx_airports_code ON airports (code);")
lines.append("CREATE INDEX IF NOT EXISTS idx_airlines_code ON airlines (code);")
lines.append("CREATE INDEX IF NOT EXISTS idx_flights_search ON flights (departure_airport_id, arrival_airport_id, departure_time);")
lines.append("CREATE INDEX IF NOT EXISTS idx_flights_airline ON flights (airline_id);")
lines.append("CREATE INDEX IF NOT EXISTS idx_bookings_user ON bookings (user_id, booked_at);")
lines.append("CREATE INDEX IF NOT EXISTS idx_booking_flights_flight ON booking_flights (flight_id);")
lines.append("CREATE INDEX IF NOT EXISTS idx_seats_flight ON seats (flight_id);")
lines.append("CREATE INDEX IF NOT EXISTS idx_seats_available ON seats (is_available);")
lines.append("CREATE UNIQUE INDEX IF NOT EXISTS uq_seat_reservations_seat ON seat_reservations (seat_id);")
lines.append("CREATE INDEX IF NOT EXISTS idx_seat_reservations_booking ON seat_reservations (booking_id);")
lines.append("CREATE INDEX IF NOT EXISTS idx_seat_reservations_user ON seat_reservations (user_id);")
lines.append("CREATE INDEX IF NOT EXISTS idx_passengers_booking ON passengers (booking_id);")

with open("src/main/resources/data.sql", "w", encoding="utf-8") as f:
    f.write("\n".join(lines))

print(f"Generated data.sql with {len(airports)} airports, {len(airlines)} airlines, {len(flight_rows)} flights.")
