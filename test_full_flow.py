import urllib.request, urllib.parse, http.cookiejar, re, sys, json

results = {"pass": [], "fail": []}

def report(test_name, status, detail=""):
    if status:
        results["pass"].append(f"  ✅ {test_name}")
        print(f"  ✅ {test_name}")
    else:
        results["fail"].append(f"  ❌ {test_name}: {detail}")
        print(f"  ❌ {test_name}: {detail}")

# Create cookie jar
cj = http.cookiejar.CookieJar()
opener = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(cj))
class NoRedirectHandler(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        return None
no_redirect_opener = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(cj), NoRedirectHandler)

BASE = "http://localhost:8082"

# ===== STEP 1: Login =====
print("\n=== Step 1: Login ===")
req = urllib.request.Request(f"{BASE}/login")
resp = opener.open(req)
html = resp.read().decode('utf-8')
match = re.search(r'<meta name="_csrf" content="([^"]+)"', html)
csrf = match.group(1) if match else ""
report("Get CSRF token", bool(csrf), f"Token: {csrf[:20]}...")

data = urllib.parse.urlencode({"email": "rabbyziljalal@gmail.com", "password": "123456", "_csrf": csrf}).encode()
try:
    resp2 = no_redirect_opener.open(urllib.request.Request(f"{BASE}/login", data=data, method='POST'))
    report("Login POST", resp2.status == 302, f"Status: {resp2.status}")
except urllib.error.HTTPError as e:
    report("Login POST", e.code == 302, f"Status: {e.code}")

cookie_ok = any(c.name == "JSESSIONID" for c in cj)
report("JSESSIONID cookie set", cookie_ok, f"Cookies: {[c.name for c in cj]}")

# ===== STEP 2: /search =====
print("\n=== Step 2: /search (authenticated page) ===")
try:
    resp3 = opener.open(urllib.request.Request(f"{BASE}/search"))
    html3 = resp3.read().decode('utf-8')
    report("/search page loads", resp3.status == 200 and "FlyNova" in html3, f"Status: {resp3.status}, Length: {len(html3)}")
except Exception as e:
    report("/search page loads", False, str(e)[:200])

# ===== STEP 3: /my-trips (correct URL with hyphen!) =====
print("\n=== Step 3: /my-trips ===")
try:
    resp4 = opener.open(urllib.request.Request(f"{BASE}/my-trips"))
    html4 = resp4.read().decode('utf-8')
    is_ok = resp4.status == 200 and "FlyNova" in html4 and "500" not in html4 and "There was an unexpected error" not in html4
    report("/my-trips page loads", is_ok, f"Status: {resp4.status}, Length: {len(html4)}")
    if not is_ok:
        if "There was an unexpected error" in html4:
            print(f"    ❌ ERROR PAGE DETECTED (500)")
        idx = html4.lower().find("error")
        if idx >= 0:
            print(f"    'error' found at pos {idx}: {html4[max(0,idx-50):idx+300]}")
except Exception as e:
    report("/my-trips page loads", False, str(e)[:200])

# ===== STEP 4: /booking/checkin =====
print("\n=== Step 4: /booking/checkin ===")
try:
    resp5 = opener.open(urllib.request.Request(f"{BASE}/booking/checkin"))
    html5 = resp5.read().decode('utf-8')
    report("/booking/checkin page loads OK", resp5.status == 200)
    report("  - No 500 error", "500" not in html5)
    report("  - Contains booking ref input", "reference" in html5.lower() or "booking" in html5.lower())
except Exception as e:
    report("/booking/checkin page loads", False, str(e)[:200])

# ===== STEP 5: Try seat selection page (need a bookingId) =====
print("\n=== Step 5: Seat selection flow ===")
# First get booking details from my-trips page
if is_ok:
    # Look for booking ID in the page
    id_matches = re.findall(r'/my-trips/seat/(\d+)', html4)
    if id_matches:
        booking_id = id_matches[0]
        print(f"    Found booking ID: {booking_id}")
        try:
            resp_seat = opener.open(urllib.request.Request(f"{BASE}/my-trips/seat/{booking_id}"))
            html_seat = resp_seat.read().decode('utf-8')
            report(f"Seat selection page for booking {booking_id}", resp_seat.status == 200 and "500" not in html_seat, f"Status: {resp_seat.status}, Length: {len(html_seat)}")
            if "error" in html_seat.lower():
                idx = html_seat.lower().find("error")
                print(f"    'error' found: {html_seat[max(0,idx-50):idx+300]}")
        except Exception as e:
            report(f"Seat selection page", False, str(e)[:200])
    else:
        # Check the details page for the exact content
        print("    No seat links found in page. Checking page content for booking reference...")
        # Search for bookingReference in page
        ref_match = re.search(r'bookingRef[^<]*>[^<]*<', html4)
        if ref_match:
            print(f"    Found: {ref_match.group(0)}")
        # Show bookings section
        section_start = html4.find("bookings") 
        if section_start >= 0:
            print(f"    Bookings section at pos {section_start}: {html4[section_start:section_start+500]}")
        else:
            print(f"    No 'bookings' in page. First 1000 chars: {html4[:1000]}")
else:
    print("    Skipping - my-trips page failed to load")

# ===== STEP 6: API endpoints =====
print("\n=== Step 6: API endpoints ===")
try:
    req6 = urllib.request.Request(f"{BASE}/api/flights?from=DAC&to=CAN&date=2026-06-24")
    resp6 = opener.open(req6)
    data6 = resp6.read().decode('utf-8')
    report("/api/flights endpoint works", resp6.status == 200)
    try:
        j = json.loads(data6)
        report("  - Valid JSON response", True, f"Keys: {list(j.keys()) if isinstance(j, dict) else 'list'}")
    except:
        report("  - Valid JSON response", False, "Not valid JSON")
except Exception as e:
    report("/api/flights", False, str(e)[:200])

# ===== SUMMARY =====
print("\n" + "="*60)
print("TEST SUMMARY")
print("="*60)
print(f"PASSED: {len(results['pass'])}")
for r in results["pass"]:
    print(r)
print(f"\nFAILED: {len(results['fail'])}")
for r in results["fail"]:
    print(r)
print("="*60)