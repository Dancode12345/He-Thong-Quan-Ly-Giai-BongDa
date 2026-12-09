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
action('unpublish')
req(guest,'/teams?season='+sid,expected=400)
req(b,'/manage/roster?season='+sid+'&tab=players')
req(b,'/manage/fixtures?season='+sid+'&tab=standings')
req(b,'/manage/content?season='+sid+'&tab=rules')
# Each detail servlet must render in the authorized scope, reject guests and require CSRF.
for route in ('groups','draw','roundrobin','knockout','schedule','officials'):
    path='/manage/fixtures/'+route
    req(guest,path+'?seasonId='+sid,expected=403)
    req(b,path+'?seasonId='+sid)
    req(b,path,dict(csrf='invalid',seasonId=sid,action='invalid'),403)
    req(b,path+'?seasonId=-1',expected=400)
print('PASS workspace: create profile, public visibility, registration, pending team, closed registration and independent tabs')
