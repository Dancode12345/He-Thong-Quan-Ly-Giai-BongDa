package vn.goalazo.dao.home;

import vn.goalazo.dao.ReadDao;
import java.sql.SQLException;
import java.util.*;

public final class HomeDao {
    private final ReadDao read = new ReadDao();
    public List<List<String>> featured(long season) throws SQLException {
        return read.select("""
            SELECT TOP (60) h.name,COALESCE(h.short_name,''),a.name,COALESCE(a.short_name,''),
                CASE WHEN m.home_score IS NULL OR m.away_score IS NULL THEN N'vs' ELSE CONCAT(m.home_score,' - ',m.away_score) END,
                CASE m.status WHEN 'live' THEN N'Đang diễn ra' WHEN 'finished' THEN N'Đã kết thúc' ELSE N'Lịch thi đấu' END,
                CONVERT(nvarchar(10),m.scheduled_at,103)+N' '+LEFT(CONVERT(nvarchar(8),m.scheduled_at,108),5),
                COALESCE(v.name,N'Chưa công bố sân'),m.status,CAST(m.home_score AS nvarchar(20)),CAST(m.away_score AS nvarchar(20))
            FROM dbo.matches m JOIN dbo.teams h ON h.team_id=m.home_team_id AND h.status='approved'
            JOIN dbo.teams a ON a.team_id=m.away_team_id AND a.status='approved'
            LEFT JOIN dbo.venues v ON v.venue_id=m.venue_id
            WHERE m.season_id=? AND m.status IN ('live','upcoming','finished')
            ORDER BY CASE WHEN m.status='live' THEN 0 WHEN m.status='upcoming' AND m.scheduled_at>=CURRENT_TIMESTAMP THEN 1
                          WHEN m.status='finished' THEN 2 ELSE 3 END,
                     CASE WHEN m.status='upcoming' THEN m.scheduled_at END ASC,
                     m.scheduled_at DESC,m.match_id DESC
            """,season);
    }
    public List<List<String>> summary(long season) throws SQLException {
        return read.select("""
            WITH selected AS (SELECT season_id FROM dbo.seasons WHERE season_id=?)
            SELECT
              (SELECT COUNT_BIG(*) FROM dbo.teams t JOIN selected s ON t.season_id=s.season_id WHERE t.status='approved'),
              COUNT_BIG(m.match_id),
              COUNT_BIG(CASE WHEN m.status='finished' THEN 1 END),
              COALESCE(SUM(CASE WHEN m.status='finished' THEN CONVERT(bigint,m.home_score)+m.away_score ELSE CONVERT(bigint,0) END),0)
            FROM selected s LEFT JOIN dbo.matches m ON m.season_id=s.season_id AND m.status<>'cancelled'
            LEFT JOIN dbo.teams h ON h.team_id=m.home_team_id
            LEFT JOIN dbo.teams a ON a.team_id=m.away_team_id
            WHERE (h.team_id IS NULL OR h.status='approved') AND (a.team_id IS NULL OR a.status='approved')
            """,season);
    }
    public List<List<String>> clubs(long season) throws SQLException {
        return read.select("""
            SELECT t.name,t.short_name,COALESCE(g.name,N'Không phân bảng') FROM dbo.teams t
            LEFT JOIN dbo.[groups] g ON g.group_id=t.group_id
            WHERE t.season_id=? AND t.status='approved' ORDER BY g.sort_order,t.name
            """,season);
    }
    public List<List<String>> seasonInfo(long season) throws SQLException {
        return read.select("""
            SELECT c.name,s.name,c.organizer,CASE s.format WHEN 'groups' THEN N'Vòng bảng + loại trực tiếp' WHEN 'knockout' THEN N'Loại trực tiếp' WHEN 'double_roundrobin' THEN N'Vòng tròn lượt đi – lượt về' ELSE N'Vòng tròn một lượt' END,
            CASE s.status WHEN 'ongoing' THEN N'Đang diễn ra' WHEN 'finished' THEN N'Đã kết thúc' ELSE N'Sắp diễn ra' END,
            CONVERT(nvarchar(10),s.start_date,103),CONVERT(nvarchar(10),s.end_date,103)
            FROM dbo.seasons s JOIN dbo.competitions c ON s.competition_id=c.competition_id WHERE s.season_id=?
            """,season);
    }
    public List<List<String>> news(long season) throws SQLException {
        return read.select("""
            SELECT TOP (3) title,CASE category WHEN 'announcement' THEN N'Thông báo' ELSE N'Tin tức' END,
                CONVERT(nvarchar(10),published_at,103),LEFT(content,240)
            FROM dbo.news WHERE season_id=? AND status='published' AND published_at<=CAST(CONVERT(char(19),SYSDATETIME(),126) AS datetime2(0))
            ORDER BY published_at DESC,news_id DESC
            """,season);
    }
    /** Preliminary group/round-robin standings. Official tiebreak policy belongs to MOD-05. */
    public Map<String,List<List<String>>> standings(long season) throws SQLException {
        List<List<String>> rows=read.select("""
            WITH score AS (
                SELECT home_team_id AS team_id,home_score AS gf,away_score AS ga FROM dbo.matches m
                JOIN dbo.teams h ON h.team_id=m.home_team_id AND h.status='approved'
                JOIN dbo.teams a ON a.team_id=m.away_team_id AND a.status='approved'
                WHERE m.status='finished' AND m.stage IN ('group','roundrobin')
                UNION ALL
                SELECT away_team_id,away_score,home_score FROM dbo.matches m
                JOIN dbo.teams h ON h.team_id=m.home_team_id AND h.status='approved'
                JOIN dbo.teams a ON a.team_id=m.away_team_id AND a.status='approved'
                WHERE m.status='finished' AND m.stage IN ('group','roundrobin')
            )
            SELECT COALESCE(g.name,N'Vòng tròn'),t.name,COALESCE(t.short_name,''),
                COUNT(x.team_id),SUM(CASE WHEN x.gf>x.ga THEN 1 ELSE 0 END),
                SUM(CASE WHEN x.gf=x.ga THEN 1 ELSE 0 END),SUM(CASE WHEN x.gf<x.ga THEN 1 ELSE 0 END),
                COALESCE(SUM(x.gf-x.ga),0),
                COALESCE(SUM(CASE WHEN x.team_id IS NULL THEN 0 WHEN x.gf>x.ga THEN s.points_win
                                  WHEN x.gf=x.ga THEN s.points_draw ELSE s.points_loss END),0) AS pts
            FROM dbo.teams t JOIN dbo.seasons s ON s.season_id=t.season_id
            LEFT JOIN dbo.[groups] g ON g.group_id=t.group_id
            LEFT JOIN score x ON x.team_id=t.team_id
            WHERE t.season_id=? AND t.status='approved'
            GROUP BY g.name,g.sort_order,t.name,t.short_name,t.team_id
            ORDER BY g.sort_order,g.name,pts DESC,COALESCE(SUM(x.gf-x.ga),0) DESC,COALESCE(SUM(x.gf),0) DESC,t.name,t.team_id
            """,season);
        Map<String,List<List<String>>> groups=new LinkedHashMap<>();
        for (List<String> row:rows) groups.computeIfAbsent(row.get(0),key->new ArrayList<>()).add(row);
        return groups;
    }
}
