USE khanh_hoa_football_mvc;
SELECT COUNT(*) AS schema_tables
FROM information_schema.tables
WHERE table_schema=DATABASE() AND table_type='BASE TABLE' AND table_name IN (
'competitions','seasons','venues','users','user_roles','groups','teams','players','player_documents',
'matches','match_lineups','match_officials','match_events','match_reports','disciplinary_cases','appeals',
'team_finances','news','regulations','audit_logs','import_jobs');
SELECT c.name AS competition,s.season_id,s.name AS season,
(SELECT COUNT(*) FROM teams t WHERE t.season_id=s.season_id) AS teams,
(SELECT COUNT(*) FROM matches m WHERE m.season_id=s.season_id) AS matches
FROM seasons s JOIN competitions c ON c.competition_id=s.competition_id;
SELECT t.team_id,t.name,t.short_name,g.code AS group_code,t.status
FROM teams t LEFT JOIN `groups` g ON g.group_id=t.group_id
ORDER BY t.season_id,g.sort_order,t.name;
SELECT m.match_id,h.name AS home_team,m.home_score,m.away_score,a.name AS away_team,m.status
FROM matches m LEFT JOIN teams h ON h.team_id=m.home_team_id LEFT JOIN teams a ON a.team_id=m.away_team_id;
