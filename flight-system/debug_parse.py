import re
from pathlib import Path
text = Path('src/main/resources/data.sql').read_text(encoding='utf-8')
block = re.search(r"INSERT INTO\s+flights\s*\(.*?\)\s*VALUES(.*?);", text, re.S | re.I).group(1)
print('BLOCK LEN', len(block))
records = []
buf = ''
depth = 0
in_string = False
prev_char = ''
for ch in block:
    if ch == "'" and prev_char != "\\":
        in_string = not in_string
    if not in_string:
        if ch == '(':
            depth += 1
        elif ch == ')':
            depth -= 1
    buf += ch
    if not in_string and depth == 0 and buf.strip():
        chunk = buf.strip()
        if chunk.endswith(','):
            records.append(chunk[:-1].strip())
            buf = ''
        elif chunk.endswith(')'):
            records.append(chunk.strip())
            buf = ''
    prev_char = ch
print('RECORDS', len(records))
for i, r in enumerate(records[:10], 1):
    print('REC', i, len(r), r[:100].replace('\n',' '))
print('LAST REC', len(records[-1]), records[-1][-120:].replace('\n',' '))
for idx,r in enumerate(records[-5:], start=len(records)-4):
    print(idx, r[:80].replace('\n',' '))
