package vn.goalazo.service;

import org.junit.jupiter.api.Test;
import java.sql.SQLException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import static org.junit.jupiter.api.Assertions.*;

class PublicDataCacheTest {
    @Test void reuseThenExpire() throws SQLException {
        AtomicLong now = new AtomicLong();
        AtomicInteger loads = new AtomicInteger();
        PublicDataCache<Integer> cache = new PublicDataCache<>(10, 2, now::get);
        assertEquals(1, cache.get(1L, loads::incrementAndGet).intValue());
        assertEquals(1, cache.get(1L, loads::incrementAndGet).intValue());
        now.set(TimeUnit.SECONDS.toNanos(10));
        assertEquals(2, cache.get(1L, loads::incrementAndGet).intValue());
    }
    @Test void invalidateAcrossCaches() throws SQLException {
        PublicDataCache<String> first = new PublicDataCache<>(10, 2, () -> 0L);
        PublicDataCache<String> second = new PublicDataCache<>(10, 2, () -> 0L);
        assertEquals("old", first.get(1L, () -> "old"));
        assertEquals("old", second.get(1L, () -> "old"));
        PublicDataCache.invalidateAll();
        assertEquals("new", first.get(1L, () -> "new"));
        assertEquals("new", second.get(1L, () -> "new"));
    }
    @Test void boundEntriesAndKeepRecentKeys() throws SQLException {
        PublicDataCache<String> cache = new PublicDataCache<>(10, 2, () -> 0L);
        cache.get(1L, () -> "one");
        cache.get(2L, () -> "two");
        cache.get(1L, () -> "changed");
        cache.get(3L, () -> "three");
        assertEquals("one", cache.get(1L, () -> "changed"));
        assertEquals("reloaded", cache.get(2L, () -> "reloaded"));
    }
    @Test void doNotCacheFailuresOrLoadsOverlappingAWrite() throws SQLException {
        PublicDataCache<String> cache = new PublicDataCache<>(10, 2, () -> 0L);
        assertThrows(SQLException.class, () -> cache.get(1L, () -> { throw new SQLException("test"); }));
        assertEquals("old", cache.get(1L, () -> { PublicDataCache.invalidateAll(); return "old"; }));
        assertEquals("fresh", cache.get(1L, () -> "fresh"));
    }
}
