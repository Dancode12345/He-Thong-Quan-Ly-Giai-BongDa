package vn.goalazo.service.fixtures;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import vn.goalazo.config.Database;
import vn.goalazo.dao.fixtures.GroupDao;
import vn.goalazo.model.fixtures.GroupItem;

public class GroupService {

    private final GroupDao groupDao = new GroupDao();

    public List<GroupItem> listBySeason(long seasonId) throws SQLException {
        if (seasonId <= 0) {
            throw new IllegalArgumentException("seasonId phải lớn hơn 0");
        }
        try (Connection conn = Database.open()) {
            return groupDao.findBySeasonId(conn, seasonId);
        }
    }

    public GroupItem createGroup(long seasonId, String code, String name, int sortOrder) throws SQLException {
        if (seasonId <= 0) {
            throw new IllegalArgumentException("seasonId phải lớn hơn 0");
        }
        String normalizedCode = normalizeCode(code);
        String normalizedName = normalizeName(name);
        validateSortOrder(sortOrder);

        try (Connection conn = Database.open()) {
            List<GroupItem> existingGroups = groupDao.findBySeasonId(conn, seasonId);
            ensureUniqueNameInSeason(existingGroups, normalizedName, null);
            ensureUniqueCode(existingGroups, normalizedCode, null);

            GroupItem item = new GroupItem();
            item.setSeasonId(seasonId);
            item.setCode(normalizedCode);
            item.setName(normalizedName);
            item.setSortOrder(sortOrder);
            item.setLocked(false);

            long id = groupDao.insert(conn, item);
            if (id <= 0) {
                throw new SQLException("Không tạo được bảng đấu mới");
            }
            return item;
        }
    }

    public boolean updateGroup(long seasonId, long groupId, String code, String name, int sortOrder, boolean locked)
            throws SQLException {
        if (seasonId <= 0 || groupId <= 0) {
            throw new IllegalArgumentException("seasonId và groupId phải lớn hơn 0");
        }
        String normalizedCode = normalizeCode(code);
        String normalizedName = normalizeName(name);
        validateSortOrder(sortOrder);

        try (Connection conn = Database.open()) {
            GroupItem existing = groupDao.findByIdAndSeason(conn, groupId, seasonId);
            if (existing == null) {
                throw new IllegalArgumentException("Không tìm thấy bảng đấu trong mùa giải này");
            }
            if (existing.isLocked() && locked) {
                throw new IllegalStateException("Bảng đấu đang bị khóa");
            }

            List<GroupItem> existingGroups = groupDao.findBySeasonId(conn, seasonId);
            ensureUniqueNameInSeason(existingGroups, normalizedName, groupId);
            ensureUniqueCode(existingGroups, normalizedCode, groupId);

            existing.setCode(normalizedCode);
            existing.setName(normalizedName);
            existing.setSortOrder(sortOrder);
            existing.setLocked(locked);
            return groupDao.updateInfo(conn, existing);
        }
    }

    private void ensureUniqueCode(List<GroupItem> groups,String code,Long exclude) {
        for(GroupItem g:groups) if((exclude==null||!exclude.equals(g.getGroupId()))&&code.equalsIgnoreCase(g.getCode())) throw new IllegalArgumentException("Mã bảng đã tồn tại: "+code);
    }

    private void ensureUniqueNameInSeason(List<GroupItem> groups, String targetName, Long excludeGroupId) {
        if (targetName == null) {
            return;
        }
        String normalizedTarget = targetName.toLowerCase(Locale.ROOT);
        for (GroupItem g : groups) {
            if (excludeGroupId != null && excludeGroupId.equals(g.getGroupId())) {
                continue;
            }
            if (g.getName() != null && g.getName().trim().toLowerCase(Locale.ROOT).equals(normalizedTarget)) {
                throw new IllegalArgumentException("Tên bảng đấu '" + targetName + "' đã tồn tại trong mùa giải này");
            }
        }
    }

    private String normalizeCode(String code) {
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("Mã bảng đấu không được để trống");
        }
        String trimmed = code.trim().toUpperCase(Locale.ROOT);
        if (trimmed.length() > 10) {
            throw new IllegalArgumentException("Mã bảng đấu tối đa 10 ký tự");
        }
        return trimmed;
    }

    private String normalizeName(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        String trimmed = name.trim();
        if (trimmed.length() > 80) {
            throw new IllegalArgumentException("Tên bảng đấu tối đa 80 ký tự");
        }
        return trimmed;
    }

    private void validateSortOrder(int sortOrder) {
        if (sortOrder < 0 || sortOrder > 65535) {
            throw new IllegalArgumentException("Thứ tự bảng đấu phải từ 0 đến 65535");
        }
    }
}
