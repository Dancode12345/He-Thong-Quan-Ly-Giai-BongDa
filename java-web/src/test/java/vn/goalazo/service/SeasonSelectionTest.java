package vn.goalazo.service;
import org.junit.jupiter.api.Test;
import vn.goalazo.model.SeasonOption;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

final class SeasonSelectionTest {
    private final List<SeasonOption> seasons=List.of(new SeasonOption(10,"Demo A"),new SeasonOption(20,"Demo B"));
    @Test void defaultSeason(){ assertEquals(10L,SeasonSelection.select(null,seasons)); }
    @Test void explicitSeason(){ assertEquals(20L,SeasonSelection.select("20",seasons)); }
    @Test void emptyDatabase(){ assertNull(SeasonSelection.select(null,List.of())); }
    @Test void invalidOrHiddenSeason(){ for(String raw:List.of("-1","0","99","abc","1 OR 1=1")) assertThrows(IllegalArgumentException.class,()->SeasonSelection.select(raw,seasons)); }
}
