package vn.goalazo.dao.system;

import java.sql.*;
import java.util.*;
import vn.goalazo.config.Database;
import vn.goalazo.security.*;

public final class SystemDao {
    private static final Set<String> ROLES=Set.of("admin","secretary","referee","coach");
    public record Overview(List<List<String>> users,List<List<String>> roles,List<List<String>> competitions,List<List<String>> seasons,List<List<String>> audit){}
    private static void admin(Viewer user){if(user==null||!user.isSuperAdmin())throw new SecurityException();}
    private static long id(String raw){try{long value=Long.parseLong(raw);if(value>0)return value;}catch(NumberFormatException ignored){}throw new IllegalArgumentException("Mã bản ghi không hợp lệ.");}
    private static String required(String raw,int max,String field){if(raw==null||raw.isBlank()||raw.strip().length()>max)throw new IllegalArgumentException(field+" không hợp lệ.");return raw.strip();}
    private static List<List<String>> query(Connection c,String sql)throws SQLException{
        List<List<String>> rows=new ArrayList<>();
        try(PreparedStatement p=c.prepareStatement(sql)){p.setMaxRows(500);p.setQueryTimeout(15);try(ResultSet r=p.executeQuery()){
            int n=r.getMetaData().getColumnCount();
            while(r.next()){List<String> row=new ArrayList<>(n);for(int i=1;i<=n;i++)row.add(Objects.toString(r.getString(i),""));rows.add(row);}
        }}return rows;
    }
    public Overview overview(Viewer old)throws SQLException{
        try(Connection c=Database.open()){
            admin(AuthDao.refresh(c,old));
            return new Overview(
                query(c,"SELECT user_id,username,COALESCE(full_name,username),email,CASE WHEN is_active=1 THEN N'Hoạt động' ELSE N'Đã khóa' END,CASE WHEN EXISTS(SELECT 1 FROM dbo.user_roles r WHERE r.user_id=dbo.users.user_id AND r.role='super_admin') THEN 1 ELSE 0 END FROM dbo.users ORDER BY username"),
                query(c,"SELECT r.user_role_id,u.username,r.role,COALESCE(c.name,N'Toàn hệ thống'),COALESCE(s.name,N'Tất cả mùa') FROM dbo.user_roles r JOIN dbo.users u ON u.user_id=r.user_id LEFT JOIN dbo.competitions c ON c.competition_id=r.competition_id LEFT JOIN dbo.seasons s ON s.season_id=r.season_id ORDER BY u.username,r.role"),
                query(c,"SELECT competition_id,name FROM dbo.competitions ORDER BY name"),
                query(c,"SELECT s.season_id,CONCAT(c.name,N' - ',s.name) FROM dbo.seasons s JOIN dbo.competitions c ON c.competition_id=s.competition_id ORDER BY c.name,s.name"),
                query(c,"SELECT TOP (100) l.log_id,COALESCE(u.username,N'Khách'),l.action,l.entity_name,COALESCE(CONVERT(nvarchar(30),l.entity_id),N'—'),CONVERT(nvarchar(19),l.created_at,120) FROM dbo.audit_logs l LEFT JOIN dbo.users u ON u.user_id=l.actor_user_id ORDER BY l.log_id DESC")
            );
        }
    }
    public void execute(Viewer old,String action,Map<String,String[]> params,String ip)throws SQLException{
        try(Connection c=Database.open()){
            c.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);c.setAutoCommit(false);
            try{
                Viewer actor=AuthDao.refresh(c,old);admin(actor);
                if("create".equals(action)){
                    String username=required(param(params,"username"),60,"Tên đăng nhập").toLowerCase(Locale.ROOT);
                    String name=required(param(params,"fullName"),150,"Họ tên");
                    String email=required(param(params,"email"),190,"Email");
                    String password=param(params,"password");
                    if(!username.matches("[a-z0-9._-]{3,60}")||!email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")||!PasswordHash.acceptable(password))throw new IllegalArgumentException("Kiểm tra tên đăng nhập, email và mật khẩu 12–128 ký tự.");
                    long user;
                    try(PreparedStatement p=c.prepareStatement("INSERT INTO dbo.users(username,email,full_name,password_hash) OUTPUT INSERTED.user_id VALUES(?,?,?,?)")){
                        p.setString(1,username);p.setNString(2,email);p.setNString(3,name);p.setString(4,PasswordHash.hash(password));try(ResultSet r=p.executeQuery()){r.next();user=r.getLong(1);}
                    }
                    AuthDao.audit(c,actor.id(),"USER_CREATED","users",user,ip);
                }else if("grant".equals(action)){
                    long user=id(param(params,"userId")),competition=id(param(params,"competitionId"));
                    String seasonText=param(params,"seasonId");Long season=seasonText==null||seasonText.isBlank()?null:id(seasonText);
                    String role=param(params,"role");
                    if(role==null||!ROLES.contains(role))throw new IllegalArgumentException("Vai trò không hợp lệ.");
                    try(PreparedStatement p=c.prepareStatement("SELECT COUNT(*) FROM dbo.users WHERE user_id=? AND is_active=1")){
                        p.setLong(1,user);try(ResultSet r=p.executeQuery()){r.next();if(r.getInt(1)!=1)throw new IllegalArgumentException("Tài khoản không hoạt động.");}
                    }
                    if(season!=null)try(PreparedStatement p=c.prepareStatement("SELECT COUNT(*) FROM dbo.seasons WHERE season_id=? AND competition_id=?")){
                        p.setLong(1,season);p.setLong(2,competition);try(ResultSet r=p.executeQuery()){r.next();if(r.getInt(1)!=1)throw new IllegalArgumentException("Mùa giải không thuộc giải đã chọn.");}
                    }
                    long grant;
                    try(PreparedStatement p=c.prepareStatement("INSERT INTO dbo.user_roles(user_id,competition_id,season_id,role) OUTPUT INSERTED.user_role_id VALUES(?,?,?,?)")){
                        p.setLong(1,user);p.setLong(2,competition);p.setObject(3,season,Types.BIGINT);p.setString(4,role);try(ResultSet r=p.executeQuery()){r.next();grant=r.getLong(1);}
                    }
                    AuthDao.audit(c,actor.id(),"ROLE_GRANTED","user_roles",grant,ip);
                }else if("revoke".equals(action)){
                    long grant=id(param(params,"grantId"));
                    try(PreparedStatement p=c.prepareStatement("DELETE FROM dbo.user_roles WHERE user_role_id=? AND role<>'super_admin'")){
                        p.setLong(1,grant);if(p.executeUpdate()!=1)throw new IllegalArgumentException("Không thể thu hồi quyền này.");
                    }
                    AuthDao.audit(c,actor.id(),"ROLE_REVOKED","user_roles",grant,ip);
                }else if("reset_password".equals(action)){
                    long user=id(param(params,"userId"));
                    String password=param(params,"password");
                    if(user==actor.id())throw new IllegalArgumentException("Dùng chức năng Đổi mật khẩu cho tài khoản của bạn.");
                    if(!PasswordHash.acceptable(password))throw new IllegalArgumentException("Mật khẩu mới phải có 12–128 ký tự.");
                    try(PreparedStatement p=c.prepareStatement("UPDATE dbo.users SET password_hash=? WHERE user_id=? AND NOT EXISTS(SELECT 1 FROM dbo.user_roles WHERE user_id=? AND role='super_admin')")){
                        p.setString(1,PasswordHash.hash(password));p.setLong(2,user);p.setLong(3,user);
                        if(p.executeUpdate()!=1)throw new IllegalArgumentException("Không thể đặt lại mật khẩu tài khoản quản trị cấp cao.");
                    }
                    AuthDao.audit(c,actor.id(),"USER_PASSWORD_RESET","users",user,ip);
                }else if("toggle".equals(action)){
                    long user=id(param(params,"userId"));
                    if(user==actor.id())throw new IllegalArgumentException("Không thể tự khóa tài khoản.");
                    try(PreparedStatement p=c.prepareStatement("UPDATE dbo.users SET is_active=CASE WHEN is_active=1 THEN 0 ELSE 1 END WHERE user_id=? AND NOT EXISTS(SELECT 1 FROM dbo.user_roles WHERE user_id=? AND role='super_admin')")){
                        p.setLong(1,user);p.setLong(2,user);if(p.executeUpdate()!=1)throw new IllegalArgumentException("Không thể thay đổi tài khoản quản trị cấp cao.");
                    }
                    AuthDao.audit(c,actor.id(),"USER_STATUS_CHANGED","users",user,ip);
                }else throw new IllegalArgumentException("Thao tác không hợp lệ.");
                c.commit();
            }catch(SQLException|RuntimeException e){c.rollback();throw e;}
        }
    }
    private static String param(Map<String,String[]> map,String key){String[] values=map.get(key);return values==null||values.length!=1?null:values[0];}
}
