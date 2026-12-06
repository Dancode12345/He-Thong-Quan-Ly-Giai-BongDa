package vn.goalazo.controller.teams;

import jakarta.servlet.annotation.WebServlet;
import vn.goalazo.controller.BaseReadServlet;
import vn.goalazo.dao.teams.TeamDao;
import java.util.List;

@WebServlet("/teams")
public final class TeamServlet extends BaseReadServlet {
    public TeamServlet() {
        super("Đội bóng", "Danh sách đội đã được duyệt theo mùa giải. MOD-02/03 sẽ bổ sung hồ sơ đội và cầu thủ.", List.of("Đội bóng", "Mã đội", "Bảng đấu", "Địa phương"), TeamDao.PUBLIC_LIST, true);
    }
}
