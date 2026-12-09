package vn.goalazo.results;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertTrue;
final class OfflineModuleTest {
    @Test void eightModuleRules(){assertTrue(OfflineModuleChecks.run()>=35);}
}
