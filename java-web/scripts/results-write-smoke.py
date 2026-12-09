"""CI-only HTTP/SQL integration test for MOD-05 and MOD-06; disposable database."""
import os, sys, re, secrets, subprocess, http.cookiejar
import urllib.request, urllib.error, urllib.parse
from html import unescape

assert os.environ.get('GITHUB_ACTIONS') == 'true', 'Run only on disposable GitHub Actions database'
base = sys.argv[1].rstrip('/')
assert base == 'http://127.0.0.1:8080/football'
class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *args, **kwargs): return None
def browser(): return urllib.request.build_opener(NoRedirect(), urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()))
def req(b, path, data=None, expected=200):
    q=urllib.request.Request(base+path, data=None if data is None else urllib.parse.urlencode(data).encode('utf-8'))
    try: r=b.open(q,timeout=30)
    except urllib.error.HTTPError as e: r=e
    with r:
        body=r.read().decode('utf-8',errors='replace')
        assert r.code==expected,(path,r.code,expected,body[:350])
        return unescape(body)
def token(html):
    found=re.search(r'name="csrf"\s+value="([A-Za-z0-9_-]{43})"',html)
    assert found,'Missing CSRF'
    return found.group(1)
def login(name,password):
    b=browser()
    req(b,'/login',dict(csrf=token(req(b,'/login')),username=name,password=password),303)
    return b
def sql(query):
    return subprocess.check_output(['docker','exec','-e','SQLCMDPASSWORD','football-sql-ci',
        '/opt/mssql-tools18/bin/sqlcmd','-S','localhost','-U','sa','-d','QL_GIAIBONGDA_KHANHHOA','-C','-b','-h','-1','-W','-Q',
        'SET NOCOUNT ON; '+query],text=True).strip()
admin=login(os.environ['FOOTBALL_BOOTSTRAP_USER'],os.environ['FOOTBALL_BOOTSTRAP_PASSWORD'])
sys_token=token(req(admin,'/manage/system'))
tag=secrets.token_hex(5)
ref_name='ci_ref_'+tag
coach_name='ci_coach_'+tag
password=secrets.token_urlsafe(24)
for user in (ref_name,coach_name):
    req(admin,'/manage/system',dict(csrf=sys_token,action='create',username=user,fullName=user,email=user+'@example.invalid',password=password),303)
# Fixture uses actual database relationships; no production data or schema resets.
ids=sql(f"""
SET ANSI_NULLS ON; SET ANSI_PADDING ON; SET ANSI_WARNINGS ON; SET ARITHABORT ON;
SET CONCAT_NULL_YIELDS_NULL ON; SET QUOTED_IDENTIFIER ON; SET NUMERIC_ROUNDABORT OFF;
SET XACT_ABORT ON; BEGIN TRAN;
DECLARE @ref bigint=(SELECT user_id FROM dbo.users WHERE username='{ref_name}'),
 @coach bigint=(SELECT user_id FROM dbo.users WHERE username='{coach_name}'),
 @admin bigint=(SELECT user_id FROM dbo.users WHERE username='ci_admin');
INSERT dbo.competitions(name,organizer) VALUES('CI results {tag}','CI');
DECLARE @comp bigint=SCOPE_IDENTITY();
INSERT dbo.seasons(competition_id,name,start_date,end_date,format,players_per_side,status,registration_closed,is_published)
 VALUES(@comp,'CI results {tag}','2027-01-01','2027-01-31','roundrobin',3,'ongoing',1,1);
DECLARE @season bigint=SCOPE_IDENTITY();
INSERT dbo.user_roles(user_id,competition_id,season_id,role) VALUES(@ref,@comp,@season,'referee'),(@coach,@comp,@season,'coach');
INSERT dbo.teams(season_id,name,short_name,status,coach_user_id) VALUES(@season,'CI Home {tag}','CIH','approved',@coach);
DECLARE @home bigint=SCOPE_IDENTITY();
INSERT dbo.teams(season_id,name,short_name,status) VALUES(@season,'CI Away {tag}','CIA','approved');
DECLARE @away bigint=SCOPE_IDENTITY();
INSERT dbo.players(team_id,full_name,jersey_number,eligible) VALUES(@home,'CI Starter',1,1);
DECLARE @player bigint=SCOPE_IDENTITY();
INSERT dbo.players(team_id,full_name,jersey_number,eligible) VALUES(@home,'CI Substitute',2,1);
DECLARE @sub bigint=SCOPE_IDENTITY();
INSERT dbo.matches(season_id,home_team_id,away_team_id,stage,round_number,scheduled_at,status)
 VALUES(@season,@home,@away,'roundrobin',1,SYSDATETIME(),'upcoming');
DECLARE @match bigint=SCOPE_IDENTITY();
INSERT dbo.matches(season_id,home_team_id,away_team_id,stage,round_number,scheduled_at,status)
 VALUES(@season,@away,@home,'roundrobin',2,DATEADD(day,1,SYSDATETIME()),'upcoming');
DECLARE @next bigint=SCOPE_IDENTITY();
INSERT dbo.match_officials(match_id,user_id,official_role,assigned_by) VALUES(@match,@ref,'referee',@admin);
INSERT dbo.match_lineups(match_id,team_id,player_id,selection_type,match_status,approved_by,approved_at)
 VALUES(@match,@home,@player,'starter','on_field',@admin,SYSDATETIME()),
       (@match,@home,@sub,'substitute','bench',@admin,SYSDATETIME()),
       (@next,@home,@player,'starter','on_field',@admin,SYSDATETIME());
COMMIT;
SELECT CONCAT(@season,',',@home,',',@away,',',@player,',',@sub,',',@match,',',@next);
""")
season,home,away,player,sub,match,nxt=map(int,ids.split(','))
ref=login(ref_name,password)
coach=login(coach_name,password)
route='/manage/results'
detail=f'{route}?season={season}&match={match}'
at=token(req(admin,detail)); rt=token(req(ref,detail))
# Coach result detail is intentionally read-only and has no POST form.
assert 'Diễn biến hợp lệ' in req(coach,detail)
ct=token(req(coach,'/manage/discipline?season='+str(season)))
def result(b,t,op,mid=match,expected=303,**data):
    return req(b,route,dict(csrf=t,season=season,match=mid,action=op,**data),expected)
def discipline(b,t,op,expected=303,**data):
    return req(b,'/manage/discipline',dict(csrf=t,season=season,action=op,**data),expected)
def expect(query,value):
    actual=sql(query)
    assert actual==str(value),(query,actual,value)
# Assigned referee only; coach cannot write results; unauthorized referee cannot start other match.
result(coach,ct,'start',expected=403)
result(ref,rt,'start',mid=nxt,expected=403)
req(ref,'/manage/discipline?season='+str(season),expected=403)
req(ref,f'{route}?season=1',expected=403)
result(ref,rt,'start')
expect(f"SELECT status FROM dbo.matches WHERE match_id={match}",'live')
result(ref,rt,'card',player=player,minute=10,cardType='yellow')
result(ref,rt,'card',player=player,minute=10,cardType='yellow',expected=400)
result(ref,rt,'card',player=player,minute=15,cardType='yellow')
expect(f"SELECT match_status FROM dbo.match_lineups WHERE match_id={match} AND player_id={player}",'sent_off')
event=sql(f"SELECT MAX(event_id) FROM dbo.match_events WHERE match_id={match}")
result(ref,rt,'undoEvent',event=event)
expect(f"SELECT match_status FROM dbo.match_lineups WHERE match_id={match} AND player_id={player}",'on_field')
result(ref,rt,'substitution',player=player,incoming=sub,minute=20)
expect(f"SELECT match_status FROM dbo.match_lineups WHERE match_id={match} AND player_id={sub}",'on_field')
event=sql(f"SELECT MAX(event_id) FROM dbo.match_events WHERE match_id={match}")
result(ref,rt,'undoEvent',event=event)
expect(f"SELECT match_status FROM dbo.match_lineups WHERE match_id={match} AND player_id={sub}",'bench')
# Statistics and results must share the same event stream. Add approved test players.
ids2=sql(f"""
SET ANSI_NULLS ON; SET ANSI_PADDING ON; SET ANSI_WARNINGS ON; SET ARITHABORT ON;
SET CONCAT_NULL_YIELDS_NULL ON; SET QUOTED_IDENTIFIER ON; SET NUMERIC_ROUNDABORT OFF;
DECLARE @admin bigint=(SELECT user_id FROM dbo.users WHERE username='ci_admin');
INSERT dbo.players(team_id,full_name,jersey_number,eligible) VALUES({home},'CI Assist {tag}',3,1);
DECLARE @assist bigint=SCOPE_IDENTITY();
INSERT dbo.players(team_id,full_name,jersey_number,eligible) VALUES({away},'CI Opponent {tag}',4,1);
DECLARE @opponent bigint=SCOPE_IDENTITY();
INSERT dbo.match_lineups(match_id,team_id,player_id,selection_type,match_status,approved_by,approved_at)
VALUES({match},{home},@assist,'starter','on_field',@admin,SYSDATETIME()),
({match},{away},@opponent,'starter','on_field',@admin,SYSDATETIME());
SELECT CONCAT(@assist,',',@opponent);
""")
assist,opponent=map(int,ids2.split(','))
goals_route='/manage/statistics'
def goal(b,t,op='record',expected=303,**data):
    return req(b,goals_route,dict(csrf=t,season=season,match=match,action=op,**data),expected)
req(ref,f'{goals_route}?season={season}&match={match}')
goal(coach,ct,expected=403,type='goal',minute=21,player=player)
goal(ref,rt,expected=400,type='goal',minute=21,player=player,assist=opponent)
goal(ref,rt,type='goal',minute=21,player=player,assist=assist)
goal(ref,rt,expected=400,type='goal',minute=21,player=player,assist=assist)
goal(ref,rt,type='goal',minute=22,player=player,assist=assist)
goal(ref,rt,expected=400,type='own_goal',minute=23,player=player,assist=assist)
goal(ref,rt,type='own_goal',minute=23,player=player)
goal_id=sql(f"SELECT MAX(event_id) FROM dbo.match_events WHERE match_id={match}")
goal(ref,rt,'undo',event=goal_id)
expect(f"SELECT CAST(is_valid AS int) FROM dbo.match_events WHERE event_id={goal_id}",0)
goal(ref,rt,type='own_goal',minute=23,player=player)
expect(f"SELECT COUNT(*) FROM dbo.match_events WHERE match_id={match} AND event_type='goal' AND is_valid=1",2)
expect(f"SELECT COUNT(*) FROM dbo.match_events WHERE match_id={match} AND event_type='own_goal' AND is_valid=1",1)
assert 'CI Assist '+tag not in req(browser(),f'/statistics?season={season}')
form=dict(resultType='normal',home=2,away=1,summary='CI official report')
result(ref,rt,'submit',**form)
expect(f"SELECT CONCAT(status,':',COALESCE(CONVERT(varchar(10),home_score),'NULL')) FROM dbo.matches WHERE match_id={match}",'live:NULL')
result(ref,rt,'approve',expected=403)
result(ref,rt,'card',player=player,minute=25,cardType='red',expected=400)
result(admin,at,'return',reviewNote='Review needed')
result(ref,rt,'submit',**form)
result(admin,at,'approve')
expect(f"SELECT CONCAT(m.status,':',m.home_score,':',m.away_score,':',r.review_state,':',r.is_locked) FROM dbo.matches m JOIN dbo.match_reports r ON r.match_id=m.match_id WHERE m.match_id={match}",'finished:2:1:approved:1')
assert 'CI Home '+tag in req(browser(),f'/standings?season={season}')
stats=req(browser(),f'/statistics?season={season}')
assert 'CI Starter' in stats and 'CI Assist '+tag in stats
assert 'CI Opponent '+tag not in stats
goal(ref,rt,expected=400,type='goal',minute=24,player=player)
print('PASS MOD-06-01/03: record goals and assists, reject invalid events, own goal, undo, approved leaderboard')
assert 'CI official report' not in req(coach,detail)
result(admin,at,'reopen',reviewNote='CI controlled correction')
result(ref,rt,'submit',**form)
result(admin,at,'approve')
# Discipline, deposits, fines, appeal, duplicate protection and suspension enforcement.
discipline(admin,at,'deposit',team=home,amount=1000,note='CI deposit')
discipline(admin,at,'sanction',team=home,player=player,match=match,violation='CI violation',ban=1,fine=200)
discipline(admin,at,'sanction',team=home,player=player,match=match,violation='duplicate',ban=1,fine=200,expected=400)
case_id=sql(f"SELECT case_id FROM dbo.disciplinary_cases WHERE season_id={season} AND player_id={player}")
discipline(admin,at,'refund',team=home,amount=900,note='Excess refund',expected=400)
discipline(admin,at,'refund',team=home,amount=300,note='CI refund')
expect(f"SELECT CONVERT(int,SUM(CASE WHEN transaction_type='deposit' THEN amount ELSE -amount END)) FROM dbo.team_finances WHERE team_id={home}",500)
discipline(coach,ct,'appeal',team=home,match=match,caseId=case_id,content='CI appeal')
discipline(coach,ct,'appeal',team=home,match=match,caseId=case_id,content='duplicate',expected=400)
appeal_id=sql(f"SELECT appeal_id FROM dbo.appeals WHERE team_id={home} AND match_id={match}")
discipline(coach,ct,'decideAppeal',appealId=appeal_id,decision='rejected',decisionText='CI denial',expected=403)
discipline(admin,at,'decideAppeal',appealId=appeal_id,decision='rejected',decisionText='CI decision')
expect(f"SELECT status FROM dbo.appeals WHERE appeal_id={appeal_id}",'rejected')
result(admin,at,'reopen',reviewNote='Blocked by discipline',expected=400)
result(admin,at,'start',mid=nxt,expected=400)
# Fixture maintenance only: correct lineup and record the next official result through HTTP.
sql(f"DELETE dbo.match_lineups WHERE match_id={nxt} AND player_id={player}")
result(admin,at,'start',mid=nxt)
result(admin,at,'submit',mid=nxt,resultType='normal',home=1,away=1,summary='CI second match')
result(admin,at,'approve',mid=nxt,expected=400)
# Give the assigned referee the submission role, return and approve via distinct actors.
sql(f"INSERT dbo.match_officials(match_id,user_id,official_role) SELECT {nxt},user_id,'referee' FROM dbo.users WHERE username='{ref_name}'")
result(admin,at,'return',mid=nxt,reviewNote='Separate reviewers')
result(ref,rt,'submit',mid=nxt,resultType='normal',home=1,away=1,summary='CI second match')
result(admin,at,'approve',mid=nxt)
discipline(admin,at,'serve',caseId=case_id,match=nxt)
expect(f"SELECT served_matches FROM dbo.disciplinary_cases WHERE case_id={case_id}",1)
discipline(admin,at,'serve',caseId=case_id,match=nxt,expected=400)
assert int(sql(f"SELECT COUNT(*) FROM dbo.audit_logs WHERE action LIKE 'RESULT_%' AND entity_id={match}")) >= 10
print('PASS results write integration: scoped roles, review, official scores, cards, substitution, undo, sanctions, funds, appeal, suspension and audit')


# Extended QA: only the disposable SQL Server from the existing CI job.
# No new credentials, no production database, no application changes.
def new_season(label,fmt,closed=0):
    return tuple(map(int,sql(f"""
SET ANSI_NULLS ON; SET ANSI_PADDING ON; SET ANSI_WARNINGS ON; SET ARITHABORT ON;
SET CONCAT_NULL_YIELDS_NULL ON; SET QUOTED_IDENTIFIER ON; SET NUMERIC_ROUNDABORT OFF;
INSERT dbo.competitions(name,organizer) VALUES('QA {label} {tag}','QA');
DECLARE @comp bigint=SCOPE_IDENTITY();
INSERT dbo.seasons(competition_id,name,start_date,end_date,format,players_per_side,status,registration_closed,is_published)
VALUES(@comp,'QA {label} {tag}','2027-02-01','2027-02-28','{fmt}',3,'scheduled',{closed},1);
SELECT CONCAT(@comp,',',SCOPE_IDENTITY());
""").split(',')))
def grant(user,comp,sid,role):
    req(admin,'/manage/system',dict(csrf=at,action='grant',userId=user,competitionId=comp,seasonId=sid,role=role),303)
def fixture(sid,route,action,expected=302,**data):
    payload=list(dict(csrf=at,seasonId=sid,action=action).items())
    for key,value in data.items():
        if isinstance(value,list): payload.extend((key,v) for v in value)
        else: payload.append((key,value))
    return req(admin,'/manage/fixtures/'+route,payload,expected)
def teamwrite(sid,action,b=admin,t=at,expected=302,**data):
    return req(b,'/manage/teams',dict(csrf=t,seasonId=sid,action=action,**data),expected)
def playerwrite(tid,action,b=admin,t=at,expected=302,**data):
    return req(b,'/manage/teams/players',dict(csrf=t,teamId=tid,action=action,**data),expected)
# MOD-02/03: actual team/player/document/lineup writes using the shared login.
tc,ts=new_season('roster','roundrobin')
coach_id=int(sql(f"SELECT user_id FROM dbo.users WHERE username='{coach_name}'"))
ref_id=int(sql(f"SELECT user_id FROM dbo.users WHERE username='{ref_name}'"))
grant(coach_id,tc,ts,'coach')
grant(ref_id,tc,ts,'referee')
req(admin,f'/manage/teams?season={ts}')
req(browser(),f'/manage/teams?season={ts}',expected=403)
teamwrite(ts,'register',b=coach,t=ct,name='QA Home '+tag,shortName='QAH')
teamwrite(ts,'register',name='QA Away '+tag,shortName='QAA')
th=int(sql(f"SELECT team_id FROM dbo.teams WHERE season_id={ts} AND short_name='QAH'"))
ta=int(sql(f"SELECT team_id FROM dbo.teams WHERE season_id={ts} AND short_name='QAA'"))
expect(f"SELECT status FROM dbo.teams WHERE team_id={th}",'pending')
teamwrite(ts,'review',teamId=th,status='pending',reviewNote='QA revise')
teamwrite(ts,'review',teamId=th,status='approved')
teamwrite(ts,'review',teamId=ta,status='approved')
teamwrite(ts,'update_profile',b=coach,t=ct,teamId=th,shortName='QAH',city='QA City',homeColor='Red',awayColor='Blue',coachName='QA coach')
expect(f"SELECT home_color FROM dbo.teams WHERE team_id={th}",'Red')
assert 'QA Home '+tag in req(coach,f'/manage/teams?season={ts}')
assert 'QA Away '+tag not in req(coach,f'/manage/teams?season={ts}')
req(coach,f'/manage/teams/players?teamId={ta}',expected=403)
teamwrite(ts,'close_registration',expected=409)
rosters={}
for tid in (th,ta):
    roster=[]
    for i,pos in enumerate(('GK','DF','FW'),1):
        pname=f'QA Player {tid}-{i}'
        playerwrite(tid,'register_player',fullName=pname,position=pos,jerseyNumber=i)
        pid=int(sql(f"SELECT player_id FROM dbo.players WHERE team_id={tid} AND jersey_number={i}"))
        roster.append(pid)
        expect(f"SELECT CAST(eligible AS int) FROM dbo.players WHERE player_id={pid}",0)
        for dtype in ('identity','medical','insurance'):
            playerwrite(tid,'submit_document',playerId=pid,docType=dtype,privateFileKey=f'qa/{tag}/{pid}/{dtype}')
            doc=int(sql(f"SELECT MAX(document_id) FROM dbo.player_documents WHERE player_id={pid} AND doc_type='{dtype}'"))
            playerwrite(tid,'verify_document',documentId=doc,verifyStatus='approved')
        expect(f"SELECT CAST(eligible AS int) FROM dbo.players WHERE player_id={pid}",1)
    rosters[tid]=roster
    playerwrite(tid,'assign_jersey',expected=400,playerId=roster[0],jerseyNumber=2)
    playerwrite(tid,'assign_jersey',playerId=roster[0],jerseyNumber=9)
    expect(f"SELECT jersey_number FROM dbo.players WHERE player_id={roster[0]}",9)
    req(admin,f'/manage/teams/players?teamId={tid}')
teamwrite(ts,'close_registration')
expect(f"SELECT CAST(registration_closed AS int) FROM dbo.seasons WHERE season_id={ts}",1)
fixture(ts,'roundrobin','save_schedule')
expect(f"SELECT COUNT(*) FROM dbo.matches WHERE season_id={ts}",1)
tm=int(sql(f"SELECT match_id FROM dbo.matches WHERE season_id={ts}"))
fixture(ts,'officials','assign',matchId=tm,userId=ref_id,officialRole='referee')
expect(f"SELECT COUNT(*) FROM dbo.match_officials WHERE match_id={tm} AND user_id={ref_id} AND status='assigned'",1)
for tid in (th,ta):
    roster=rosters[tid]
    b,t=(coach,ct) if tid==th else (admin,at)
    req(b,f'/manage/teams/lineups?matchId={tm}&teamId={tid}')
    fields=list(dict(csrf=t,action='submit_lineup',matchId=tm,teamId=tid,captainPlayerId=roster[0]).items())
    for pid in roster: fields.extend([('playerId',pid),('selectionType','starter')])
    req(b,'/manage/teams/lineups',fields,302)
    expect(f"SELECT COUNT(*) FROM dbo.match_lineups WHERE match_id={tm} AND team_id={tid}",3)
    req(ref,'/manage/teams/lineups',dict(csrf=rt,action='approve_lineup',matchId=tm,teamId=tid),302)
    expect(f"SELECT COUNT(*) FROM dbo.match_lineups WHERE match_id={tm} AND team_id={tid} AND approved_at IS NOT NULL",3)
assert 'QA Home '+tag in req(browser(),f'/teams/detail?id={th}')
print('PASS MOD-02-01..04 and MOD-03-01..04: HTTP team review, profile, documents, jerseys, closure and lineup')
# MOD-01-05 venue hours, MOD-04-05 scheduling and conflict, MOD-04-06 official assignment.
venue_name='QA Venue '+tag
req(admin,'/manage/competitions',dict(csrf=at,action='venue_create',name=venue_name,open='06:00',close='22:00',active='1'),303)
vid=int(sql(f"SELECT venue_id FROM dbo.venues WHERE name='{venue_name}'"))
expect(f"SELECT JSON_VALUE(open_hours,'$.daily.start') FROM dbo.venues WHERE venue_id={vid}",'06:00')
fixture(ts,'schedule','save_schedule',matchId=tm,venueId=vid,scheduledAt='2027-02-02T10:00',status='upcoming')
expect(f"SELECT venue_id FROM dbo.matches WHERE match_id={tm}",vid)
fixture(ts,'schedule','postpone',matchId=tm)
expect(f"SELECT CASE WHEN scheduled_at IS NULL AND venue_id IS NULL THEN 1 ELSE 0 END FROM dbo.matches WHERE match_id={tm}",1)
# Independent group and knockout seasons, so actual writes can be tested without disturbing prior results.
def seed_teams(sid,label):
    sql(f"""
SET ANSI_NULLS ON; SET ANSI_PADDING ON; SET ANSI_WARNINGS ON; SET ARITHABORT ON;
SET CONCAT_NULL_YIELDS_NULL ON; SET QUOTED_IDENTIFIER ON; SET NUMERIC_ROUNDABORT OFF;
INSERT dbo.teams(season_id,name,status)
VALUES({sid},'QA {label} A {tag}','approved'),({sid},'QA {label} B {tag}','approved'),
({sid},'QA {label} C {tag}','approved'),({sid},'QA {label} D {tag}','approved');
""")
gc,gs=new_season('groups','groups',1)
seed_teams(gs,'group')
for code,order in (('A',1),('B',2)):
    fixture(gs,'groups','create',code=code,name='QA Group '+code,sortOrder=order)
expect(f"SELECT COUNT(*) FROM dbo.[groups] WHERE season_id={gs}",2)
fixture(gs,'draw','auto_draw',potCount=2)
expect(f"SELECT COUNT(*) FROM dbo.teams WHERE season_id={gs} AND group_id IS NOT NULL",4)
gids=list(map(int,sql(f"SELECT group_id FROM dbo.[groups] WHERE season_id={gs} ORDER BY group_id").splitlines()))
for gid in gids:
    expect(f"SELECT COUNT(*) FROM dbo.teams WHERE season_id={gs} AND group_id={gid}",2)
    fixture(gs,'roundrobin','save_schedule',groupId=gid)
expect(f"SELECT COUNT(*) FROM dbo.matches WHERE season_id={gs} AND stage='group'",2)
gm=list(map(int,sql(f"SELECT match_id FROM dbo.matches WHERE season_id={gs} ORDER BY match_id").splitlines()))
fixture(gs,'schedule','save_schedule',matchId=gm[0],venueId=vid,scheduledAt='2027-02-04T10:00',status='upcoming')
fixture(gs,'schedule','save_schedule',matchId=gm[1],venueId=vid,scheduledAt='2027-02-04T10:00',status='upcoming')
expect(f"SELECT COUNT(*) FROM dbo.matches WHERE season_id={gs} AND venue_id={vid} AND scheduled_at IS NOT NULL",1)
kc,ks=new_season('knockout','knockout',1)
seed_teams(ks,'knockout')
kteam=list(map(int,sql(f"SELECT team_id FROM dbo.teams WHERE season_id={ks} ORDER BY team_id").splitlines()))
fixture(ks,'knockout','save_bracket',bracketSize=4,teamId=kteam)
expect(f"SELECT COUNT(*) FROM dbo.matches WHERE season_id={ks}",3)
expect(f"SELECT COUNT(*) FROM dbo.matches WHERE season_id={ks} AND next_match_id IS NOT NULL",2)
print('PASS MOD-04-01..06: group creation, seeded draw, round robin, knockout, schedule conflict, postpone and officials')
# MOD-01-04 and MOD-08-03: announcement and CSV roundtrip, use test-only data.
title='QA Announcement '+tag
req(admin,'/manage/competitions',dict(csrf=at,action='announcement_create',seasonId=ts,title=title,content='QA notice'),303)
nid=int(sql(f"SELECT news_id FROM dbo.news WHERE season_id={ts} AND title='{title}'"))
req(admin,'/manage/competitions',dict(csrf=at,action='announcement_status',newsId=nid,status='published'),303)
expect(f"SELECT status FROM dbo.news WHERE news_id={nid}",'published')
import csv, io
csv_template=req(admin,'/manage/export?type=competitions&template=1')
header=next(csv.reader(io.StringIO(csv_template.lstrip('\ufeff'))))
buf=io.StringIO()
writer=csv.writer(buf)
writer.writerow(header)
csv_name='QA CSV '+tag
writer.writerow([csv_name,'QA','Disposable import'])
boundary='qa'+secrets.token_hex(16)
parts=[]
for key,value in [('csrf',at),('type','competitions')]:
    parts.append(f'--{boundary}\r\nContent-Disposition: form-data; name="{key}"\r\n\r\n{value}\r\n')
parts.append(f'--{boundary}\r\nContent-Disposition: form-data; name="file"; filename="qa.csv"\r\nContent-Type: text/csv\r\n\r\n{buf.getvalue()}\r\n--{boundary}--\r\n')
q=urllib.request.Request(base+'/manage/data',data=''.join(parts).encode('utf-8'),headers={'Content-Type':'multipart/form-data; boundary='+boundary})
try: response=admin.open(q,timeout=30)
except urllib.error.HTTPError as e: response=e
with response:
    assert response.code==303,('CSV import',response.code,response.read(300))
expect(f"SELECT COUNT(*) FROM dbo.competitions WHERE name='{csv_name}'",1)
assert csv_name in req(admin,'/manage/export?type=competitions')
req(coach,'/manage/export?type=competitions',expected=403)
assert 'ROLE_GRANTED' in req(admin,'/manage/system?tab=audit')
print('PASS additional administration: venue hours, role grant, announcement, CSV import/export and audit')
