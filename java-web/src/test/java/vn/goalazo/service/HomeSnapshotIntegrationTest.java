package vn.goalazo.service;

import org.junit.jupiter.api.Test;
import vn.goalazo.config.Database;
import vn.goalazo.dao.SeasonDao;
import vn.goalazo.dao.ReadDao;
import vn.goalazo.dao.home.HomeDao;
import vn.goalazo.dao.statistics.StatisticsDao;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

final class HomeSnapshotIntegrationTest {
    @Test void batchedResultsMatchIndividualQueries() throws Exception {
        assumeTrue("true".equalsIgnoreCase(System.getenv("FOOTBALL_TEST_SQL")), "Opt-in SQL Server integration test");
        try {
            var seasons = new SeasonDao().findPublic();
            assertFalse(seasons.isEmpty(), "Use a test database with a published non-demo season");
            var dao = new HomeDao();
            for (var season : seasons) {
                long id = season.getId();
                var result = dao.snapshot(id);
                assertEquals(dao.seasonInfo(id), result.seasonInfo());
                assertEquals(dao.summary(id), result.summary());
                assertEquals(dao.clubs(id), result.clubs());
                assertEquals(dao.featured(id), result.featured());
                assertEquals(dao.news(id), result.news());
                assertEquals(new ReadDao().select(StatisticsDao.PUBLIC_LIST,id).stream().limit(3).toList(), result.scorers());
            }
        } finally {
            Database.closePool();
        }
    }
}
