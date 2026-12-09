package vn.goalazo.dao.competitions;

import vn.goalazo.config.Database;
import vn.goalazo.dao.system.AuthDao;
import vn.goalazo.model.SeasonOption;
import java.sql.*;
import java.util.*;
import static vn.goalazo.service.competitions.CompetitionRules.*;

public final class RegistrationDao {
    // Shared predicate for public registration availability; expects seasons alias s.
    public static final String OPEN="s.status='scheduled' AND s.registration_closed=0 AND s.registration_online=1 AND s.is_published=1 AND s.is_demo=0";
    public List<SeasonOption> available()throws SQLException{
        try(Connection c=Database.open();PreparedStatement p=c.prepareStatement("SELECT s.season_id,CONCAT(c.name,N' — ',s.name) FROM dbo.seasons s JOIN dbo.competitions c ON c.competition_id=s.competition_id WHERE "+OPEN+" ORDER BY s.start_date,s.season_id")){
            p.setQueryTimeout(10);try(ResultSet q=p.executeQuery()){var list=new ArrayList<SeasonOption>();while(q.next())list.add(new SeasonOption(q.getLong(1),q.getString(2)));return list;}
        }
    }
    public boolean isOpen(long sid)throws SQLException{
        try(Connection c=Database.open();PreparedStatement p=c.prepareStatement("SELECT 1 FROM dbo.seasons s WHERE s.season_id=? AND "+OPEN)){
            p.setLong(1,sid);p.setQueryTimeout(5);try(ResultSet q=p.executeQuery()){return q.next();}
        }
    }
    public void submit(long sid,String raw,String ip)throws SQLException{
        String name=required(raw,150,"Tên đội");
        if(name.chars().anyMatch(Character::isISOControl))throw new IllegalArgumentException("Tên đội không hợp lệ.");
        try(Connection c=Database.open()){
            c.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);c.setAutoCommit(false);
            try{
                try(PreparedStatement p=c.prepareStatement("SELECT s.season_id FROM dbo.seasons s WITH (UPDLOCK,HOLDLOCK) WHERE s.season_id=? AND "+OPEN)){
                    p.setLong(1,sid);try(ResultSet q=p.executeQuery()){if(!q.next())throw new IllegalArgumentException("Giải đã đóng đăng ký hoặc chưa công bố.");}
                }
                try(PreparedStatement p=c.prepareStatement("SELECT COUNT(*) FROM dbo.teams WHERE season_id=?")){
                    p.setLong(1,sid);try(ResultSet q=p.executeQuery()){q.next();if(q.getInt(1)>=128)throw new IllegalArgumentException("Danh sách đăng ký đã đầy. Liên hệ ban tổ chức.");}
                }
                long tid;
                try(PreparedStatement p=c.prepareStatement("INSERT dbo.teams(season_id,name,status) OUTPUT INSERTED.team_id VALUES(?,?,'pending')")){
                    p.setLong(1,sid);p.setNString(2,name);try(ResultSet q=p.executeQuery()){q.next();tid=q.getLong(1);}
                }
                AuthDao.audit(c,null,"PUBLIC_TEAM_REGISTERED","teams",tid,ip);c.commit();
            }catch(SQLException|RuntimeException e){c.rollback();throw e;}
        }
    }
}
