package vn.goalazo.security;

import org.junit.jupiter.api.Test;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

final class SecurityTest {
    @Test void saltedHashAndVerification(){
        String password="LocalOnly-Example-123!";
        String hash=PasswordHash.hash(password);
        assertNotEquals(hash,PasswordHash.hash(password));
        assertTrue(PasswordHash.verify(password,hash));
        assertFalse(PasswordHash.verify(password+"x",hash));
        assertFalse(PasswordHash.verify(password,"malformed"));
        assertFalse(PasswordHash.verify(password,null));
        assertThrows(IllegalArgumentException.class,()->PasswordHash.hash("short"));
    }
    @Test void scopedRoles(){
        Viewer v=new Viewer(1,"coach","Coach","stamp",List.of(new Viewer.Grant(2,"coach",10L,20L)));
        assertTrue(v.allows(10,20L,Set.of("coach")));
        assertFalse(v.allows(10,21L,Set.of("coach")));
        assertFalse(v.allows(11,20L,Set.of("coach")));
        assertFalse(v.allows(10,null,Set.of("coach")));
        assertFalse(v.allows(10,20L,Set.of("admin")));
        assertFalse(v.isSuperAdmin());
        Viewer admin=new Viewer(2,"admin","Admin","stamp",List.of(new Viewer.Grant(3,"admin",10L,null)));
        assertTrue(admin.allows(10,20L,Set.of("admin")));
        assertFalse(admin.allows(11,20L,Set.of("admin")));
        Viewer root=new Viewer(3,"root","Root","stamp",List.of(new Viewer.Grant(4,"super_admin",null,null)));
        assertTrue(root.isSuperAdmin());
        assertTrue(root.allows(10,20L,Set.of("admin")));
    }
    @Test void attemptLimit(){
        AttemptLimiter l=new AttemptLimiter(Clock.fixed(Instant.EPOCH,ZoneOffset.UTC));
        for(int i=0;i<8;i++)assertTrue(l.allow("test","127.0.0.1"));
        assertFalse(l.allow("test","127.0.0.2"));
        assertTrue(l.allow("other","127.0.0.1"));
    }
}
