"""Only invoked against CI's disposable SQL Server when explicitly configured."""
import os
import sys
import re
import secrets
import urllib.request
import urllib.parse
import urllib.error
import http.cookiejar
from html import unescape

base = sys.argv[1].rstrip('/')
class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        return None
def browser():
    return urllib.request.build_opener(NoRedirect(), urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()))
def request(b, path, data=None, expected=200):
    req = urllib.request.Request(base + path, data=None if data is None else urllib.parse.urlencode(data).encode('utf-8'))
    try:
        response = b.open(req, timeout=30)
    except urllib.error.HTTPError as e:
        response = e
    with response:
        code = response.code
        body = response.read().decode('utf-8', errors='replace')
    assert code == expected, (path, code, expected)
    return body
def csrf(html):
    found = re.search(r'name="csrf"\s+value="([A-Za-z0-9_-]{43})"', html)
    assert found, 'Missing CSRF token'
    return found.group(1)
def login(b, username, password, expected=303):
    token = csrf(request(b, '/login'))
    return request(b, '/login', dict(csrf=token, username=username, password=password), expected)

username = os.environ['FOOTBALL_BOOTSTRAP_USER']
password = os.environ['FOOTBALL_BOOTSTRAP_PASSWORD']
b = browser()
login(b, username, password + 'wrong', 401)
request(b, '/manage', expected=403)
login(b, username, password)
html = request(b, '/manage')
assert 'Tổng quan' in html and 'Xin chào' in html
assert 'Không gian điều hành' in html and 'Tiến độ lịch đã lập' in html
assert 'Đội đã duyệt' in html and 'Hoạt động gần đây' in html
system = request(b, '/manage/system')
assert 'Quản lý tài khoản' in unescape(system)
assert 'name="action" value="grant"' not in system
staff = request(b, '/manage/system?tab=staff')
assert 'Phân công nhân sự' in staff and 'name="action" value="grant"' in staff
assert 'name="action" value="create"' not in staff
assert 'Nhật ký hoạt động' in request(b, '/manage/system?tab=audit')
for tab in ('competitions','seasons','venues','announcements'):
    workspace = request(b, '/manage/competitions?tab='+tab)
    for other in ('competitions','seasons','venues','announcements'):
        assert ('id="'+other+'"' in workspace) == (other==tab), (tab,other)
assert 'id="seasons"' in request(b, '/manage/competitions')
assert 'Loại hình &amp; điều kiện tham dự' in request(b, '/manage/competitions?tab=seasons&create=tournament')
assert 'Nhập và xuất dữ liệu' in request(b, '/manage/data')
for route, tabs in [('roster',('teams','groups','players')),('fixtures',('matches','standings')),('content',('news','rules')),('staff',('staff',))]:
    for tab in tabs:
        assert 'Giải đang quản lý' in request(b, '/manage/'+route+'?tab='+tab), (route,tab)
    request(browser(), '/manage/'+route, expected=403)
results = request(b, '/manage/results')
assert 'Kết quả và biên bản trận đấu' in unescape(results)
# Each Tomcat instance uses the same disposable DB; the first smoke run creates
# newer seasons. Select the seeded season explicitly rather than the latest one.
demo_id = next((i for i, label in re.findall(r'<option value="(\d+)"[^>]*>(.*?)</option>', results, re.S)
                if 'Mùa giải demo 2026' in unescape(label)), None)
assert demo_id, 'Missing seeded season in result selector'
results = request(b, '/manage/results?season='+demo_id)
assert 'FC Phố Biển Nha Trang' in unescape(results)
match_id = re.search(r'[?&]match=(\d+)', unescape(results))
assert match_id, 'Missing seeded match detail link'
assert 'Diễn biến hợp lệ' in unescape(request(b, '/manage/results?season='+demo_id+'&match='+match_id.group(1)))
assert 'Kỷ luật & khiếu nại' in unescape(request(b, '/manage/discipline?season='+demo_id))
assert 'Bảng xếp hạng chính thức' in unescape(request(b, '/standings?season='+demo_id))
request(browser(), '/manage/results', expected=403)
request(browser(), '/manage/discipline', expected=403)
request(b, '/manage/results', dict(action='start'), expected=403)
print('PASS result, standings, discipline routes and CSRF')
request(browser(), '/registration')
request(browser(), '/registration', dict(season='1',name='Unauthorized registration'), expected=403)
comp = request(b, '/manage/competitions?tab=competitions')
comp_name = 'UI regression '+secrets.token_hex(4)
request(b, '/manage/competitions', dict(csrf=csrf(comp), action='competition_create', name=comp_name, organizer='CI', description='Layout test'), expected=303)
assert comp_name in request(b, '/manage/competitions?tab=competitions')
combined_name = 'CI combined '+secrets.token_hex(5)
request(b, '/manage/competitions', dict(csrf=csrf(comp), action='tournament_create', competitionName=combined_name, organizer='CI', description='Atomic create', name='Season 2027', start='2027-01-01', end='2027-01-10', format='groups', type='football_7', ageCategory='open', audience='open', division='open', rosterLimit='20', players='7', win='3', draw='1', loss='0', rule='standard'), expected=303)
assert combined_name in request(b, '/manage/competitions?tab=seasons')
assert combined_name in request(b, '/manage/competitions?tab=competitions')
print('PASS separated admin workspaces and atomic tournament creation')
token = csrf(system)
request(b, '/manage/system', dict(action='create'), expected=403)
member = 'ci_user_' + secrets.token_hex(5)
member_password = secrets.token_urlsafe(24)
request(b, '/manage/system', dict(csrf=token, action='create', username=member, fullName='CI Test Member', email=member+'@example.invalid', password=member_password), expected=303)
assert member in request(b, '/manage/system')
guest = browser()
login(guest, member, member_password)
request(guest, '/manage/system', expected=403)
p = request(guest, '/account/password')
replacement = secrets.token_urlsafe(24)
request(guest, '/account/password', dict(csrf=csrf(p), current=member_password, replacement=replacement, confirm=replacement), expected=303)
request(guest, '/manage', expected=403)
login(guest, member, member_password, 401)
login(guest, member, replacement)
request(guest, '/logout', dict(csrf=csrf(request(guest, '/manage'))), expected=303)
request(guest, '/manage', expected=403)
assert 'PASSWORD_CHANGED' in request(b, '/manage/system?tab=audit')
request(b, '/logout', dict(csrf=csrf(request(b, '/manage'))), expected=303)
request(b, '/manage', expected=403)
print('PASS authentication: invalid password, CSRF, admin dashboard, user creation, denied admin access, password change, logout and audit')
