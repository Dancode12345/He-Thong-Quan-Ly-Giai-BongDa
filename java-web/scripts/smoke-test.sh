#!/bin/bash
set -euo pipefail
base="${1:-http://127.0.0.1:8080/football}"
ready=0
for attempt in $(seq 1 60); do
  if curl -fsS --connect-timeout 2 --max-time 10 "$base/api/health" > /tmp/football-health.json; then
    ready=1
    break
  fi
  sleep 2
done
test "$ready" = 1
cat /tmp/football-health.json
python -c 'import json; d=json.load(open("/tmp/football-health.json")); assert d["status"]=="ok" and d["tables"]==21, d'
for route in home competitions teams fixtures results statistics news regulations; do
  code=$(curl -sS --max-time 30 -o "/tmp/football-$route.html" -w '%{http_code}' "$base/$route")
  echo "GET /$route => $code"
  if [ "$code" != 200 ]; then
    head -c 3000 "/tmp/football-$route.html"
    exit 1
  fi
done
python - <<'PY'
from pathlib import Path
from html import unescape
import unicodedata
for route, expected in [('teams','FC Phố Biển Nha Trang'), ('results','2 - 1')]:
    html = unicodedata.normalize('NFC', unescape(Path('/tmp/football-'+route+'.html').read_text(encoding='utf-8')))
    if expected not in html:
        print(html[:4000])
        raise AssertionError(f'{route}: expected {expected!r}')
    print(f'PASS {route}: {expected}')
PY
check_status() {
  expected="$1"
  method="$2"
  route="$3"
  actual=$(curl -sS --max-time 30 -o /tmp/football-check.html -w '%{http_code}' -X "$method" "$base$route")
  echo "$method $route => $actual (expected $expected)"
  if [ "$actual" != "$expected" ]; then
    head -c 3000 /tmp/football-check.html
    exit 1
  fi
}
check_status 400 GET '/teams?season=-1'
check_status 403 GET '/manage'
check_status 405 POST '/teams'
check_status 404 GET '/WEB-INF/views/list.jsp'
