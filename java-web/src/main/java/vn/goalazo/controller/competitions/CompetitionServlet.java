package vn.goalazo.controller.competitions;

import jakarta.servlet.annotation.WebServlet;
import vn.goalazo.controller.BaseReadServlet;
import vn.goalazo.dao.competitions.CompetitionDao;
import java.util.List;

@WebServlet("/competitions")
public final class CompetitionServlet extends BaseReadServlet {
    public CompetitionServlet() {
        super("Giải đấu và mùa giải", "Danh sách mùa giải đã công bố. MOD-01 sẽ bổ sung tạo giải, điều lệ và cấu hình.", List.of("Giải đấu", "Mùa giải", "Thể thức", "Số cầu thủ", "Trạng thái"), CompetitionDao.PUBLIC_LIST, false);
    }
}
