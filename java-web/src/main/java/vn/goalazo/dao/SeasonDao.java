package vn.goalazo.dao;

import vn.goalazo.config.Database;
import vn.goalazo.model.SeasonOption;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.HashSet;
import vn.goalazo.dao.competitions.RegistrationDao;

public final class SeasonDao {
    public record PublicSeasons(List<SeasonOption> seasons, Set<Long> registrationOpen) {}

    public List<SeasonOption> findPublic() throws SQLException {
        return new ArrayList<>(findPublicWithRegistration().seasons());
    }

    public PublicSeasons findPublicWithRegistration() throws SQLException {
        String sql = """
            SELECT s.season_id, CONCAT(c.name, ' - ', s.name) AS label,
                CASE WHEN %s THEN 1 ELSE 0 END AS registration_open
            FROM dbo.[seasons] s JOIN dbo.[competitions] c ON c.competition_id=s.competition_id
            WHERE s.status IN ('scheduled','ongoing','finished') AND COALESCE(s.is_published,1)=1 AND s.is_demo=0
            ORDER BY CASE s.status WHEN 'ongoing' THEN 0 WHEN 'scheduled' THEN 1 ELSE 2 END,
                     s.start_date DESC, s.season_id DESC
            """.formatted(RegistrationDao.OPEN);
        List<SeasonOption> rows = new ArrayList<>();
        Set<Long> open = new HashSet<>();
        try (Connection c = Database.open(); PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                long id = rs.getLong("season_id");
                rows.add(new SeasonOption(id, rs.getString("label")));
                if (rs.getBoolean("registration_open")) open.add(id);
            }
        }
        return new PublicSeasons(List.copyOf(rows), Set.copyOf(open));
    }
}
