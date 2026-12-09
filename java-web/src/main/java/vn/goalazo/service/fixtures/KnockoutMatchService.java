package vn.goalazo.service.fixtures;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import vn.goalazo.config.Database;
import vn.goalazo.dao.fixtures.KnockoutMatchDao;
import vn.goalazo.model.fixtures.GroupDrawTeam;
import vn.goalazo.model.fixtures.KnockoutMatchDraft;

public class KnockoutMatchService {

    private final KnockoutMatchDao matchDao = new KnockoutMatchDao();
    private final KnockoutBracketGenerator generator = new KnockoutBracketGenerator();

    public List<GroupDrawTeam> listApprovedTeams(long seasonId) throws SQLException {
        if (seasonId <= 0) {
            throw new IllegalArgumentException("seasonId phải lớn hơn 0");
        }
        try (Connection conn = Database.open()) {
            return matchDao.findApprovedTeamsBySeason(conn, seasonId);
        }
    }

    public List<GroupDrawTeam> resolveSelectedTeams(long seasonId, List<Long> orderedTeamIds) throws SQLException {
        if (orderedTeamIds == null || orderedTeamIds.isEmpty()) {
            return List.of();
        }
        List<GroupDrawTeam> allApproved = listApprovedTeams(seasonId);
        Map<Long, GroupDrawTeam> byId = new HashMap<>();
        for (GroupDrawTeam t : allApproved) {
            byId.put(t.getTeamId(), t);
        }

        List<GroupDrawTeam> selected = new ArrayList<>(orderedTeamIds.size());
        for (Long id : orderedTeamIds) {
            if (id == null || id <= 0) {
                continue;
            }
            GroupDrawTeam team = byId.get(id);
            if (team == null) {
                throw new IllegalArgumentException("Đội ID " + id + " không tồn tại hoặc chưa ở trạng thái approved trong mùa giải " + seasonId);
            }
            selected.add(team);
        }
        return selected;
    }

    public List<KnockoutMatchDraft> previewBracket(long seasonId, List<Long> orderedTeamIds) throws SQLException {
        List<GroupDrawTeam> selected = resolveSelectedTeams(seasonId, orderedTeamIds);
        return generator.generate(seasonId, selected);
    }

    public int generateAndSaveBracket(long seasonId, List<Long> orderedTeamIds) throws SQLException {
        if (seasonId <= 0) {
            throw new IllegalArgumentException("seasonId phải lớn hơn 0");
        }

        List<GroupDrawTeam> selectedTeams = resolveSelectedTeams(seasonId, orderedTeamIds);
        List<KnockoutMatchDraft> drafts = generator.generate(seasonId, selectedTeams);

        try (Connection conn = Database.open()) {
            int existingCount = matchDao.countExistingKnockoutMatches(conn, seasonId);
            if (existingCount > 0) {
                throw new IllegalStateException(
                        "Mùa giải này đã có " + existingCount + " trận vòng loại trực tiếp. Vui lòng xóa lịch knock-out cũ trước khi sinh lại.");
            }

            boolean previousAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                Map<Integer, Long> insertedIdByTempIndex = new HashMap<>();
                for (KnockoutMatchDraft draft : drafts) {
                    long matchId = matchDao.insertMatch(conn, draft);
                    insertedIdByTempIndex.put(draft.getTempIndex(), matchId);
                }

                for (KnockoutMatchDraft draft : drafts) {
                    if (draft.getNextTempIndex() != null && draft.getNextSlot() != null) {
                        Long currentMatchId = insertedIdByTempIndex.get(draft.getTempIndex());
                        Long nextMatchId = insertedIdByTempIndex.get(draft.getNextTempIndex());
                        if (currentMatchId != null && nextMatchId != null) {
                            matchDao.updateNextMatchLink(conn, seasonId, currentMatchId, nextMatchId, draft.getNextSlot());
                        }
                    }
                }

                conn.commit();
                return drafts.size();
            } catch (Exception ex) {
                conn.rollback();
                if (ex instanceof SQLException sqlEx) {
                    throw sqlEx;
                }
                if (ex instanceof RuntimeException rtEx) {
                    throw rtEx;
                }
                throw new SQLException("Lỗi khi lưu nhánh loại trực tiếp", ex);
            } finally {
                conn.setAutoCommit(previousAutoCommit);
            }
        }
    }
}