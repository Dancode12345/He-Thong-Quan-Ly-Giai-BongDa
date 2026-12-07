package vn.goalazo.dao.system;

import vn.goalazo.config.Database;
import vn.goalazo.security.Viewer;
import vn.goalazo.service.system.CsvData;
import static vn.goalazo.service.competitions.CompetitionRules.*;
import java.io.*;
import java.sql.*;
import java.util.*;

public final class DataDao {
    public static final List<String> COMP_HEADER=List.of("name","organizer","description");
    public static final List<String> VENUE_HEADER=List.of("name","address","ward","surface","open","close","active");
    private static final Map<String,List<String>> HEADERS=Map.of("competitions",COMP_HEADER,"venues",VENUE_HEADER);
    private static void admin(Viewer v){if(v==null||!v.isSuperAdmin())throw new SecurityException();}
    public static List<String> template(String type){List<String> h=HEADERS.get(Objects.toString(type,""));if(h==null)throw new IllegalArgumentException("Loại tệp không hợp lệ.");return h;}
    public record Export(List<String> header,List<List<String>> rows){}
    public List<List<String>> jobs(Viewer old)throws SQLException{
        try(Connection c=Database.open()){
            admin(AuthDao.refresh(c,old));
            return query(c,"SELECT TOP (100) j.job_id,u.username,j.job_type,j.file_name,j.status,j.total_rows,j.success_rows,j.error_rows,CONVERT(nvarchar(19),j.created_at,120) FROM dbo.import_jobs j JOIN dbo.users u ON u.user_id=j.user_id ORDER BY j.job_id DESC");
        }
    }
    private static List<List<String>> query(Connection c,String sql)throws SQLException{
        List<List<String>> result=new ArrayList<>();
        try(PreparedStatement p=c.prepareStatement(sql)){p.setQueryTimeout(20);p.setMaxRows(10001);
            try(ResultSet r=p.executeQuery()){int cols=r.getMetaData().getColumnCount();while(r.next()){
                List<String> row=new ArrayList<>(cols);for(int i=1;i<=cols;i++)row.add(Objects.toString(r.getString(i),""));
                result.add(row);
            }}
        }
        if(result.size()>10000)throw new IllegalArgumentException("Dữ liệu vượt giới hạn 10.000 dòng mỗi lần xuất.");
        return result;
    }
    public Export export(Viewer old,String type,String ip)throws SQLException{
        try(Connection c=Database.open()){
            Viewer v=AuthDao.refresh(c,old);admin(v);
            Export e=switch(Objects.toString(type,"")){
                case "competitions" -> new Export(COMP_HEADER,query(c,"SELECT name,organizer,description FROM dbo.competitions ORDER BY competition_id"));
                case "venues" -> new Export(VENUE_HEADER,query(c,"SELECT name,address,ward,surface,JSON_VALUE(open_hours,'$.daily.start'),JSON_VALUE(open_hours,'$.daily.end'),CAST(is_active AS int) FROM dbo.venues ORDER BY venue_id"));
                case "seasons" -> new Export(List.of("season_id","competition","name","start_date","end_date","format","players_per_side","points_win","points_draw","points_loss","tiebreak_rules","status"),query(c,"SELECT s.season_id,c.name,s.name,CONVERT(nvarchar(10),s.start_date,23),CONVERT(nvarchar(10),s.end_date,23),s.format,s.players_per_side,s.points_win,s.points_draw,s.points_loss,s.tiebreak_rules,s.status FROM dbo.seasons s JOIN dbo.competitions c ON c.competition_id=s.competition_id ORDER BY s.season_id"));
                case "audit" -> new Export(List.of("log_id","actor","action","entity","entity_id","created_at"),query(c,"SELECT l.log_id,COALESCE(u.username,N'Guest'),l.action,l.entity_name,l.entity_id,CONVERT(nvarchar(19),l.created_at,120) FROM dbo.audit_logs l LEFT JOIN dbo.users u ON u.user_id=l.actor_user_id ORDER BY l.log_id DESC"));
                default -> throw new IllegalArgumentException("Loại dữ liệu xuất không hợp lệ.");
            };
            AuthDao.audit(c,v.id(),"CSV_EXPORTED",type,null,ip);
            return e;
        }
    }
    private static String filename(String raw){
        String value=Objects.toString(raw,"data.csv").replace('\\','/');
        value=value.substring(value.lastIndexOf('/')+1).replaceAll("[\\p{Cntrl}]","");
        return value.isBlank()?"data.csv":value.substring(0,Math.min(value.length(),255));
    }
    public int importFile(Viewer old,String type,String file,InputStream in,String ip)throws SQLException,IOException{
        List<String> header=template(type);String name=filename(file);int total=0;
        try(Connection c=Database.open()){
            c.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);c.setAutoCommit(false);
            try{
                Viewer actor=AuthDao.refresh(c,old);admin(actor);
                var rows=CsvData.parse(in,header);total=rows.size();
                for(int i=0;i<rows.size();i++){
                    try{insertRow(c,type,rows.get(i));}
                    catch(IllegalArgumentException e){throw new IllegalArgumentException("Dòng "+(i+2)+": "+e.getMessage());}
                }
                long job=job(c,actor.id(),type,name,"completed",total,total,0,null);
                AuthDao.audit(c,actor.id(),"CSV_IMPORTED","import_jobs",job,ip);
                c.commit();return total;
            }catch(SecurityException e){c.rollback();throw e;}
            catch(SQLException|RuntimeException|IOException e){
                c.rollback();
                // A failed batch leaves no imported records. Its result is recorded separately.
                try{
                    Viewer actor=AuthDao.refresh(c,old);admin(actor);
                    long job=job(c,actor.id(),type,name,"failed",total,0,total,"{\"reason\":\"validation_or_database_error\"}");
                    AuthDao.audit(c,actor.id(),"CSV_IMPORT_FAILED","import_jobs",job,ip);c.commit();
                }catch(SQLException|RuntimeException logError){c.rollback();e.addSuppressed(logError);}
                throw e;
            }
        }
    }
    private static void insertRow(Connection c,String type,List<String> r)throws SQLException{
        if("competitions".equals(type)){
            String name=required(r.get(0),200,"Tên giải"),org=required(r.get(1),200,"Đơn vị tổ chức"),desc=optional(r.get(2),3000,"Mô tả");
            try(PreparedStatement p=c.prepareStatement("INSERT dbo.competitions(name,organizer,description) VALUES(?,?,?)")){
                p.setNString(1,name);p.setNString(2,org);p.setNString(3,desc);p.executeUpdate();
            }
        }else{
            String name=required(r.get(0),150,"Tên sân"),address=optional(r.get(1),255,"Địa chỉ"),ward=optional(r.get(2),120,"Phường/xã"),surface=optional(r.get(3),60,"Mặt sân"),open=hours(r.get(4),r.get(5));
            if(!Set.of("0","1").contains(r.get(6)))throw new IllegalArgumentException("active phải là 0 hoặc 1.");
            try(PreparedStatement p=c.prepareStatement("SELECT COUNT_BIG(*) FROM dbo.venues WITH (UPDLOCK,HOLDLOCK) WHERE name=? AND ISNULL(address,N'')=ISNULL(?,N'')")){
                p.setNString(1,name);p.setNString(2,address);try(ResultSet rs=p.executeQuery()){rs.next();if(rs.getLong(1)>0)throw new IllegalArgumentException("Sân đã tồn tại.");}
            }
            try(PreparedStatement p=c.prepareStatement("INSERT dbo.venues(name,address,ward,surface,open_hours,is_active) VALUES(?,?,?,?,?,?)")){
                p.setNString(1,name);p.setNString(2,address);p.setNString(3,ward);p.setNString(4,surface);p.setNString(5,open);p.setBoolean(6,"1".equals(r.get(6)));p.executeUpdate();
            }
        }
    }
    private static long job(Connection c,long user,String type,String name,String status,int total,int success,int errors,String details)throws SQLException{
        try(PreparedStatement p=c.prepareStatement("INSERT dbo.import_jobs(user_id,job_type,file_name,status,total_rows,success_rows,error_rows,error_details) OUTPUT INSERTED.job_id VALUES(?,?,?,?,?,?,?,?)")){
            p.setLong(1,user);p.setNString(2,type);p.setNString(3,name);p.setString(4,status);p.setInt(5,total);p.setInt(6,success);p.setInt(7,errors);p.setNString(8,details);
            try(ResultSet r=p.executeQuery()){if(!r.next())throw new SQLException("Missing job ID");return r.getLong(1);}
        }
    }
}
