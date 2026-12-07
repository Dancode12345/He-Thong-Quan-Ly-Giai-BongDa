package vn.goalazo.tools;

import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.sql.*;
import java.util.*;
import vn.goalazo.config.Database;
import vn.goalazo.dao.system.AuthDao;
import vn.goalazo.security.PasswordHash;

/** Local, explicit first-admin setup. No web bootstrap, no default credentials. */
public final class BootstrapAdmin {
    private BootstrapAdmin(){}
    public static void main(String[] args)throws Exception {
        Path path=Path.of("config.local.properties");
        Properties local=new Properties();
        if(Files.isRegularFile(path))try(Reader reader=Files.newBufferedReader(path,StandardCharsets.UTF_8)){local.load(reader);}
        for(String key:List.of("FOOTBALL_DB_URL","FOOTBALL_DB_USER","FOOTBALL_DB_PASSWORD")){
            String value=local.getProperty(key);
            if(value!=null&&!value.isBlank()&&System.getProperty(key)==null)System.setProperty(key,value);
        }
        String username=System.getenv("FOOTBALL_BOOTSTRAP_USER");
        String email=System.getenv("FOOTBALL_BOOTSTRAP_EMAIL");
        String name=System.getenv("FOOTBALL_BOOTSTRAP_NAME");
        String password=System.getenv("FOOTBALL_BOOTSTRAP_PASSWORD");
        if(username==null||!username.matches("[A-Za-z0-9._-]{3,60}")||email==null||email.length()>190||!email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")||name==null||name.isBlank()||name.length()>150||!PasswordHash.acceptable(password)){
            throw new IllegalArgumentException("Invalid first-admin input. Username 3-60 ASCII characters; password 12-128 characters; valid email and name.");
        }
        String hash=PasswordHash.hash(password);
        try(Connection c=Database.open()){
            c.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);c.setAutoCommit(false);
            try{
                try(PreparedStatement p=c.prepareStatement("SELECT COUNT_BIG(*) FROM dbo.user_roles WITH (UPDLOCK,HOLDLOCK) WHERE role='super_admin'");ResultSet r=p.executeQuery()){
                    r.next();if(r.getLong(1)>0)throw new IllegalStateException("A super administrator already exists. No account was changed.");
                }
                long id;
                try(PreparedStatement p=c.prepareStatement("INSERT INTO dbo.users(username,email,full_name,password_hash) OUTPUT INSERTED.user_id VALUES(?,?,?,?)")){
                    p.setString(1,username.toLowerCase(Locale.ROOT));p.setNString(2,email);p.setNString(3,name);p.setString(4,hash);
                    try(ResultSet r=p.executeQuery()){if(!r.next())throw new SQLException("Missing inserted user");id=r.getLong(1);}
                }
                try(PreparedStatement p=c.prepareStatement("INSERT INTO dbo.user_roles(user_id,role) VALUES(?,'super_admin')")){p.setLong(1,id);p.executeUpdate();}
                AuthDao.audit(c,id,"BOOTSTRAP_ADMIN","users",id,"127.0.0.1");
                c.commit();System.out.println("Created first super administrator: "+username.toLowerCase(Locale.ROOT));
            }catch(SQLException|RuntimeException e){c.rollback();throw e;}
        }
    }
}
