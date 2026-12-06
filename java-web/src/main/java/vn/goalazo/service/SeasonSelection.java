package vn.goalazo.service;

import vn.goalazo.model.SeasonOption;
import java.util.List;

public final class SeasonSelection {
    private SeasonSelection() {}
    public static Long select(String raw, List<SeasonOption> available) {
        if (raw == null || raw.isBlank()) return available.isEmpty() ? null : available.get(0).getId();
        final long id;
        try { id = Long.parseLong(raw); }
        catch (NumberFormatException e) { throw new IllegalArgumentException("Mã mùa giải không hợp lệ."); }
        if (id <= 0 || available.stream().noneMatch(option -> option.getId() == id)) {
            throw new IllegalArgumentException("Mùa giải không tồn tại hoặc chưa công bố.");
        }
        return id;
    }
}
