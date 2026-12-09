package vn.goalazo.service.fixtures;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import vn.goalazo.config.Database;
import vn.goalazo.dao.fixtures.GroupDao;
import vn.goalazo.dao.fixtures.GroupDrawDao;
import vn.goalazo.model.fixtures.GroupDrawTeam;
import vn.goalazo.model.fixtures.GroupItem;

public class GroupDrawService {

    private final GroupDao groupDao = new GroupDao();
    private final GroupDrawDao groupDrawDao = new GroupDrawDao();
    private final Random random = new Random();

    public List<GroupDrawTeam> listApprovedTeams(long seasonId) throws SQLException {
        if (seasonId <= 0) {
            throw new IllegalArgumentException("seasonId phải lớn hơn 0");
        }
        try (Connection conn = Database.open()) {
            return groupDrawDao.findApprovedTeamsBySeason(conn, seasonId);
        }
    }

    /**
     * Trả danh sách đội approved đã gán sẵn seedPot để hiển thị lên giao diện.
     * Nếu có customPots thì ưu tiên Pot người dùng chọn; nếu không có thì chia đều theo potCount.
     */
    public List<GroupDrawTeam> listApprovedTeamsWithPots(long seasonId, int potCount, Map<Long, Integer> customPots)
            throws SQLException {
        List<GroupDrawTeam> teams = listApprovedTeams(seasonId);
        if (teams.isEmpty()) {
            return teams;
        }

        int effectivePots = (potCount <= 1) ? 1 : Math.min(potCount, teams.size());
        int baseSize = teams.size() / effectivePots;
        int remainder = teams.size() % effectivePots;

        Map<Long, Integer> autoPots = new HashMap<>();
        int cursor = 0;
        for (int p = 0; p < effectivePots; p++) {
            int size = baseSize + (p < remainder ? 1 : 0);
            for (int k = 0; k < size; k++) {
                autoPots.put(teams.get(cursor++).getTeamId(), p + 1);
            }
        }

        for (GroupDrawTeam t : teams) {
            Integer chosen = (customPots != null) ? customPots.get(t.getTeamId()) : null;
            if (chosen != null && chosen >= 1 && chosen <= effectivePots) {
                t.setSeedPot(chosen);
            } else {
                t.setSeedPot(autoPots.getOrDefault(t.getTeamId(), 1));
            }
        }
        return teams;
    }

    /**
     * Bốc thăm chia đều các đội đã duyệt vào các bảng đấu chưa khóa của mùa giải.
     * Ưu tiên Pot thủ công theo từng teamId nếu có; nếu không có thì tự chia theo potCount (1..4).
     */
    public int drawGroupsAutomatically(long seasonId, int potCount, Map<Long, Integer> customPots)
            throws SQLException {
        if (seasonId <= 0) {
            throw new IllegalArgumentException("seasonId phải lớn hơn 0");
        }
        if (potCount < 1 || potCount > 4) {
            throw new IllegalArgumentException("Số nhóm hạt giống (Pot) phải từ 1 đến 4");
        }

        try (Connection conn = Database.open()) {
            List<GroupItem> allGroups = groupDao.findBySeasonId(conn, seasonId);
            List<GroupItem> openGroups = new ArrayList<>();
            for (GroupItem g : allGroups) {
                if (!g.isLocked()) {
                    openGroups.add(g);
                }
            }
            if (openGroups.isEmpty()) {
                throw new IllegalStateException("Không có bảng đấu nào đang mở khóa để bốc thăm");
            }

            List<GroupDrawTeam> approvedTeams = groupDrawDao.findApprovedTeamsBySeason(conn, seasonId);
            if (approvedTeams.isEmpty()) {
                throw new IllegalStateException("Mùa giải chưa có đội bóng nào ở trạng thái approved");
            }

            List<GroupDrawTeam> movableTeams = new ArrayList<>();
            for (GroupDrawTeam team : approvedTeams) {
                if (team.getGroupId() != null && isGroupLocked(allGroups, team.getGroupId())) {
                    continue;
                }
                movableTeams.add(team);
            }
            if (movableTeams.isEmpty()) {
                throw new IllegalStateException("Tất cả đội đều đang nằm trong bảng bị khóa");
            }

            List<GroupDrawTeam> orderedTeams = orderTeamsByPotsAndShuffle(movableTeams, potCount, customPots);

            boolean previousAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                int assignedCount = 0;
                for (int i = 0; i < orderedTeams.size(); i++) {
                    GroupDrawTeam team = orderedTeams.get(i);
                    GroupItem targetGroup = openGroups.get(i % openGroups.size());
                    boolean updated = groupDrawDao.updateTeamGroup(conn, seasonId, team.getTeamId(), targetGroup.getGroupId());
                    if (!updated) {
                        throw new SQLException("Không thể cập nhật bảng cho đội ID " + team.getTeamId());
                    }
                    assignedCount++;
                }
                conn.commit();
                return assignedCount;
            } catch (Exception ex) {
                conn.rollback();
                if (ex instanceof SQLException sqlEx) {
                    throw sqlEx;
                }
                if (ex instanceof RuntimeException rtEx) {
                    throw rtEx;
                }
                throw new SQLException("Lỗi khi thực hiện bốc thăm chia bảng", ex);
            } finally {
                conn.setAutoCommit(previousAutoCommit);
            }
        }
    }

    /**
     * Lưu gán bảng thủ công cho danh sách đội đã duyệt (groupId có thể null để gỡ khỏi bảng).
     */
    public int assignGroupsManually(long seasonId, Map<Long, Long> groupIdByTeamId) throws SQLException {
        if (seasonId <= 0) {
            throw new IllegalArgumentException("seasonId phải lớn hơn 0");
        }
        if (groupIdByTeamId == null || groupIdByTeamId.isEmpty()) {
            throw new IllegalArgumentException("Chưa có dữ liệu phân bảng để lưu");
        }

        try (Connection conn = Database.open()) {
            List<GroupItem> allGroups = groupDao.findBySeasonId(conn, seasonId);
            Set<Long> validGroupIds = new HashSet<>();
            Set<Long> lockedGroupIds = new HashSet<>();
            for (GroupItem g : allGroups) {
                validGroupIds.add(g.getGroupId());
                if (g.isLocked()) {
                    lockedGroupIds.add(g.getGroupId());
                }
            }

            List<GroupDrawTeam> approvedTeams = groupDrawDao.findApprovedTeamsBySeason(conn, seasonId);
            Map<Long, GroupDrawTeam> approvedMap = new HashMap<>();
            for (GroupDrawTeam t : approvedTeams) {
                approvedMap.put(t.getTeamId(), t);
            }

            boolean previousAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                int updatedCount = 0;
                for (Map.Entry<Long, Long> entry : groupIdByTeamId.entrySet()) {
                    Long teamId = entry.getKey();
                    Long targetGroupId = entry.getValue();

                    if (teamId == null || teamId <= 0) {
                        throw new IllegalArgumentException("teamId không hợp lệ");
                    }
                    GroupDrawTeam currentTeam = approvedMap.get(teamId);
                    if (currentTeam == null) {
                        throw new IllegalArgumentException("Đội ID " + teamId + " không tồn tại hoặc chưa được duyệt (approved) trong mùa giải");
                    }
                    if (currentTeam.getGroupId() != null && lockedGroupIds.contains(currentTeam.getGroupId())) {
                        throw new IllegalStateException("Đội '" + currentTeam.getName() + "' đang thuộc bảng bị khóa");
                    }
                    if (targetGroupId != null) {
                        if (!validGroupIds.contains(targetGroupId)) {
                            throw new IllegalArgumentException("Bảng đấu ID " + targetGroupId + " không thuộc mùa giải này");
                        }
                        if (lockedGroupIds.contains(targetGroupId)) {
                            throw new IllegalStateException("Bảng đấu ID " + targetGroupId + " đang bị khóa");
                        }
                    }

                    boolean ok = groupDrawDao.updateTeamGroup(conn, seasonId, teamId, targetGroupId);
                    if (!ok) {
                        throw new SQLException("Cập nhật bảng thất bại cho đội ID " + teamId);
                    }
                    updatedCount++;
                }
                conn.commit();
                return updatedCount;
            } catch (Exception ex) {
                conn.rollback();
                if (ex instanceof SQLException sqlEx) {
                    throw sqlEx;
                }
                if (ex instanceof RuntimeException rtEx) {
                    throw rtEx;
                }
                throw new SQLException("Lỗi khi lưu phân bảng thủ công", ex);
            } finally {
                conn.setAutoCommit(previousAutoCommit);
            }
        }
    }

    private List<GroupDrawTeam> orderTeamsByPotsAndShuffle(
            List<GroupDrawTeam> teams, int potCount, Map<Long, Integer> customPots) {
        boolean hasCustomPot = customPots != null && !customPots.isEmpty();
        Map<Integer, List<GroupDrawTeam>> pots = new HashMap<>();

        if (hasCustomPot) {
            for (GroupDrawTeam t : teams) {
                int pot = customPots.getOrDefault(t.getTeamId(), 1);
                if (pot < 1 || pot > potCount) {
                    pot = 1;
                }
                t.setSeedPot(pot);
                pots.computeIfAbsent(pot, k -> new ArrayList<>()).add(t);
            }
        } else {
            int effectivePots = (potCount <= 1) ? 1 : Math.min(potCount, teams.size());
            int baseSize = teams.size() / effectivePots;
            int remainder = teams.size() % effectivePots;
            int cursor = 0;
            for (int p = 0; p < effectivePots; p++) {
                int size = baseSize + (p < remainder ? 1 : 0);
                for (int k = 0; k < size; k++) {
                    GroupDrawTeam t = teams.get(cursor++);
                    t.setSeedPot(p + 1);
                    pots.computeIfAbsent(p + 1, x -> new ArrayList<>()).add(t);
                }
            }
        }

        List<Integer> sortedPotNumbers = new ArrayList<>(pots.keySet());
        Collections.sort(sortedPotNumbers);

        List<GroupDrawTeam> result = new ArrayList<>(teams.size());
        for (Integer potNumber : sortedPotNumbers) {
            List<GroupDrawTeam> bucket = pots.get(potNumber);
            Collections.shuffle(bucket, random);
            result.addAll(bucket);
        }
        return result;
    }

    private boolean isGroupLocked(List<GroupItem> groups, long groupId) {
        for (GroupItem g : groups) {
            if (g.getGroupId() == groupId) {
                return g.isLocked();
            }
        }
        return false;
    }
}
