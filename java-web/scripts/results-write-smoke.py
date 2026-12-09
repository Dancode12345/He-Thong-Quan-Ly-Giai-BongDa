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
