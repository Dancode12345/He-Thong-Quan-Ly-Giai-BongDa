package vn.goalazo.dao.teams;

public final class TeamDao {
    private TeamDao() {}
    public static final String PUBLIC_LIST = """
        SELECT t.name,t.short_name,g.code,t.city FROM teams t LEFT JOIN `groups` g ON g.group_id=t.group_id
        WHERE t.season_id=? AND t.status='approved' ORDER BY g.sort_order,t.name
        """;
}
