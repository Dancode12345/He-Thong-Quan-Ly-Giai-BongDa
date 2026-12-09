"""Check reference demo data via authenticated dashboard and public views."""
import os, sys, re, urllib.request, urllib.parse, urllib.error, http.cookiejar
from html import unescape
base=sys.argv[1].rstrip('/')
b=urllib.request.build_opener(urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()))
def get(path):
    with b.open(base+path,timeout=30) as response:
        return response.read().decode('utf-8')
login=get('/login')
token=re.search(r'name="csrf"\s+value="([A-Za-z0-9_-]{43})"',login).group(1)
with b.open(urllib.request.Request(base+'/login',data=urllib.parse.urlencode(dict(csrf=token,username=os.environ['FOOTBALL_BOOTSTRAP_USER'],password=os.environ['FOOTBALL_BOOTSTRAP_PASSWORD'])).encode()),timeout=30) as response:
    dashboard=response.read().decode('utf-8')
    assert response.status==200
matches=re.findall(r'<option value="(\d+)"[^>]*>(.*?)</option>',dashboard,re.S)
sid=next((i for i,title in matches if 'Demo 14 đội' in unescape(title)),None)
assert sid, 'Reference demo not in management selector'
html=get('/manage?season='+sid)
for value in ('LQ10-11','<b>14</b>','<b>196</b>','<b>45</b>','<b>135</b>','45/45'):
    assert value in html,value
public=get('/teams?season='+sid)
assert 'LQ10-11' in public and 'Khóa 24' in public
stats=get('/statistics?season='+sid)
assert 'Nguyễn Minh Khôi' in stats and 'Trần Gia Huy' in stats
assert 'Bảng vua phá lưới' in stats and 'Bảng vua kiến tạo' in stats
assert 'Ghi bàn nổi bật' in get('/home?season='+sid)
news=get('/news?season='+sid)
assert 'LQ10-11 lên ngôi vô địch' in news and 'reference-demo/demo14-n08.svg' in news
assert 'NHÀ VÔ ĐỊCH' in get('/manage/competitions?tab=seasons')
print('PASS reference data: dashboard, public clubs, scorers and news')
