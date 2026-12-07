package vn.goalazo.dao;

import vn.goalazo.config.Database;
import vn.goalazo.model.SeasonOption;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public final class SeasonDao {
    public List<SeasonOption> findPublic() throws SQLException {
        String sql = """
            SELECT s.season_id, CONCAT(c.name, ' - ', s.name) AS label
            FROM dbo.[seasons] s JOIN dbo.[competitions] c ON c.competition_id=s.competition_id
            WHERE s.status IN ('scheduled','ongoing','finished') AND COALESCE(s.is_published,1)=1 AND s.is_demo=0
            ORDER BY CASE s.status WHEN 'ongoing' THEN 0 WHEN 'scheduled' THEN 1 ELSE 2 END,
                     s.start_date DESC, s.season_id DESC
            """;
        List<SeasonOption> rows = new ArrayList<>();
        try (Connection c = Database.open(); PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) rows.add(new SeasonOption(rs.getLong("season_id"), rs.getString("label")));
        }
        return rows;
    }
}
