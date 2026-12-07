package vn.goalazo.dao.system;

import vn.goalazo.config.Database;
import vn.goalazo.security.*;
import java.sql.*;
import java.util.*;

public final class AuthDao {
    private record Account(long id,String username,String name,String hash,boolean active){}
    private static Account account(Connection c,String column,Object value)throws SQLException{
        if(!Set.of("username","user_id").contains(column))throw new IllegalArgumentException();
        try(PreparedStatement p=c.prepareStatement("SELECT user_id,username,COALESCE(full_name,username),password_hash,is_active FROM dbo.users WHERE "+column+"=?")){
            p.setObject(1,value);try(ResultSet r=p.executeQuery()){return r.next()?new Account(r.getLong(1),r.getString(2),r.getString(3),r.getString(4),r.getBoolean(5)):null;}
        }
    }
    private static Viewer viewer(Connection c,Account a)throws SQLException{
        List<Viewer.Grant> grants=new ArrayList<>();
        try(PreparedStatement p=c.prepareStatement("SELECT user_role_id,role,competition_id,season_id FROM dbo.user_roles WHERE user_id=? ORDER BY role,competition_id,season_id")){
            p.setLong(1,a.id);try(ResultSet r=p.executeQuery()){while(r.next())grants.add(new Viewer.Grant(r.getLong(1),r.getString(2),r.getObject(3,Long.class),r.getObject(4,Long.class)));}
        }
        return new Viewer(a.id,a.username,a.name,PasswordHash.stamp(a.hash),grants);
    }
    public Viewer login(String username,String password,String ip)throws SQLException{
        try(Connection c=Database.open()){
            Account a=account(c,"username",username);
            boolean valid=PasswordHash.verify(password,a==null?null:a.hash);
            if(a==null||!a.active||!valid){audit(c,null,"LOGIN_FAILED","authentication",null,ip);return null;}
            Viewer v=viewer(c,a);
            audit(c,a.id,"LOGIN_SUCCESS","authentication",a.id,ip);return v;
        }
    }
    public Viewer refresh(Viewer old)throws SQLException{try(Connection c=Database.open()){return refresh(c,old);}}
    public static Viewer refresh(Connection c,Viewer old)throws SQLException{
        if(old==null)return null;Account a=account(c,"user_id",old.id());
        if(a==null||!a.active||!PasswordHash.stamp(a.hash).equals(old.stamp()))return null;
        return viewer(c,a);
    }
    public boolean changePassword(Viewer old,String current,String replacement,String ip)throws SQLException{
        try(Connection c=Database.open()){
            c.setAutoCommit(false);
            try{
                Account a=account(c,"user_id",old.id());
                boolean valid=PasswordHash.verify(current,a==null?null:a.hash);
                if(a==null||!a.active||!valid||!PasswordHash.stamp(a.hash).equals(old.stamp())){c.rollback();return false;}
                try(PreparedStatement p=c.prepareStatement("UPDATE dbo.users SET password_hash=? WHERE user_id=? AND is_active=1 AND password_hash COLLATE Latin1_General_100_BIN2=?")){
                    p.setString(1,PasswordHash.hash(replacement));p.setLong(2,a.id);p.setString(3,a.hash);
                    if(p.executeUpdate()!=1){c.rollback();return false;}
                }
                audit(c,a.id,"PASSWORD_CHANGED","users",a.id,ip);c.commit();return true;
            }catch(SQLException|RuntimeException e){c.rollback();throw e;}
        }
    }
    public void logout(Viewer v,String ip)throws SQLException{
        if(v!=null)try(Connection c=Database.open()){audit(c,v.id(),"LOGOUT","authentication",v.id(),ip);}
    }
    public static void audit(Connection c,Long actor,String action,String entity,Long id,String ip)throws SQLException{
        try(PreparedStatement p=c.prepareStatement("INSERT INTO dbo.audit_logs(actor_user_id,action,entity_name,entity_id,ip_address) VALUES(?,?,?,?,?)")){
            p.setObject(1,actor,Types.BIGINT);p.setString(2,action);p.setString(3,entity);p.setObject(4,id,Types.BIGINT);
            p.setString(5,ip==null?null:ip.substring(0,Math.min(45,ip.length())));p.executeUpdate();
        }
    }
}
