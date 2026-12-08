package vn.goalazo.service.fixtures;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import vn.goalazo.model.fixtures.GroupDrawTeam;
import vn.goalazo.model.fixtures.RoundRobinMatchDraft;

public class RoundRobinScheduler {

    public List<RoundRobinMatchDraft> generate(
            long seasonId,
            Long groupId,
            List<GroupDrawTeam> approvedTeams,
            boolean doubleRoundRobin) {
        if (seasonId <= 0) {
            throw new IllegalArgumentException("seasonId phải lớn hơn 0");
        }
        if (approvedTeams == null || approvedTeams.size() < 2) {
            throw new IllegalArgumentException("Cần ít nhất 2 đội đã approved để sinh lịch vòng tròn");
        }

        Set<Long> seenTeamIds = new HashSet<>();
        List<GroupDrawTeam> teams = new ArrayList<>();
        for (GroupDrawTeam t : approvedTeams) {
            if (t == null || t.getTeamId() <= 0) {
                throw new IllegalArgumentException("Thông tin đội bóng không hợp lệ");
            }
            if (t.getSeasonId() != seasonId) {
                throw new IllegalArgumentException("Đội ID " + t.getTeamId() + " không thuộc mùa giải " + seasonId);
            }
            if (t.getStatus() == null || !"approved".equalsIgnoreCase(t.getStatus().trim())) {
                throw new IllegalArgumentException("Đội ID " + t.getTeamId() + " chưa ở trạng thái approved");
            }
            if (!seenTeamIds.add(t.getTeamId())) {
                throw new IllegalArgumentException("Danh sách đội bị trùng teamId: " + t.getTeamId());
            }
            teams.add(t);
        }

        String stage = (groupId != null) ? "group" : "roundrobin";
        boolean hasOddTeams = (teams.size() % 2 != 0);

        // Nếu số đội lẻ thì thêm phần tử null làm BYE (đội nghỉ mỗi vòng)
        List<GroupDrawTeam> pool = new ArrayList<>(teams);
        if (hasOddTeams) {
            pool.add(null);
        }

        int n = pool.size();
        int totalRoundsSingleLeg = n - 1;
        int matchesPerSlot = n / 2;

        List<RoundRobinMatchDraft> schedule = new ArrayList<>();
        List<GroupDrawTeam> rotating = new ArrayList<>(pool);

        // Lượt đi
        for (int roundIdx = 0; roundIdx < totalRoundsSingleLeg; roundIdx++) {
            int roundNumber = roundIdx + 1;
            int matchOrder = 1;

            for (int i = 0; i < matchesPerSlot; i++) {
                GroupDrawTeam teamA = rotating.get(i);
                GroupDrawTeam teamB = rotating.get(n - 1 - i);

                if (teamA == null || teamB == null) {
                    continue;
                }

                GroupDrawTeam home;
                GroupDrawTeam away;
                if (i == 0 && (roundIdx % 2 == 1)) {
                    home = teamB;
                    away = teamA;
                } else {
                    home = teamA;
                    away = teamB;
                }

                schedule.add(new RoundRobinMatchDraft(
                        seasonId,
                        groupId,
                        stage,
                        roundNumber,
                        matchOrder++,
                        home.getTeamId(),
                        home.getName(),
                        away.getTeamId(),
                        away.getName()));
            }

            // Giữ cố định phần tử đầu (index 0), xoay các phần tử còn lại theo chiều kim đồng hồ
            GroupDrawTeam last = rotating.remove(rotating.size() - 1);
            rotating.add(1, last);
        }

        // Lượt về (đảo sân nhà / sân khách, tiếp nối round_number)
        if (doubleRoundRobin) {
            int firstLegSize = schedule.size();
            for (int idx = 0; idx < firstLegSize; idx++) {
                RoundRobinMatchDraft firstLegMatch = schedule.get(idx);
                schedule.add(new RoundRobinMatchDraft(
                        seasonId,
                        groupId,
                        stage,
                        firstLegMatch.getRoundNumber() + totalRoundsSingleLeg,
                        firstLegMatch.getMatchOrderInRound(),
                        firstLegMatch.getAwayTeamId(),
                        firstLegMatch.getAwayTeamName(),
                        firstLegMatch.getHomeTeamId(),
                        firstLegMatch.getHomeTeamName()));
            }
        }

        return schedule;
    }
}