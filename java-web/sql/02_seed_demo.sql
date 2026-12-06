-- Optional demo records; run after 01_schema.sql. Does not overwrite existing rows.
IF DB_NAME() <> N'QL_GIAIBONGDA_KHANHHOA'
    THROW 50000, N'Select QL_GIAIBONGDA_KHANHHOA first.', 1;
SET ANSI_NULLS ON;
SET ANSI_PADDING ON;
SET ANSI_WARNINGS ON;
SET ARITHABORT ON;
SET CONCAT_NULL_YIELDS_NULL ON;
SET QUOTED_IDENTIFIER ON;
SET NUMERIC_ROUNDABORT OFF;
SET XACT_ABORT ON;
BEGIN TRY
BEGIN TRANSACTION;
DECLARE @competition_id BIGINT, @season_id BIGINT, @home BIGINT, @away BIGINT;
INSERT INTO dbo.[competitions](name,organizer,description)
SELECT N'Giải bóng đá tỉnh Khánh Hòa',N'Ban tổ chức giải bóng đá tỉnh Khánh Hòa',N'Dữ liệu minh họa dùng để phát triển'
WHERE NOT EXISTS (SELECT 1 FROM dbo.[competitions] WHERE name=N'Giải bóng đá tỉnh Khánh Hòa' AND organizer=N'Ban tổ chức giải bóng đá tỉnh Khánh Hòa');
SET @competition_id=(SELECT competition_id FROM dbo.[competitions] WHERE name=N'Giải bóng đá tỉnh Khánh Hòa' AND organizer=N'Ban tổ chức giải bóng đá tỉnh Khánh Hòa');
INSERT INTO dbo.[seasons](competition_id,name,start_date,end_date,format,players_per_side,status,tiebreak_rules)
SELECT @competition_id,N'Mùa giải demo 2026',N'2026-07-12',N'2026-07-26',N'groups',11,N'ongoing',N'["points","goal_difference","goals_for"]'
WHERE NOT EXISTS (SELECT 1 FROM dbo.[seasons] WHERE competition_id=@competition_id AND name=N'Mùa giải demo 2026');
SET @season_id=(SELECT season_id FROM dbo.[seasons] WHERE competition_id=@competition_id AND name=N'Mùa giải demo 2026');
INSERT INTO dbo.[groups](season_id,code,name,sort_order)
SELECT @season_id,N'A',N'Bảng A',1 WHERE NOT EXISTS (SELECT 1 FROM dbo.[groups] WHERE season_id=@season_id AND code=N'A');
INSERT INTO dbo.[groups](season_id,code,name,sort_order)
SELECT @season_id,N'B',N'Bảng B',2 WHERE NOT EXISTS (SELECT 1 FROM dbo.[groups] WHERE season_id=@season_id AND code=N'B');
INSERT INTO dbo.[teams](season_id,group_id,name,short_name,home_color,status)
SELECT @season_id,g.group_id,d.name,d.code,d.color,N'approved'
FROM (
 SELECT N'FC Phố Biển Nha Trang' name,N'PBNT' code,N'A' grp,N'#17A964' color UNION ALL
 SELECT N'FC Công An Tỉnh',N'CAT',N'A',N'#22D3EE' UNION ALL
 SELECT N'FC Cam Ranh United',N'CRU',N'A',N'#C7F92F' UNION ALL
 SELECT N'FC Ninh Hòa FC',N'NHF',N'A',N'#A855F7' UNION ALL
 SELECT N'FC Diên Khánh',N'DK',N'A',N'#EC4899' UNION ALL
 SELECT N'FC Vạn Ninh',N'VN',N'B',N'#10B981' UNION ALL
 SELECT N'FC Trường Sa',N'TS',N'B',N'#F59E0B' UNION ALL
 SELECT N'FC Sinh Viên Khánh Hòa',N'SVKH',N'B',N'#2563EB' UNION ALL
 SELECT N'FC Khách sạn Yasaka',N'KSY',N'B',N'#DC2626' UNION ALL
 SELECT N'FC Xây Dựng Số 1',N'XDS1',N'B',N'#7C3AED'
) d JOIN dbo.[groups] g ON g.season_id=@season_id AND g.code=d.grp
WHERE NOT EXISTS (SELECT 1 FROM dbo.[teams] t WHERE t.season_id=@season_id AND t.name=d.name);
SET @home=(SELECT team_id FROM dbo.[teams] WHERE season_id=@season_id AND name=N'FC Phố Biển Nha Trang');
SET @away=(SELECT team_id FROM dbo.[teams] WHERE season_id=@season_id AND name=N'FC Công An Tỉnh');
INSERT INTO dbo.[matches](season_id,group_id,home_team_id,away_team_id,stage,round_number,scheduled_at,status,home_score,away_score)
SELECT @season_id,g.group_id,@home,@away,N'group',1,N'2026-07-12T14:00:00',N'finished',2,1
FROM dbo.[groups] g WHERE g.season_id=@season_id AND g.code=N'A'
AND NOT EXISTS (SELECT 1 FROM dbo.[matches] WHERE season_id=@season_id AND home_team_id=@home AND away_team_id=@away AND stage=N'group' AND round_number=1);
INSERT INTO dbo.[news](season_id,title,slug,category,content,status,published_at)
SELECT @season_id,N'Khai mạc giải bóng đá Khánh Hòa (demo)',N'khai-mac-khanh-hoa-demo',N'news',N'Dữ liệu minh họa, không phải kết quả chính thức.',N'published',N'2026-07-01T08:00:00'
WHERE NOT EXISTS (SELECT 1 FROM dbo.[news] WHERE slug=N'khai-mac-khanh-hoa-demo');
INSERT INTO dbo.[regulations](season_id,title,content,version,status)
SELECT @season_id,N'Thể thức thi đấu (demo)',N'Hai bảng A và B, tính điểm thắng 3, hòa 1, thua 0. Điều lệ chính thức do BTC phê duyệt.',1,N'published'
WHERE NOT EXISTS (SELECT 1 FROM dbo.[regulations] WHERE season_id=@season_id AND title=N'Thể thức thi đấu (demo)' AND version=1);
COMMIT TRANSACTION;
END TRY
BEGIN CATCH
    IF @@TRANCOUNT > 0 ROLLBACK TRANSACTION;
    THROW;
END CATCH;
GO
