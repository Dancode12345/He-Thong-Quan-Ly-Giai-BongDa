package vn.goalazo.service.fixtures;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import vn.goalazo.config.Database;
import vn.goalazo.dao.fixtures.GroupDao;
import vn.goalazo.dao.fixtures.RoundRobinMatchDao;
import vn.goalazo.model.fixtures.GroupDrawTeam;
import vn.goalazo.model.fixtures.GroupItem;
import vn.goalazo.model.fixtures.RoundRobinMatchDraft;

public class RoundRobinMatchService {

    private final GroupDao groupDao = new GroupDao();
    private final RoundRobinMatchDao matchDao = new RoundRobinMatchDao();
    private final RoundRobinScheduler scheduler = new RoundRobinScheduler();

    public List<GroupItem> listGroupsBySeason(long seasonId) throws SQLException {
        if (seasonId <= 0) {
            throw new IllegalArgumentException("seasonId phải lớn hơn 0");
        }
        try (Connection conn = Database.open()) {
            return groupDao.findBySeasonId(conn, seasonId);
        }
    }

    public List<GroupDrawTeam> listEligibleTeams(long seasonId, Long groupId) throws SQLException {
        if (seasonId <= 0) {
            throw new IllegalArgumentException("seasonId phải lớn hơn 0");
        }
        try (Connection conn = Database.open()) {
            if (groupId != null && groupDao.findByIdAndSeason(conn, groupId, seasonId) == null) throw new IllegalArgumentException("Bảng đấu không thuộc mùa giải");
            return matchDao.findApprovedTeams(conn, seasonId, groupId);
        }
    }

    public List<RoundRobinMatchDraft> previewSchedule(
            long seasonId, Long groupId, boolean doubleRoundRobin) throws SQLException {
        List<GroupDrawTeam> teams = listEligibleTeams(seasonId, groupId);
        return scheduler.generate(seasonId, groupId, teams, doubleRoundRobin);
    }

    public int generateAndSaveMatches(
            long seasonId, Long groupId, boolean doubleRoundRobin) throws SQLException {
        if (seasonId <= 0) {
            throw new IllegalArgumentException("seasonId phải lớn hơn 0");
        }

        String stage = (groupId != null) ? "group" : "roundrobin";

        try (Connection conn = Database.open()) {
            int existingCount = matchDao.countExistingMatches(conn, seasonId, groupId, stage);
            if (existingCount > 0) {
                throw new IllegalStateException(
                        "Đã tồn tại " + existingCount + " trận đấu cho phạm vi này (stage=" + stage + "). Vui lòng xóa lịch cũ trước khi sinh lại.");
            }

            if (groupId != null && groupDao.findByIdAndSeason(conn, groupId, seasonId) == null) throw new IllegalArgumentException("Bảng đấu không thuộc mùa giải");
            List<GroupDrawTeam> approvedTeams = matchDao.findApprovedTeams(conn, seasonId, groupId);
            List<RoundRobinMatchDraft> drafts = scheduler.generate(seasonId, groupId, approvedTeams, doubleRoundRobin);

            boolean previousAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                int inserted = matchDao.insertMatchesBatch(conn, drafts);
                if (inserted != drafts.size()) {
                    throw new SQLException("Số trận lưu vào DB (" + inserted + ") không khớp số trận dự kiến (" + drafts.size() + ")");
                }
                conn.commit();
                return inserted;
            } catch (Exception ex) {
                conn.rollback();
                if (ex instanceof SQLException sqlEx) {
                    throw sqlEx;
                }
                if (ex instanceof RuntimeException rtEx) {
                    throw rtEx;
                }
                throw new SQLException("Lỗi khi lưu lịch thi đấu vòng tròn", ex);
            } finally {
                conn.setAutoCommit(previousAutoCommit);
            }
        }
    }
}
