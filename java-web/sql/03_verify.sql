-- Select the football database before running.
SELECT COUNT(*) AS schema_tables
FROM information_schema.tables
WHERE TABLE_SCHEMA='dbo' AND TABLE_CATALOG=DB_NAME() AND table_type='BASE TABLE' AND table_name IN (
'competitions','seasons','venues','users','user_roles','groups','teams','players','player_documents',
'matches','match_lineups','match_officials','match_events','match_reports','disciplinary_cases','appeals',
'team_finances','news','regulations','audit_logs','import_jobs','result_ban_served','result_event_state');
SELECT COL_LENGTH(N'dbo.match_reports',N'review_state') AS review_state_bytes,
       OBJECT_ID(N'dbo.result_ban_served',N'U') AS result_ban_served_id,
       OBJECT_ID(N'dbo.result_event_state',N'U') AS result_event_state_id;
SELECT c.name AS competition,s.season_id,s.name AS season,
(SELECT COUNT(*) FROM dbo.[teams] t WHERE t.season_id=s.season_id) AS teams,
(SELECT COUNT(*) FROM dbo.[matches] m WHERE m.season_id=s.season_id) AS matches
FROM dbo.[seasons] s JOIN dbo.[competitions] c ON c.competition_id=s.competition_id;
SELECT t.team_id,t.name,t.short_name,g.code AS group_code,t.status
FROM dbo.[teams] t LEFT JOIN dbo.[groups] g ON g.group_id=t.group_id
ORDER BY t.season_id,g.sort_order,t.name;
SELECT m.match_id,h.name AS home_team,m.home_score,m.away_score,a.name AS away_team,m.status
FROM dbo.[matches] m LEFT JOIN dbo.[teams] h ON h.team_id=m.home_team_id LEFT JOIN dbo.[teams] a ON a.team_id=m.away_team_id;
