"""Real HTTP/SQL integration regression, only for disposable CI database."""
import os, re, secrets, subprocess, sys, urllib.request, urllib.parse, urllib.error, http.cookiejar
from html import unescape

assert os.environ.get('GITHUB_ACTIONS') == 'true'
base=sys.argv[1].rstrip('/')
assert base=='http://127.0.0.1:8080/football'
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
        return unescape(body)
def token(html):
    m=re.search(r'name="csrf"\s+value="([A-Za-z0-9_-]{43})"',html)
    assert m,'Missing CSRF token'
    return m.group(1)
def login(name,password):
    b=browser()
    req(b,'/login',dict(csrf=token(req(b,'/login')),username=name,password=password),303)
    return b
def sql(q):
    return subprocess.check_output(['docker','exec','-e','SQLCMDPASSWORD','football-sql-ci',
        '/opt/mssql-tools18/bin/sqlcmd','-S','localhost','-U','sa','-d','QL_GIAIBONGDA_KHANHHOA','-C','-b','-h','-1','-W','-Q','SET NOCOUNT ON; '+q],text=True).strip()
def scalar(q): return int(sql(q))
admin=login(os.environ['FOOTBALL_BOOTSTRAP_USER'],os.environ['FOOTBALL_BOOTSTRAP_PASSWORD'])
at=token(req(admin,'/manage/system'))
tag=secrets.token_hex(5)
coach_name='ci_team_coach_'+tag
other_name='ci_team_other_'+tag
ref_name='ci_team_ref_'+tag
password=secrets.token_urlsafe(24)
for user in (coach_name,other_name,ref_name):
    req(admin,'/manage/system',dict(csrf=at,action='create',username=user,fullName=user,email=user+'@example.invalid',password=password),303)
name='CI Teams '+tag
req(admin,'/manage/competitions',dict(csrf=at,action='tournament_create',competitionName=name,organizer='CI',venue='CI venue',name='Teams season',start='2027-01-01',end='2027-01-12',format='roundrobin',type='football_3',players='3',ageCategory='open',audience='open',division='open',rosterLimit='10',win='3',draw='1',loss='0',rule='standard'),303)
sid=scalar(f"SELECT s.season_id FROM dbo.seasons s JOIN dbo.competitions c ON c.competition_id=s.competition_id WHERE c.name='{name}'")
cid=scalar(f"SELECT competition_id FROM dbo.seasons WHERE season_id={sid}")
for user,role in ((coach_name,'coach'),(other_name,'coach'),(ref_name,'referee')):
    uid=scalar(f"SELECT user_id FROM dbo.users WHERE username='{user}'")
    req(admin,'/manage/system',dict(csrf=at,action='grant',userId=uid,competitionId=cid,seasonId=sid,role=role),303)
coach=login(coach_name,password)
other=login(other_name,password)
ref=login(ref_name,password)
route='/manage/teams'
season_page=f'{route}?season={sid}'
ct=token(req(coach,season_page))
ot=token(req(other,season_page))
rt=token(req(ref,'/account/password'))
assert 'Hồ sơ đội & đội hình' in req(admin,'/manage/roster?season='+str(sid))
req(browser(),season_page,expected=403)
req(admin,route,dict(action='register',seasonId=sid,name='No CSRF'),403)
def teamop(b,t,op,expected=303,**data):
    return req(b,route,dict(csrf=t,action=op,seasonId=sid,**data),expected)
def lifecycle(op,expected=303):
    return req(admin,'/manage/competitions',dict(csrf=at,action='tournament_action',seasonId=sid,operation=op),expected)
lifecycle('open_registration')
lifecycle('publish')
home_name='CI Home '+tag
away_name='CI Away '+tag
teamop(coach,ct,'register',name=home_name,homeColor='Blue',awayColor='White')
teamop(other,ot,'register',name=away_name)
teamop(coach,ct,'register',name=home_name,expected=400)
teamop(ref,rt,'register',name='Ref cannot register',expected=403)
home=scalar(f"SELECT team_id FROM dbo.teams WHERE season_id={sid} AND name='{home_name}'")
away=scalar(f"SELECT team_id FROM dbo.teams WHERE season_id={sid} AND name='{away_name}'")
assert home_name in req(coach,season_page) and away_name not in req(coach,season_page)
req(browser(),f'/teams/detail?id={home}',expected=404)
teamop(coach,ct,'review',teamId=home,status='approved',expected=403)
teamop(admin,at,'review',teamId=home,status='pending',reviewNote='Supply missing papers')
teamop(admin,at,'review',teamId=home,status='approved')
teamop(admin,at,'review',teamId=away,status='approved')
teamop(coach,ct,'update_profile',teamId=home,shortName='CIH',city='CI city',homeColor='Blue',awayColor='White',managementJson='{"assistant":"CI"}')
teamop(coach,ct,'update_profile',teamId=home,managementJson='{broken}',expected=400)
teamop(coach,ct,'update_profile',teamId=away,shortName='Forbidden',expected=403)
assert 'CI city' in req(browser(),f'/teams/detail?id={home}')
lifecycle('unpublish')
req(browser(),f'/teams/detail?id={home}',expected=404)
lifecycle('publish')
assert f'/teams/detail?id={home}' in req(browser(),f'/teams?season={sid}')
player_route=route+'/players'
def playerop(b,t,team,op,expected=303,**data):
    return req(b,player_route,dict(csrf=t,teamId=team,action=op,**data),expected)
req(other,f'{player_route}?teamId={home}',expected=403)
assert 'Nộp tham chiếu giấy tờ' not in req(coach,f'{player_route}?teamId={home}')
teamop(admin,at,'close_registration',expected=409)
players={}
for b,t,tid in ((coach,ct,home),(other,ot,away)):
    ids=[]
    for n,pos in ((1,'GK'),(2,'DF'),(3,'FW')):
        pname=f'CI Player {tid} {n}'
        playerop(b,t,tid,'register_player',fullName=pname,birthDate='2000-01-01',position=pos,jerseyNumber=n)
        pid=scalar(f"SELECT player_id FROM dbo.players WHERE team_id={tid} AND jersey_number={n}")
        ids.append(pid)
        for typ in ('identity','medical','insurance'):
            playerop(b,t,tid,'submit_document',playerId=pid,docType=typ,privateFileKey=f'private/ci/{tag}/{pid}-{typ}.enc')
            did=scalar(f"SELECT MAX(document_id) FROM dbo.player_documents WHERE player_id={pid} AND doc_type='{typ}'")
            playerop(b,t,tid,'verify_document',documentId=did,verifyStatus='approved',expected=403)
            playerop(admin,at,tid,'verify_document',documentId=did,verifyStatus='approved')
        assert scalar(f"SELECT CONVERT(int,eligible) FROM dbo.players WHERE player_id={pid}")==1
    players[tid]=ids
p1,p2,p3=players[home]
playerop(coach,ct,home,'register_player',fullName='Duplicate',position='FW',jerseyNumber=1,expected=400)
playerop(other,ot,away,'assign_jersey',playerId=p1,jerseyNumber=9,expected=403)
playerop(coach,ct,home,'swap_jersey',playerAId=p1,playerBId=p2)
assert scalar(f"SELECT jersey_number FROM dbo.players WHERE player_id={p1}")==2
playerop(coach,ct,home,'swap_jersey',playerAId=p1,playerBId=p2)
playerop(coach,ct,home,'submit_document',playerId=p1,docType='identity',privateFileKey='https://example.invalid/file',expected=400)
playerop(coach,ct,home,'submit_document',playerId=p1,docType='identity',privateFileKey=f'private/ci/{tag}/replacement.enc')
assert scalar(f"SELECT CONVERT(int,eligible) FROM dbo.players WHERE player_id={p1}")==0
req(admin,'/manage/roster',dict(csrf=at,season=sid,action='player_eligibility',playerId=p1,eligible=1),400)
teamop(admin,at,'close_registration',expected=409)
replacement=scalar(f"SELECT MAX(document_id) FROM dbo.player_documents WHERE player_id={p1} AND doc_type='identity'")
playerop(admin,at,home,'verify_document',documentId=replacement,verifyStatus='approved')
assert 'private/ci/' not in req(browser(),f'/teams/detail?id={home}')
teamop(admin,at,'close_registration')
teamop(coach,ct,'register',name='Late entry',expected=409)
req(admin,'/manage/fixtures',dict(csrf=at,season=sid,action='generate'),303)
mid=scalar(f"SELECT MIN(match_id) FROM dbo.matches WHERE season_id={sid}")
refid=scalar(f"SELECT user_id FROM dbo.users WHERE username='{ref_name}'")
# CI fixture assignment, no production data.
sql(f"INSERT dbo.match_officials(match_id,user_id,official_role) VALUES({mid},{refid},'referee')")
lineup_route=route+'/lineups'
detail=f'{lineup_route}?matchId={mid}&teamId={home}'
assert 'Nộp đội hình' in req(coach,detail)
req(other,detail,expected=403)
assert 'Nộp đội hình' not in req(ref,detail)
def lineupop(b,t,op,expected=303,**data):
    return req(b,lineup_route,dict(csrf=t,matchId=mid,teamId=home,action=op,**data),expected)
selection={f'selection_{p}':'starter' for p in players[home]}
lineupop(coach,ct,'submit_lineup',captainPlayerId=p1,**{f'selection_{p1}':'starter'},expected=400)
lineupop(coach,ct,'submit_lineup',captainPlayerId=p1,**selection)
assert scalar(f"SELECT COUNT(*) FROM dbo.match_lineups WHERE match_id={mid} AND team_id={home}")==3
lineupop(coach,ct,'approve_lineup',expected=403)
lineupop(ref,rt,'approve_lineup')
assert scalar(f"SELECT COUNT(*) FROM dbo.match_lineups WHERE match_id={mid} AND team_id={home} AND approved_at IS NOT NULL")==3
lineupop(coach,ct,'submit_lineup',captainPlayerId=p1,expected=409,**selection)
lineupop(ref,rt,'approve_lineup',expected=409)
playerop(admin,at,home,'assign_jersey',playerId=p1,jerseyNumber=9,expected=409)
assert scalar(f"SELECT COUNT(*) FROM dbo.audit_logs WHERE action LIKE 'TEAMS_%' AND entity_id IN ({sid},{home},{away},{mid})")>=20
print('PASS teams real HTTP/SQL: registration, scoped roles, privacy, document eligibility, jerseys, closing, scheduling, lineup and audit')
