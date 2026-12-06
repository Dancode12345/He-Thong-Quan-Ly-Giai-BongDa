package vn.goalazo.controller.teams;

import jakarta.servlet.annotation.WebServlet;
import vn.goalazo.controller.BaseReadServlet;
import vn.goalazo.dao.teams.TeamDao;
import java.util.List;

@WebServlet("/teams")
public final class TeamServlet extends BaseReadServlet {
    public TeamServlet() {
        super("Đội bóng", "Các đội bóng đã được duyệt theo mùa giải.", List.of("Đội bóng", "Mã đội", "Bảng đấu", "Địa phương"), TeamDao.PUBLIC_LIST, true);
    }
}
