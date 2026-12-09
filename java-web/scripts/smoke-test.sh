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
python -c 'import json; d=json.load(open("/tmp/football-health.json")); assert d["status"]=="ok" and d["tables"]==23 and d["expectedTables"]==23 and d["competitionProfile"] and d["resultReview"], d'
for route in home competitions teams fixtures results statistics news regulations; do
  code=$(curl -sS --max-time 30 -D "/tmp/football-$route.headers" -o "/tmp/football-$route.html" -w '%{http_code}' "$base/$route")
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
# Check both the HTTP encoding and static Vietnamese in every rendered JSP include.
routes = ('home','competitions','teams','fixtures','results','statistics','news','regulations')
for route in routes:
    headers = Path('/tmp/football-'+route+'.headers').read_text(encoding='iso-8859-1').lower()
    assert any(line.startswith('content-type:') and 'text/html' in line and 'charset=utf-8' in line.replace(' ', '') for line in headers.splitlines()), (route, headers)
    html = unicodedata.normalize('NFC', unescape(Path('/tmp/football-'+route+'.html').read_text(encoding='utf-8')))
    for expected in ('HỆ THỐNG QUẢN LÝ GIẢI BÓNG ĐÁ', 'Hệ Thống Quản Lý Giải Bóng Đá', 'Khám phá', 'Thông tin giải đấu', 'Thông tin được cập nhật từ SQL Server.'):
        assert expected in html, f'{route}: incorrect Vietnamese text: {expected!r}'
    if route != 'competitions':
        assert 'Giải đấu đang theo dõi' in html, f'{route}: incorrect season selector encoding'
    print(f'PASS UTF-8 /{route}: header, footer and season selector')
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
python - <<'PY'
from pathlib import Path
from html import unescape
html = unescape(Path('/tmp/football-check.html').read_text(encoding='utf-8'))
assert 'Không thể tải dữ liệu' in html and 'Khám phá' in html, 'Error JSP UTF-8 regression'
print('PASS UTF-8 error page')
PY
check_status 403 GET '/manage'
check_status 405 POST '/teams'
check_status 404 GET '/WEB-INF/views/list.jsp'

# Auth UI is public; protected routes and writes require a valid session/CSRF.
check_status 200 GET '/login'
grep -Fq 'Khu vực quản trị' /tmp/football-check.html
grep -Fq 'name="csrf"' /tmp/football-check.html
check_status 403 POST '/login'
check_status 403 GET '/account/password'
check_status 403 GET '/manage/system'
check_status 200 GET '/standings'
grep -Fq 'Bảng xếp hạng chính thức' /tmp/football-check.html
grep -Fq 'FC Phố Biển Nha Trang' /tmp/football-check.html
check_status 403 GET '/manage/results'
check_status 403 GET '/manage/discipline'
check_status 403 GET '/manage/content/news'
check_status 403 GET '/manage/content/regulations'
check_status 200 GET '/reports'
check_status 403 GET '/manage/statistics'
check_status 400 GET '/statistics?season=-1'
if [ -n "${FOOTBALL_BOOTSTRAP_PASSWORD:-}" ]; then
  python3 "$(dirname "$0")/auth-smoke.py" "$base"
fi
