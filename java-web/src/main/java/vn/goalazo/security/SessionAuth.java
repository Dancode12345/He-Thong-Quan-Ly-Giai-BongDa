package vn.goalazo.security;
import jakarta.servlet.http.*;
import java.security.*;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

public final class SessionAuth {
    public static final String USER="football.viewer",CSRF="football.csrf";
    private static final SecureRandom RANDOM=new SecureRandom();
    private SessionAuth(){}
    public static Viewer current(HttpServletRequest req){
        Object v=req.getAttribute("viewer");return v instanceof Viewer user?user:null;
    }
    public static Viewer cached(HttpServletRequest req){
        HttpSession s=req.getSession(false);
        Object v=s==null?null:s.getAttribute(USER);return v instanceof Viewer user?user:null;
    }
    public static String token(HttpSession s){
        synchronized(s){
            Object old=s.getAttribute(CSRF);if(old instanceof String t)return t;
            byte[] bytes=new byte[32];RANDOM.nextBytes(bytes);
            String t=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);s.setAttribute(CSRF,t);return t;
        }
    }
    public static boolean valid(HttpServletRequest r){
        HttpSession s=r.getSession(false);String submitted=r.getParameter("csrf");
        if(s==null||submitted==null||submitted.length()!=43)return false;
        Object expected=s.getAttribute(CSRF);
        return expected instanceof String t && MessageDigest.isEqual(t.getBytes(StandardCharsets.US_ASCII),submitted.getBytes(StandardCharsets.US_ASCII));
    }
    public static void start(HttpServletRequest req,Viewer v){
        HttpSession old=req.getSession(false);if(old!=null)old.invalidate();
        HttpSession session=req.getSession(true);session.setAttribute(USER,v);token(session);
    }
    public static void end(HttpServletRequest req){HttpSession s=req.getSession(false);if(s!=null)s.invalidate();}
}
