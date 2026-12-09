package vn.goalazo.dao.home;

import vn.goalazo.dao.ReadDao;
import vn.goalazo.config.Database;
import vn.goalazo.dao.statistics.StatisticsDao;
import java.sql.*;
import java.util.*;

public final class HomeDao {
    private final ReadDao read = new ReadDao();
    private static final String FEATURED_SQL = """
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
            """;
    private static final String SUMMARY_SQL = """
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
            """;
    private static final String CLUBS_SQL = """
            SELECT t.name,t.short_name,COALESCE(g.name,N'Không phân bảng') FROM dbo.teams t
            LEFT JOIN dbo.[groups] g ON g.group_id=t.group_id
            WHERE t.season_id=? AND t.status='approved' ORDER BY g.sort_order,t.name
            """;
    private static final String SEASON_INFO_SQL = """
            SELECT c.name,s.name,c.organizer,CASE s.format WHEN 'groups' THEN N'Vòng bảng + loại trực tiếp' WHEN 'knockout' THEN N'Loại trực tiếp' WHEN 'double_roundrobin' THEN N'Vòng tròn lượt đi – lượt về' ELSE N'Vòng tròn một lượt' END,
            CASE s.status WHEN 'ongoing' THEN N'Đang diễn ra' WHEN 'finished' THEN N'Đã kết thúc' ELSE N'Sắp diễn ra' END,
            CONVERT(nvarchar(10),s.start_date,103),CONVERT(nvarchar(10),s.end_date,103)
            FROM dbo.seasons s JOIN dbo.competitions c ON s.competition_id=c.competition_id WHERE s.season_id=?
            """;
    private static final String NEWS_SQL = """
            SELECT TOP (3) title,CASE category WHEN 'announcement' THEN N'Thông báo' ELSE N'Tin tức' END,
                CONVERT(nvarchar(10),published_at,103),LEFT(content,240)
            FROM dbo.news WHERE season_id=? AND status='published' AND published_at<=CAST(CONVERT(char(19),SYSDATETIME(),126) AS datetime2(0))
            ORDER BY published_at DESC,news_id DESC
            """;

    public record Snapshot(List<List<String>> seasonInfo, List<List<String>> summary,
                           List<List<String>> clubs, List<List<String>> featured,
                           List<List<String>> scorers, List<List<String>> news) {}

    // The season has already been validated against the fresh public season list.
    // All statements are SELECTs; there is no cached data or session state change.
    private static final String SCORERS_SQL = StatisticsDao.PUBLIC_LIST.replace(
        "SELECT p.full_name,t.name AS team_name", "SELECT TOP (3) p.full_name,t.name AS team_name");
    private static final String SNAPSHOT_SQL = String.join(";\n", SEASON_INFO_SQL,
        SUMMARY_SQL, CLUBS_SQL, FEATURED_SQL, SCORERS_SQL, NEWS_SQL);

    public Snapshot snapshot(long season) throws SQLException {
        List<List<List<String>>> sections = new ArrayList<>();
        try (Connection c = Database.open(); PreparedStatement p = c.prepareStatement(SNAPSHOT_SQL)) {
            p.setQueryTimeout(15);
            for (int i = 1; i <= 6; i++) p.setLong(i, season);
            boolean result = p.execute();
            while (true) {
                if (result) {
                    try (ResultSet rs = p.getResultSet()) {
                        sections.add(readSection(rs));
                    }
                } else if (p.getUpdateCount() == -1) {
                    break;
                }
                result = p.getMoreResults(Statement.CLOSE_CURRENT_RESULT);
            }
        }
        if (sections.size() != 6) throw new SQLException("Unexpected home snapshot result count: " + sections.size());
        return new Snapshot(sections.get(0),sections.get(1),sections.get(2),
            sections.get(3),sections.get(4),sections.get(5));
    }

    private static List<List<String>> readSection(ResultSet rs) throws SQLException {
        List<List<String>> rows = new ArrayList<>();
        int columns = rs.getMetaData().getColumnCount();
        while (rows.size() < 500 && rs.next()) {
            List<String> row = new ArrayList<>(columns);
            for (int i = 1; i <= columns; i++) {
                String value = rs.getString(i);
                row.add(value == null || value.isBlank() ? "—" : value);
            }
            rows.add(row);
        }
        return rows;
    }

    public List<List<String>> featured(long season) throws SQLException {
        return read.select(FEATURED_SQL,season);
    }
    public List<List<String>> summary(long season) throws SQLException {
        return read.select(SUMMARY_SQL,season);
    }
    public List<List<String>> clubs(long season) throws SQLException {
        return read.select(CLUBS_SQL,season);
    }
    public List<List<String>> seasonInfo(long season) throws SQLException {
        return read.select(SEASON_INFO_SQL,season);
    }
    public List<List<String>> news(long season) throws SQLException {
        return read.select(NEWS_SQL,season);
    }
    /** Group/round-robin standings calculated from official results. */
    public Map<String,List<List<String>>> standings(long season) throws SQLException {
        return new vn.goalazo.dao.results.StandingDao().legacy(season);
    }
}
