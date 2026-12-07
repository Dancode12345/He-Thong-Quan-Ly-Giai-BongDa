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
system = request(b, '/manage/system')
assert 'Tài khoản, phân quyền' in unescape(system)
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
assert 'PASSWORD_CHANGED' in request(b, '/manage/system')
request(b, '/logout', dict(csrf=csrf(request(b, '/manage'))), expected=303)
request(b, '/manage', expected=403)
print('PASS authentication: invalid password, CSRF, admin dashboard, user creation, denied admin access, password change, logout and audit')
