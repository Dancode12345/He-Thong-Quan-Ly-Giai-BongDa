package vn.goalazo.service.fixtures;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import vn.goalazo.model.fixtures.GroupDrawTeam;
import vn.goalazo.model.fixtures.KnockoutMatchDraft;

public class KnockoutBracketGenerator {

    public List<KnockoutMatchDraft> generate(long seasonId, List<GroupDrawTeam> orderedQualifiedTeams) {
        if (seasonId <= 0) {
            throw new IllegalArgumentException("seasonId phải lớn hơn 0");
        }
        if (orderedQualifiedTeams == null) {
            throw new IllegalArgumentException("Danh sách đội vào vòng loại trực tiếp không được null");
        }

        int teamCount = orderedQualifiedTeams.size();
        if (teamCount != 2 && teamCount != 4 && teamCount != 8) {
            throw new IllegalArgumentException(
                    "Nhánh loại trực tiếp hiện chỉ hỗ trợ 2, 4 hoặc 8 đội (nhận được " + teamCount + " đội)");
        }

        Set<Long> seenIds = new HashSet<>();
        List<GroupDrawTeam> teams = new ArrayList<>(teamCount);
        for (GroupDrawTeam t : orderedQualifiedTeams) {
            if (t == null || t.getTeamId() <= 0) {
                throw new IllegalArgumentException("Thông tin đội bóng không hợp lệ");
            }
            if (t.getSeasonId() != seasonId) {
                throw new IllegalArgumentException("Đội ID " + t.getTeamId() + " không thuộc mùa giải " + seasonId);
            }
            if (t.getStatus() == null || !"approved".equalsIgnoreCase(t.getStatus().trim())) {
                throw new IllegalArgumentException("Đội ID " + t.getTeamId() + " chưa ở trạng thái approved");
            }
            if (!seenIds.add(t.getTeamId())) {
                throw new IllegalArgumentException("Danh sách đội bị trùng teamId: " + t.getTeamId());
            }
            teams.add(t);
        }

        List<String> stages = resolveStages(teamCount);
        int totalStages = stages.size();

        int[] stageStartIndices = new int[totalStages];
        int[] stageMatchCounts = new int[totalStages];
        int cursor = 0;
        for (int s = 0; s < totalStages; s++) {
            int count = teamCount >> (s + 1);
            stageStartIndices[s] = cursor;
            stageMatchCounts[s] = count;
            cursor += count;
        }

        List<KnockoutMatchDraft> drafts = new ArrayList<>(cursor);

        for (int s = 0; s < totalStages; s++) {
            String stage = stages.get(s);
            int roundNumber = s + 1;
            int matchCount = stageMatchCounts[s];
            int currentStart = stageStartIndices[s];

            for (int m = 0; m < matchCount; m++) {
                int tempIndex = currentStart + m;
                Long homeId = null;
                String homeName = null;
                Long awayId = null;
                String awayName = null;

                if (s == 0) {
                    GroupDrawTeam home = teams.get(m);
                    GroupDrawTeam away = teams.get(teamCount - 1 - m);
                    homeId = home.getTeamId();
                    homeName = home.getName();
                    awayId = away.getTeamId();
                    awayName = away.getName();
                }

                Integer nextTempIndex = null;
                String nextSlot = null;
                if (s + 1 < totalStages) {
                    int nextStart = stageStartIndices[s + 1];
                    nextTempIndex = nextStart + (m / 2);
                    nextSlot = (m % 2 == 0) ? "home" : "away";
                }

                drafts.add(new KnockoutMatchDraft(
                        tempIndex,
                        seasonId,
                        stage,
                        roundNumber,
                        m + 1,
                        homeId,
                        homeName,
                        awayId,
                        awayName,
                        nextTempIndex,
                        nextSlot));
            }
        }

        return drafts;
    }

    private List<String> resolveStages(int teamCount) {
        if (teamCount == 8) {
            return List.of("quarterfinal", "semifinal", "final");
        }
        if (teamCount == 4) {
            return List.of("semifinal", "final");
        }
        return List.of("final");
    }
}