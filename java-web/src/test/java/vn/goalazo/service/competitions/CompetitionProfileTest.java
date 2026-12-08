package vn.goalazo.service.competitions;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
final class CompetitionProfileTest{
    private Map<String,String[]> profile(){
        Map<String,String[]> p=new HashMap<>();
        Map.of("type","football_7","players","7","ageCategory","under","ageLimit","18","division","open","audience","student","rosterLimit","20").forEach((k,v)->p.put(k,new String[]{v}));
        return p;
    }
    @Test void sevenASide(){var p=CompetitionProfile.parse(profile());assertEquals(7,p.playersPerSide());assertEquals(18,p.ageLimit());assertTrue(p.json().contains("\"rosterLimit\":20"));}
    @Test void incorrectNumber(){var p=profile();p.put("players",new String[]{"5"});assertThrows(IllegalArgumentException.class,()->CompetitionProfile.parse(p));}
    @Test void tooSmallRoster(){var p=profile();p.put("rosterLimit",new String[]{"3"});assertThrows(IllegalArgumentException.class,()->CompetitionProfile.parse(p));}
}
