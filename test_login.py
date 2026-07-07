import urllib.request, urllib.parse, http.cookiejar, re, sys

# Create cookie jar
cj = http.cookiejar.CookieJar()
opener = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(cj))

# Step 1: Get login page to fetch CSRF token
req = urllib.request.Request("http://localhost:8082/login")
resp = opener.open(req)
html = resp.read().decode('utf-8')

# Extract CSRF token
match = re.search(r'<meta name="_csrf" content="([^"]+)"', html)
if not match:
    print("FAIL: Could not find CSRF token")
    sys.exit(1)

csrf = match.group(1)
print(f"CSRF Token: {csrf[:20]}...")

# Step 2: Login
data = urllib.parse.urlencode({
    "email": "rabbyziljalal@gmail.com",
    "password": "123456",
    "_csrf": csrf
}).encode()

req2 = urllib.request.Request("http://localhost:8082/login", data=data, method='POST')
# Don't follow redirect, we want to see if we get 302 (success)
class NoRedirectHandler(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        return None

no_redirect_opener = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(cj), NoRedirectHandler)
try:
    resp2 = no_redirect_opener.open(req2)
    print(f"Login response code: {resp2.status}")
    print(f"Login response body: {resp2.read().decode('utf-8')[:200]}")
except urllib.error.HTTPError as e:
    print(f"Login response code: {e.code}")
    print(f"Login response body: {e.read().decode('utf-8')[:200]}")

# Step 3: Check cookies
print(f"\nCookies: {len(cj)} cookie(s)")
for c in cj:
    print(f"  {c.name}: {c.value[:20] if c.value else 'None'}...")

# Step 4: Try accessing /search (authenticated page)
req3 = urllib.request.Request("http://localhost:8082/search")
resp3 = opener.open(req3)
html3 = resp3.read().decode('utf-8')
print(f"\n/search - Status: {resp3.status}, Length: {len(html3)}")
print(f"First 300 chars: {html3[:300]}")

# Step 5: Try My Trips
req4 = urllib.request.Request("http://localhost:8082/mytrips")
try:
    resp4 = opener.open(req4)
    html4 = resp4.read().decode('utf-8')
    print(f"\n/mytrips - Status: {resp4.status}, Length: {len(html4)}")
    print(f"First 300 chars: {html4[:300]}")
except urllib.error.HTTPError as e:
    print(f"\n/mytrips - Status: {e.code}")
    print(f"Body: {e.read().decode('utf-8')[:500]}")