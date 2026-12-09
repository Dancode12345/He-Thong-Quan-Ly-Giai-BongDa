"""Run ONLY in CI, on a disposable DB after reference demo verification."""
import os, re, secrets, sys, http.cookiejar, urllib.request, urllib.parse, urllib.error
from html import unescape
base=sys.argv[1].rstrip('/')
class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self,*args,**kwargs): return None
def browser(): return urllib.request.build_opener(NoRedirect(),urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()))
def req(b,path,data=None,expected=200):
    q=urllib.request.Request(base+path,data=None if data is None else urllib.parse.urlencode(data).encode('utf-8'))
    try: r=b.open(q,timeout=30)
    except urllib.error.HTTPError as e: r=e
    with r:
        body=r.read().decode('utf-8',errors='replace')
        assert r.code==expected,(path,r.code,expected,body[:500])
        return body
def token(html):
    match=re.search(r'name="csrf"\s+value="([A-Za-z0-9_-]{43})"',html)
    assert match
    return match.group(1)
b=browser()
csrf=token(req(b,'/login'))
req(b,'/login',dict(csrf=csrf,username=os.environ['FOOTBALL_BOOTSTRAP_USER'],password=os.environ['FOOTBALL_BOOTSTRAP_PASSWORD']),303)
csrf=token(req(b,'/manage/competitions?create=tournament'))
name='CI workspace '+secrets.token_hex(5)
req(b,'/manage/competitions',dict(csrf=csrf,action='tournament_create',competitionName=name,organizer='CI',venue='CI venue',name='Test season',start='2027-01-01',end='2027-01-12',format='roundrobin',type='football_3',players='3',ageCategory='open',audience='open',division='open',rosterLimit='10',win='3',draw='1',loss='0',rule='standard'),303)
dashboard=req(b,'/manage')
sid=next((i for i,label in re.findall(r'<option value="(\d+)"[^>]*>(.*?)</option>',dashboard,re.S) if name in unescape(label)),None)
assert sid
guest=browser()
req(guest,'/teams?season='+sid,expected=400)
def action(op):
    req(b,'/manage/competitions',dict(csrf=csrf,action='tournament_action',seasonId=sid,operation=op),303)
action('open_registration')
action('publish')
action('registration_enable')
form=req(guest,'/registration?season='+sid)
assert name in form
guest_token=token(form)
team='CI guest '+secrets.token_hex(4)
req(guest,'/registration',dict(csrf=guest_token,season=sid,name=team),303)
roster=req(b,'/manage/roster?season='+sid)
assert team in roster and 'Chờ duyệt' in roster
action('close_registration')
req(guest,'/registration',dict(csrf=guest_token,season=sid,name='Late '+team),400)
# Tiến's detailed content routes, scoped authorization and portable report files.
news_path='/manage/content/news'
rules_path='/manage/content/regulations'
req(guest,news_path+'?season='+sid,expected=403)
req(guest,rules_path+'?season='+sid,expected=403)
req(b,news_path+'?season='+sid)
req(b,rules_path+'?season='+sid)
headline='CI news '+secrets.token_hex(4)
rule_title='CI rule '+secrets.token_hex(4)
news_data=dict(csrf=csrf,action='save',seasonId=sid,title=headline,category='news',content='Tin kiểm thử',status='published')
req(b,news_path,dict(news_data,csrf='invalid'),403)
req(b,news_path,news_data,303)
assert headline in req(b,news_path+'?season='+sid)
public_news=req(guest,'/news?season='+sid)
assert headline in public_news,('Published headline must be visible immediately',headline,sid)
assert headline in req(guest,'/home?season='+sid),('Published headline must appear on the home page',headline)
# Also exercise the draft -> published transition; no retry or sleep masks a timestamp bug.
draft_title='CI draft '+secrets.token_hex(4)
req(b,news_path,dict(news_data,title=draft_title,status='draft'),303)
draft_page=req(b,news_path+'?season='+sid+'&keyword='+urllib.parse.quote(draft_title))
draft_id=re.search(r'name="newsId"\s+value="(\d+)"',draft_page)
assert draft_id and draft_title not in req(guest,'/news?season='+sid)
req(b,news_path,dict(csrf=csrf,action='status',seasonId=sid,newsId=draft_id.group(1),status='published'),303)
assert draft_title in req(guest,'/news?season='+sid)
rule_data=dict(csrf=csrf,action='save',seasonId=sid,title=rule_title,content='Điều lệ kiểm thử',version='1',status='published')
req(b,rules_path,rule_data,303)
assert rule_title in req(b,rules_path+'?season='+sid)
assert rule_title in req(guest,'/regulations?season='+sid)
req(guest,'/reports?season='+sid)
for fmt,signature,content_type in [('xlsx',b'PK','application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'),('pdf',b'%PDF','application/pdf')]:
    with guest.open(base+'/reports/export?season='+sid+'&format='+fmt,timeout=60) as response:
        assert response.code==200 and response.headers.get_content_type()==content_type
        assert response.read(4).startswith(signature),fmt
action('unpublish')
req(guest,'/reports/export?season='+sid+'&format=xlsx',expected=400)
req(guest,'/teams?season='+sid,expected=400)
req(b,'/manage/roster?season='+sid+'&tab=players')
req(b,'/manage/fixtures?season='+sid+'&tab=standings')
req(b,'/manage/content?season='+sid+'&tab=rules')
req(guest,'/manage/statistics?season='+sid,expected=403)
assert 'Ghi bàn, kiến tạo' in req(b,'/manage/statistics?season='+sid)
req(b,'/manage/statistics',dict(csrf='invalid',season=sid,match='1',action='record'),403)
req(b,'/manage/statistics',dict(csrf=csrf,season=sid,match='1',action='record'),403)
# Each detail servlet must render in the authorized scope, reject guests and require CSRF.
for route in ('groups','draw','roundrobin','knockout','schedule','officials'):
    path='/manage/fixtures/'+route
    req(guest,path+'?seasonId='+sid,expected=403)
    req(b,path+'?seasonId='+sid)
    req(b,path,dict(csrf='invalid',seasonId=sid,action='invalid'),403)
    req(b,path+'?seasonId=-1',expected=400)
print('PASS workspace: create profile, public visibility, registration, pending team, closed registration and independent tabs')
