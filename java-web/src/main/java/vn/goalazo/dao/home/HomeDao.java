package vn.goalazo.dao.home;

import vn.goalazo.dao.ReadDao;
import java.sql.SQLException;
import java.util.*;

public final class HomeDao {
    private final ReadDao read = new ReadDao();
    public List<List<String>> featured(long season) throws SQLException {
        return read.select("""
            SELECT TOP (1) h.name,COALESCE(h.short_name,''),a.name,COALESCE(a.short_name,''),
                CASE WHEN m.home_score IS NULL OR m.away_score IS NULL THEN N'vs' ELSE CONCAT(m.home_score,' - ',m.away_score) END,
                CASE m.status WHEN 'live' THEN N'Đang diễn ra' WHEN 'finished' THEN N'Đã kết thúc' ELSE N'Lịch thi đấu' END,
                CONVERT(nvarchar(10),m.scheduled_at,103)+N' '+LEFT(CONVERT(nvarchar(8),m.scheduled_at,108),5),
                COALESCE(v.name,N'Chưa công bố sân')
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
    public List<List<String>> news(long season) throws SQLException {
        return read.select("""
            SELECT TOP (3) title,CASE category WHEN 'announcement' THEN N'Thông báo' ELSE N'Tin tức' END,
                CONVERT(nvarchar(10),published_at,103),LEFT(content,240)
            FROM dbo.news WHERE season_id=? AND status='published' AND published_at<=CURRENT_TIMESTAMP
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
