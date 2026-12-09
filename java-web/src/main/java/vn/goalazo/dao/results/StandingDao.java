package vn.goalazo.dao.results;
import vn.goalazo.config.Database;
import vn.goalazo.service.results.StandingRules;
import java.sql.*;
import java.util.*;
import static vn.goalazo.dao.results.ResultStore.*;

public final class StandingDao {
    public List<StandingRules.Row> standings(Connection c,long season)throws SQLException{
        var cfg=one(c,"SELECT points_win,points_draw,points_loss,tiebreak_rules,format FROM dbo.seasons WHERE season_id=?",season);
        if("knockout".equals(str(cfg,"format")))return List.of();
        List<String> order=new ArrayList<>();String json=str(cfg,"tiebreak_rules");
        if(json.isBlank())order=List.of("points","goal_difference","goals_for");
        else for(var row:rows(c,"SELECT value FROM OPENJSON(?) ORDER BY TRY_CONVERT(INT,[key])",json))order.add(str(row,"value"));
        var points=new StandingRules.Points((int)num(cfg,"points_win"),(int)num(cfg,"points_draw"),(int)num(cfg,"points_loss"),order);
        List<StandingRules.Team> teams=new ArrayList<>();for(var row:rows(c,"""
            SELECT t.team_id,t.name,COALESCE(g.group_id,0) AS gid,COALESCE(g.name,g.code,N'Vòng tròn') AS gname
            FROM dbo.teams t LEFT JOIN dbo.[groups] g ON g.group_id=t.group_id AND g.season_id=t.season_id AND ?='groups'
            WHERE t.season_id=? AND t.status='approved' AND (? <> 'groups' OR t.group_id IS NOT NULL)
            """,str(cfg,"format"),season,str(cfg,"format")))teams.add(new StandingRules.Team(num(row,"team_id"),str(row,"name"),num(row,"gid"),str(row,"gname")));
        List<StandingRules.Game> games=new ArrayList<>();for(var row:rows(c,"""
            SELECT m.home_team_id,m.away_team_id,m.home_score,m.away_score,m.stage
            FROM dbo.matches m LEFT JOIN dbo.match_reports r ON r.match_id=m.match_id
            WHERE m.season_id=? AND m.status='finished' AND m.stage IN ('group','roundrobin') AND m.home_score IS NOT NULL AND m.away_score IS NOT NULL
             AND (r.report_id IS NULL OR (r.review_state='approved' AND r.is_locked=1))
            """,season))games.add(new StandingRules.Game(num(row,"home_team_id"),num(row,"away_team_id"),(int)num(row,"home_score"),(int)num(row,"away_score"),str(row,"stage"),true));
        return StandingRules.calculate(teams,games,points);
    }
    public List<Map<String,Object>> publicSeasons(Connection c)throws SQLException{return rows(c,"SELECT s.season_id,s.name,c.name AS competition FROM dbo.seasons s JOIN dbo.competitions c ON c.competition_id=s.competition_id WHERE s.status IN ('scheduled','ongoing','finished') AND COALESCE(s.is_published,1)=1 AND s.is_demo=0 ORDER BY CASE s.status WHEN 'ongoing' THEN 0 WHEN 'scheduled' THEN 1 ELSE 2 END,s.start_date DESC,s.season_id DESC");}
    public List<Map<String,Object>> display(List<StandingRules.Row> rows){return rows.stream().map(r->{Map<String,Object> m=new LinkedHashMap<>();m.put("rank",r.rank());m.put("team",r.team().name());m.put("group",r.team().groupName());m.put("played",r.played());m.put("win",r.win());m.put("draw",r.draw());m.put("loss",r.loss());m.put("gf",r.gf());m.put("ga",r.ga());m.put("gd",r.gd());m.put("points",r.points());return m;}).toList();}
    /** Compatibility adapter: retain the existing nine columns and append official rank. */
    public Map<String,List<List<String>>> legacy(long season)throws SQLException{
        try(Connection c=Database.open()){
            Map<Long,String> shortNames=new HashMap<>();
            for(var row:rows(c,"SELECT team_id,COALESCE(NULLIF(short_name,''),name) AS display_name FROM dbo.teams WHERE season_id=?",season))
                shortNames.put(num(row,"team_id"),str(row,"display_name"));
            Map<String,List<List<String>>> data=new LinkedHashMap<>();
            for(var r:standings(c,season))
                data.computeIfAbsent(r.team().groupName(),k->new ArrayList<>()).add(List.of(r.team().groupName(),r.team().name(),shortNames.getOrDefault(r.team().id(),r.team().name()),String.valueOf(r.played()),String.valueOf(r.win()),String.valueOf(r.draw()),String.valueOf(r.loss()),String.valueOf(r.gd()),String.valueOf(r.points()),String.valueOf(r.rank())));
            return data;
        }
    }
}
