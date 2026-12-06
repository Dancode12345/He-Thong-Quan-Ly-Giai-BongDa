package vn.goalazo.controller.fixtures;

import jakarta.servlet.annotation.WebServlet;
import vn.goalazo.controller.BaseReadServlet;
import vn.goalazo.dao.fixtures.FixtureDao;
import java.util.List;

@WebServlet("/fixtures")
public final class FixtureServlet extends BaseReadServlet {
    public FixtureServlet() {
        super("Lịch thi đấu", "Lịch đọc từ MySQL. MOD-04 sẽ bổ sung chia bảng, sinh lịch và phân công trọng tài.", List.of("Vòng", "Đội nhà", "Đội khách", "Thời gian", "Sân", "Trạng thái"), FixtureDao.PUBLIC_LIST, true);
    }
}
