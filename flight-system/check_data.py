import mysql.connector

conn = mysql.connector.connect(
    host='localhost',
    user='rabby',
    password='635214',
    database='flight_system'
)
cursor = conn.cursor()

cursor.execute('SELECT COUNT(*) FROM booking_flights')
print('booking_flights count:', cursor.fetchone()[0])

cursor.execute('SELECT COUNT(*) FROM bookings')
print('bookings count:', cursor.fetchone()[0])

cursor.execute('SELECT b.id, b.booking_reference, bf.flight_id, f.flight_number FROM bookings b JOIN booking_flights bf ON bf.booking_id = b.id JOIN flights f ON f.id = bf.flight_id LIMIT 10')
print('\nSample booking_flights data:')
for row in cursor.fetchall():
    print(row)

conn.close()