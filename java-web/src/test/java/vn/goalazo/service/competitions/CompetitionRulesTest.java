package vn.goalazo.service.competitions;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
final class CompetitionRulesTest {
 @Test void validSeason(){var s=CompetitionRules.season("Mùa 2027","2027-01-01","2027-02-01","groups","7","3","1","0","standard");assertEquals(7,s.players());assertEquals(3,s.win());}
 @Test void invalidSeason(){assertThrows(IllegalArgumentException.class,()->CompetitionRules.season("Mùa","2027-02-01","2027-01-01","groups","7","3","1","0","standard"));assertThrows(IllegalArgumentException.class,()->CompetitionRules.season("Mùa","2027-01-01","","groups","7","0","1","0","standard"));}
 @Test void transitions(){assertTrue(CompetitionRules.transition("draft","scheduled",0,0,0));assertFalse(CompetitionRules.transition("ongoing","finished",2,1,1));assertTrue(CompetitionRules.transition("ongoing","finished",2,0,2));}
 @Test void venueHours(){assertTrue(CompetitionRules.hours("06:00","22:00").contains("22:00"));assertThrows(IllegalArgumentException.class,()->CompetitionRules.hours("22:00","06:00"));}
}
