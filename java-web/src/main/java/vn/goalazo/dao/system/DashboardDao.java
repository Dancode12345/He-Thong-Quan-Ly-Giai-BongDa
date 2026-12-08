package vn.goalazo.dao.system;

import vn.goalazo.config.Database;
import vn.goalazo.security.Viewer;
import java.sql.*;
import java.time.*;
import java.util.*;

public final class DashboardDao {
    private static final Set<String> ORGANIZER=Set.of("admin","secretary");
    public record Season(long id,long competitionId,String competition,String name,String status,String format,int playersPerSide,boolean registrationClosed,String start,String end,boolean published,boolean demo) {
        public long getId(){return id;}
        public long getCompetitionId(){return competitionId;}
        public String getLabel(){return competition+" — "+name;}
        public String getCompetition(){return competition;}
        public String getName(){return name;}
        public String getStatus(){return status;}
        public String getFormat(){return format;}
        public int getPlayersPerSide(){return playersPerSide;}
        public boolean isRegistrationClosed(){return registrationClosed;}
        public String getStart(){return start;}
        public String getEnd(){return end;}
        public boolean isPublished(){return published;}
        public boolean isDemo(){return demo;}
    }
    public record Snapshot(List<Season> seasons,Season selected,Map<String,Long> counts,List<List<String>> nextMatches,List<List<String>> activity,List<List<String>> tasks,String champion,long users){}
    private static String str(ResultSet r,int i)throws SQLException{return Objects.toString(r.getString(i),"");}
    private static List<List<String>> rows(Connection c,String sql,Object... args)throws SQLException{
        try(PreparedStatement p=c.prepareStatement(sql)){
            p.setQueryTimeout(15);
            for(int i=0;i<args.length;i++)p.setObject(i+1,args[i]);
            try(ResultSet r=p.executeQuery()){
                List<List<String>> data=new ArrayList<>();
                int n=r.getMetaData().getColumnCount();
                while(r.next()){List<String> row=new ArrayList<>();for(int i=1;i<=n;i++)row.add(str(r,i));data.add(row);}
                return data;
            }
        }
    }
    public Snapshot load(Viewer old,String requested)throws SQLException{
        try(Connection c=Database.open()){
            c.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);
            c.setAutoCommit(false);
            try{
                Viewer viewer=AuthDao.refresh(c,old);
                if(viewer==null)throw new SecurityException();
                List<Season> seasons=new ArrayList<>();
                try(PreparedStatement p=c.prepareStatement("""
                    SELECT s.season_id,s.competition_id,c.name,s.name,s.status,s.format,s.players_per_side,s.registration_closed,
                        CONVERT(nvarchar(10),s.start_date,103),CONVERT(nvarchar(10),s.end_date,103),COALESCE(s.is_published,CASE WHEN s.status IN ('scheduled','ongoing','finished') THEN 1 ELSE 0 END),s.is_demo
                    FROM dbo.seasons s JOIN dbo.competitions c ON c.competition_id=s.competition_id
                    ORDER BY CASE s.status WHEN 'ongoing' THEN 0 WHEN 'scheduled' THEN 1 WHEN 'draft' THEN 2 ELSE 3 END,s.start_date DESC,s.season_id DESC
                    """);ResultSet r=p.executeQuery()){
                    while(r.next())if(viewer.allows(r.getLong(2),r.getLong(1),ORGANIZER))
                        seasons.add(new Season(r.getLong(1),r.getLong(2),str(r,3),str(r,4),str(r,5),str(r,6),r.getInt(7),r.getBoolean(8),str(r,9),str(r,10),r.getBoolean(11),r.getBoolean(12)));
                }
                long users=viewer.isSuperAdmin()?Long.parseLong(rows(c,"SELECT COUNT_BIG(*) FROM dbo.users").get(0).get(0)):0;
                Season selected=seasons.isEmpty()?null:seasons.get(0);
                if(requested!=null&&!requested.isBlank()){
                    long id;
                    try{id=Long.parseLong(requested);}catch(NumberFormatException e){throw new IllegalArgumentException("Mã mùa giải không hợp lệ.");}
                    selected=seasons.stream().filter(s->s.id()==id).findFirst().orElseThrow(SecurityException::new);
                }
                if(selected==null){c.commit();return new Snapshot(seasons,null,Map.of(),List.of(),List.of(),List.of(),"",users);}
                long id=selected.id();
                Timestamp now=Timestamp.valueOf(LocalDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh")));
                Map<String,Long> counts=new LinkedHashMap<>();
                try(PreparedStatement p=c.prepareStatement("""
                    WITH selected AS (SELECT season_id,players_per_side FROM dbo.seasons WHERE season_id=?),
                    roster AS (SELECT t.status,t.group_id,
                        (SELECT COUNT_BIG(*) FROM dbo.players p WHERE p.team_id=t.team_id) players
                        FROM dbo.teams t JOIN selected s ON s.season_id=t.season_id),
                    fixtures AS (SELECT m.* FROM dbo.matches m JOIN selected s ON s.season_id=m.season_id)
                    SELECT
                      (SELECT COUNT_BIG(*) FROM roster) AS teams,
                      (SELECT COUNT_BIG(*) FROM roster WHERE status='approved') AS approved,
                      (SELECT COUNT_BIG(*) FROM roster WHERE status='pending') AS pending,
                      (SELECT COUNT_BIG(*) FROM roster WHERE status='approved' AND players<(SELECT players_per_side FROM selected)) AS understrength,
                      (SELECT COUNT_BIG(*) FROM roster WHERE status='approved' AND group_id IS NULL) AS ungrouped,
                      (SELECT COALESCE(SUM(players),0) FROM roster) AS players,
                      (SELECT COUNT_BIG(*) FROM dbo.[groups] g JOIN selected s ON g.season_id=s.season_id) AS groups_count,
                      (SELECT COUNT_BIG(*) FROM fixtures WHERE status<>'cancelled') AS matches,
                      (SELECT COUNT_BIG(*) FROM fixtures WHERE status='finished') AS finished,
                      (SELECT COUNT_BIG(*) FROM fixtures WHERE status='live') AS live,
                      (SELECT COUNT_BIG(*) FROM fixtures WHERE status='upcoming' AND scheduled_at>=?) AS upcoming,
                      (SELECT COUNT_BIG(*) FROM fixtures WHERE status='upcoming' AND scheduled_at<?) AS overdue,
                      (SELECT COUNT_BIG(*) FROM fixtures WHERE status='upcoming' AND scheduled_at IS NULL) AS undated,
                      (SELECT COALESCE(SUM(CONVERT(bigint,home_score)+away_score),0) FROM fixtures WHERE status='finished') AS goals,
                      (SELECT COUNT_BIG(*) FROM dbo.match_reports r JOIN fixtures m ON m.match_id=r.match_id WHERE r.submitted_at IS NOT NULL AND r.approved_at IS NULL) AS pendingReports,
                      (SELECT COUNT_BIG(*) FROM fixtures m WHERE m.status IN ('upcoming','live') AND NOT EXISTS(SELECT 1 FROM dbo.match_officials o WHERE o.match_id=m.match_id AND o.official_role='referee' AND o.status<>'cancelled')) AS unassignedMatches,
                      (SELECT COUNT_BIG(*) FROM dbo.news n JOIN selected s ON n.season_id=s.season_id WHERE n.status='published') AS publishedNews,
                      (SELECT COUNT_BIG(*) FROM dbo.news n JOIN selected s ON n.season_id=s.season_id WHERE n.status<>'published') AS draftNews,
                      (SELECT COUNT_BIG(*) FROM dbo.regulations r JOIN selected s ON r.season_id=s.season_id WHERE r.status='published') AS regulations
                    """)){
                    p.setLong(1,id);p.setTimestamp(2,now);p.setTimestamp(3,now);p.setQueryTimeout(15);
                    try(ResultSet r=p.executeQuery()){r.next();for(int i=1;i<=r.getMetaData().getColumnCount();i++)counts.put(r.getMetaData().getColumnLabel(i),r.getLong(i));}
                }
                List<List<String>> next=rows(c,"""
                    SELECT TOP (6) COALESCE(h.name,N'Chưa xác định'),COALESCE(a.name,N'Chưa xác định'),
                        CASE m.status WHEN 'live' THEN N'Đang thi đấu' ELSE N'Sắp diễn ra' END,
                        CASE WHEN m.status='live' AND m.home_score IS NOT NULL AND m.away_score IS NOT NULL THEN CONCAT(m.home_score,N' : ',m.away_score) ELSE N'vs' END,
                        CONVERT(nvarchar(10),m.scheduled_at,103)+N' '+LEFT(CONVERT(nvarchar(8),m.scheduled_at,108),5),
                        COALESCE(v.name,N'Chưa công bố sân')
                    FROM dbo.matches m LEFT JOIN dbo.teams h ON h.team_id=m.home_team_id
                    LEFT JOIN dbo.teams a ON a.team_id=m.away_team_id LEFT JOIN dbo.venues v ON v.venue_id=m.venue_id
                    WHERE m.season_id=? AND (m.status='live' OR (m.status='upcoming' AND m.scheduled_at>=?))
                    ORDER BY CASE m.status WHEN 'live' THEN 0 ELSE 1 END,m.scheduled_at,m.match_id
                    """,id,now);
                List<List<String>> activity=rows(c,"""
                    SELECT TOP (8) l.action,COALESCE(u.full_name,u.username,N'Hệ thống'),
                        CONVERT(nvarchar(19),l.created_at,120)
                    FROM dbo.audit_logs l LEFT JOIN dbo.users u ON u.user_id=l.actor_user_id
                    WHERE (l.entity_name='seasons' AND l.entity_id=?)
                       OR (l.entity_name='competitions' AND l.entity_id=?)
                       OR (l.entity_name='news' AND EXISTS(SELECT 1 FROM dbo.news n WHERE n.news_id=l.entity_id AND n.season_id=?))
                       OR (l.entity_name='matches' AND EXISTS(SELECT 1 FROM dbo.matches m WHERE m.match_id=l.entity_id AND m.season_id=?))
                       OR (l.entity_name='teams' AND EXISTS(SELECT 1 FROM dbo.teams t WHERE t.team_id=l.entity_id AND t.season_id=?))
                    ORDER BY l.created_at DESC,l.log_id DESC
                    """,id,selected.competitionId(),id,id,id);
                for(List<String> row:activity)row.set(0,label(row.get(0)));
                String champion="";
                if("finished".equals(selected.status())){
                    var winners=rows(c,"""
                        SELECT t.name FROM dbo.matches m JOIN dbo.teams t ON t.team_id=m.winner_team_id AND t.season_id=m.season_id
                        WHERE m.season_id=? AND m.stage='final' AND m.status='finished'
                        """,id);
                    if(winners.size()==1)champion=winners.get(0).get(0);
                }
                var tasks=tasks(selected,counts);
                c.commit();return new Snapshot(seasons,selected,counts,next,activity,tasks,champion,users);
            }catch(SQLException|RuntimeException e){c.rollback();throw e;}
        }
    }
    private static String label(String event){return switch(event){
        case "SEASON_CREATED" -> "Tạo mùa giải";
        case "SEASON_CONFIGURED" -> "Cập nhật thể thức";
        case "SEASON_STATUS_CHANGED" -> "Thay đổi trạng thái mùa giải";
        case "COMPETITION_CREATED" -> "Tạo giải đấu";
        case "COMPETITION_UPDATED" -> "Cập nhật thông tin giải";
        case "REGISTRATION_CHANGED" -> "Thay đổi trạng thái đăng ký";
        case "ANNOUNCEMENT_CREATED" -> "Soạn thông báo";
        case "ANNOUNCEMENT_UPDATED" -> "Sửa thông báo";
        case "ANNOUNCEMENT_STATUS_CHANGED" -> "Công bố / ẩn thông báo";
        case "REFERENCE_DEMO_IMPORTED" -> "Nhập bộ dữ liệu minh họa";
        default -> "Cập nhật dữ liệu giải";
    };}
    private static List<List<String>> tasks(Season s,Map<String,Long> c){
        List<List<String>> t=new ArrayList<>();
        boolean editable=Set.of("draft","scheduled").contains(s.status());
        if(editable&&c.get("pending")>0)t.add(List.of("Duyệt đội đăng ký","Kiểm tra hồ sơ đội bóng",c.get("pending").toString(),"teams"));
        if(editable&&c.get("understrength")>0)t.add(List.of("Bổ sung cầu thủ","Đội đã duyệt chưa đủ quân số",c.get("understrength").toString(),"teams"));
        if(editable&&s.format().equals("groups")&&c.get("ungrouped")>0)t.add(List.of("Kiểm tra phân bảng","Đội chưa được phân bảng",c.get("ungrouped").toString(),"teams"));
        if(c.get("pendingReports")>0)t.add(List.of("Duyệt biên bản","Biên bản chưa được phê duyệt",c.get("pendingReports").toString(),"fixtures"));
        if(!s.status().equals("finished")&&c.get("unassignedMatches")>0)t.add(List.of("Kiểm tra trọng tài","Trận chưa có trọng tài",c.get("unassignedMatches").toString(),"fixtures"));
        if(s.status().equals("draft"))t.add(List.of("Công bố mùa giải","Mùa đang ở trạng thái nháp","","manage"));
        if(s.status().equals("scheduled")&&c.get("matches")==0&&c.get("approved")>=2)t.add(List.of("Chuẩn bị lịch thi đấu","Kiểm tra đội và thể thức","","fixtures"));
        if(c.get("overdue")>0)t.add(List.of("Trận quá giờ","Chưa cập nhật kết quả",c.get("overdue").toString(),"fixtures"));
        if(c.get("undated")>0)t.add(List.of("Bổ sung giờ thi đấu","Trận chưa có thời gian",c.get("undated").toString(),"fixtures"));
        if(s.status().equals("ongoing")&&c.get("matches")>0&&c.get("finished").equals(c.get("matches")))t.add(List.of("Kiểm tra vòng tiếp theo","Toàn bộ trận đã lập đã kết thúc","","fixtures"));
        if(c.get("draftNews")>0)t.add(List.of("Kiểm tra tin chưa công bố","Tin nháp hoặc đang ẩn",c.get("draftNews").toString(),"announcements"));
        if(editable&&c.get("regulations")==0)t.add(List.of("Bổ sung điều lệ","Chưa có điều lệ công bố","","regulations"));
        return t;
    }
}
