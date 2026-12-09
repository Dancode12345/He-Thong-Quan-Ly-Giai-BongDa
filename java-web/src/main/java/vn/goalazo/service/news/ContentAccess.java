package vn.goalazo.service.news;

import java.sql.*;
import java.util.*;
import vn.goalazo.config.Database;
import vn.goalazo.model.SeasonOption;
import vn.goalazo.security.Viewer;

public final class ContentAccess {
    private static final Set<String> MANAGERS=Set.of("admin","secretary");
    private ContentAccess(){}
    public static List<SeasonOption> seasons(Viewer actor)throws SQLException {
        if(actor==null||!actor.isOrganizer())throw new SecurityException();
        List<SeasonOption> result=new ArrayList<>();
        try(Connection c=Database.open();PreparedStatement p=c.prepareStatement(
                "SELECT s.season_id,s.competition_id,CONCAT(t.name,N' — ',s.name) AS label FROM dbo.seasons s JOIN dbo.competitions t ON t.competition_id=s.competition_id ORDER BY s.start_date DESC,s.season_id DESC");
                ResultSet r=p.executeQuery()){
            while(r.next())if(actor.allows(r.getLong("competition_id"),r.getLong("season_id"),MANAGERS))
                result.add(new SeasonOption(r.getLong("season_id"),r.getString("label")));
        }
        return result;
    }
    public static void require(Connection c,Viewer actor,long season,boolean publishing)throws SQLException{
        if(actor==null||season<=0)throw new SecurityException();
        try(PreparedStatement p=c.prepareStatement("SELECT competition_id,COALESCE(is_published,CASE WHEN status IN ('scheduled','ongoing','finished') THEN 1 ELSE 0 END) AS is_published,status FROM dbo.seasons WHERE season_id=?")){
            p.setLong(1,season);
            try(ResultSet r=p.executeQuery()){
                if(!r.next()||!actor.allows(r.getLong("competition_id"),season,MANAGERS))throw new SecurityException();
                if(publishing&&(!r.getBoolean("is_published")||!Set.of("scheduled","ongoing","finished").contains(r.getString("status"))))
                    throw new IllegalArgumentException("Cần công bố mùa giải trước khi công bố nội dung.");
            }
        }
    }
    public static long id(String raw){
        try{long id=Long.parseLong(raw);if(id>0)return id;}catch(NumberFormatException ignored){}
        throw new IllegalArgumentException("Mã định danh không hợp lệ.");
    }
    public static String status(String value){
        if(value==null||!Set.of("draft","published","hidden").contains(value))throw new IllegalArgumentException("Trạng thái không hợp lệ.");
        return value;
    }
    public static String optionalUrl(String raw){
        if(raw==null||raw.isBlank())return null;
        String s=raw.trim();
        if(s.length()>500||s.contains("\\")||s.chars().anyMatch(Character::isISOControl))throw new IllegalArgumentException("Đường dẫn không hợp lệ.");
        try{
            java.net.URI u=java.net.URI.create(s);
            if("https".equalsIgnoreCase(u.getScheme())&&u.getHost()!=null&&u.getUserInfo()==null)return s;
            if(u.getScheme()==null&&u.getRawAuthority()==null&&s.startsWith("/assets/")&&!s.contains("..")&&!s.contains("%"))return s;
        }catch(IllegalArgumentException ignored){}
        throw new IllegalArgumentException("Chỉ chấp nhận liên kết HTTPS hoặc tài nguyên nội bộ /assets/.");
    }
}
