package vn.goalazo.service;

import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.LongSupplier;

/** Cache only public read models, never authentication, registration state or responses. */
public final class PublicDataCache<T> {
    private static final AtomicLong GENERATION = new AtomicLong();
    private final long ttlNanos;
    private final int limit;
    private final LongSupplier clock;
    private final LinkedHashMap<Long, Entry<T>> entries = new LinkedHashMap<>(16, .75f, true);
    private record Entry<T>(T value, long created, long generation) {}
    @FunctionalInterface public interface Loader<T> { T load() throws SQLException; }

    public PublicDataCache(int ttlSeconds, int limit) {
        this(ttlSeconds, limit, System::nanoTime);
    }
    PublicDataCache(int ttlSeconds, int limit, LongSupplier clock) {
        if (ttlSeconds <= 0 || limit <= 0) throw new IllegalArgumentException();
        this.ttlNanos = TimeUnit.SECONDS.toNanos(ttlSeconds);
        this.limit = limit;
        this.clock = Objects.requireNonNull(clock);
    }

    public static void invalidateAll() { GENERATION.incrementAndGet(); }

    // Bounded cache per read model. Serialize misses in that model to avoid a DB stampede.
    // Invalidation is non-blocking; a load overlapping a write is not stored.
    public synchronized T get(long season, Loader<T> loader) throws SQLException {
        long generation = GENERATION.get();
        Entry<T> cached = entries.get(season);
        if (cached != null && cached.generation() == generation
            && clock.getAsLong() - cached.created() < ttlNanos) return cached.value();
        entries.remove(season);
        long started = clock.getAsLong();
        T value = Objects.requireNonNull(loader.load());
        if (GENERATION.get() == generation) {
            entries.put(season, new Entry<>(value, started, generation));
            while (entries.size() > limit) entries.remove(entries.keySet().iterator().next());
        }
        return value;
    }
}
