import re
from pathlib import Path
text = Path('src/main/resources/data.sql').read_text(encoding='utf-8')
pattern = re.compile(r"INSERT INTO\s+(airports|airlines|flights)\s*\(.*?\)\s*VALUES(.*?);", re.S | re.I)
found = False
for m in pattern.finditer(text):
    found = True
    print('TABLE', m.group(1))
    print('LENGTH', len(m.group(2)))
    print(m.group(2)[:200].replace('\n', ' '))
    print('---')
if not found:
    print('NO MATCH')
