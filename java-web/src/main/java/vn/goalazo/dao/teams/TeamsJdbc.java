package vn.goalazo.dao.teams;

import vn.goalazo.config.Database;
import java.sql.*;

/** Share one connection for the complete teams use case; nested DAO calls never commit independently. */
public final class TeamsJdbc {
    private TeamsJdbc(){}
    private static final ThreadLocal<Connection> CURRENT=new ThreadLocal<>();
    @FunctionalInterface public interface Work<T>{T run() throws SQLException;}
    public static <T> T join(Connection c,Work<T> work)throws SQLException{
        if(CURRENT.get()!=null)throw new IllegalStateException("Nested teams transaction");
        CURRENT.set(c);
        try{return work.run();}finally{CURRENT.remove();}
    }
    public static Lease open()throws SQLException{
        Connection c=CURRENT.get();
        return c==null?new Lease(Database.open(),true):new Lease(c,false);
    }
    public record Lease(Connection connection,boolean owned) implements AutoCloseable{
        @Override public void close()throws SQLException{if(owned)connection.close();}
    }
}
