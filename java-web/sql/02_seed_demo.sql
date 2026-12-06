-- Optional demo records; run after 01_schema.sql. Does not overwrite existing rows.
USE khanh_hoa_football_mvc;
SET NAMES utf8mb4;
START TRANSACTION;
INSERT INTO competitions(name,organizer,description)
SELECT 'Giải bóng đá tỉnh Khánh Hòa','Ban tổ chức giải bóng đá tỉnh Khánh Hòa','Dữ liệu minh họa dùng để phát triển'
WHERE NOT EXISTS (SELECT 1 FROM competitions WHERE name='Giải bóng đá tỉnh Khánh Hòa' AND organizer='Ban tổ chức giải bóng đá tỉnh Khánh Hòa');
SET @competition_id=(SELECT competition_id FROM competitions WHERE name='Giải bóng đá tỉnh Khánh Hòa' AND organizer='Ban tổ chức giải bóng đá tỉnh Khánh Hòa');
INSERT INTO seasons(competition_id,name,start_date,end_date,format,players_per_side,status,tiebreak_rules)
SELECT @competition_id,'Mùa giải demo 2026','2026-07-12','2026-07-26','groups',11,'ongoing',JSON_ARRAY('points','goal_difference','goals_for')
WHERE NOT EXISTS (SELECT 1 FROM seasons WHERE competition_id=@competition_id AND name='Mùa giải demo 2026');
SET @season_id=(SELECT season_id FROM seasons WHERE competition_id=@competition_id AND name='Mùa giải demo 2026');
INSERT INTO `groups`(season_id,code,name,sort_order)
SELECT @season_id,'A','Bảng A',1 WHERE NOT EXISTS (SELECT 1 FROM `groups` WHERE season_id=@season_id AND code='A');
INSERT INTO `groups`(season_id,code,name,sort_order)
SELECT @season_id,'B','Bảng B',2 WHERE NOT EXISTS (SELECT 1 FROM `groups` WHERE season_id=@season_id AND code='B');
INSERT INTO teams(season_id,group_id,name,short_name,home_color,status)
SELECT @season_id,g.group_id,d.name,d.code,d.color,'approved'
FROM (
 SELECT 'FC Phố Biển Nha Trang' name,'PBNT' code,'A' grp,'#17A964' color UNION ALL
 SELECT 'FC Công An Tỉnh','CAT','A','#22D3EE' UNION ALL
 SELECT 'FC Cam Ranh United','CRU','A','#C7F92F' UNION ALL
 SELECT 'FC Ninh Hòa FC','NHF','A','#A855F7' UNION ALL
 SELECT 'FC Diên Khánh','DK','A','#EC4899' UNION ALL
 SELECT 'FC Vạn Ninh','VN','B','#10B981' UNION ALL
 SELECT 'FC Trường Sa','TS','B','#F59E0B' UNION ALL
 SELECT 'FC Sinh Viên Khánh Hòa','SVKH','B','#2563EB' UNION ALL
 SELECT 'FC Khách sạn Yasaka','KSY','B','#DC2626' UNION ALL
 SELECT 'FC Xây Dựng Số 1','XDS1','B','#7C3AED'
) d JOIN `groups` g ON g.season_id=@season_id AND g.code=d.grp
WHERE NOT EXISTS (SELECT 1 FROM teams t WHERE t.season_id=@season_id AND t.name=d.name);
SET @home=(SELECT team_id FROM teams WHERE season_id=@season_id AND name='FC Phố Biển Nha Trang');
SET @away=(SELECT team_id FROM teams WHERE season_id=@season_id AND name='FC Công An Tỉnh');
INSERT INTO matches(season_id,group_id,home_team_id,away_team_id,stage,round_number,scheduled_at,status,home_score,away_score)
SELECT @season_id,g.group_id,@home,@away,'group',1,'2026-07-12 14:00:00','finished',2,1
FROM `groups` g WHERE g.season_id=@season_id AND g.code='A'
AND NOT EXISTS (SELECT 1 FROM matches WHERE season_id=@season_id AND home_team_id=@home AND away_team_id=@away AND stage='group' AND round_number=1);
INSERT INTO news(season_id,title,slug,category,content,status,published_at)
SELECT @season_id,'Khai mạc giải bóng đá Khánh Hòa (demo)','khai-mac-khanh-hoa-demo','news','Dữ liệu minh họa, không phải kết quả chính thức.','published','2026-07-01 08:00:00'
WHERE NOT EXISTS (SELECT 1 FROM news WHERE slug='khai-mac-khanh-hoa-demo');
INSERT INTO regulations(season_id,title,content,version,status)
SELECT @season_id,'Thể thức thi đấu (demo)','Hai bảng A và B, tính điểm thắng 3, hòa 1, thua 0. Điều lệ chính thức do BTC phê duyệt.',1,'published'
WHERE NOT EXISTS (SELECT 1 FROM regulations WHERE season_id=@season_id AND title='Thể thức thi đấu (demo)' AND version=1);
COMMIT;
