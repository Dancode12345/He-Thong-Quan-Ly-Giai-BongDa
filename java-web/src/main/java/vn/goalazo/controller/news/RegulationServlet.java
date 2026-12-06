package vn.goalazo.controller.news;

import jakarta.servlet.annotation.WebServlet;
import vn.goalazo.controller.BaseReadServlet;
import vn.goalazo.dao.news.RegulationDao;
import java.util.List;

@WebServlet("/regulations")
public final class RegulationServlet extends BaseReadServlet {
    public RegulationServlet() {
        super("Điều lệ", "Điều lệ và văn bản đã công bố của mùa giải.", List.of("Văn bản", "Phiên bản", "Hiệu lực", "Nội dung"), RegulationDao.PUBLIC_LIST, true);
    }
}
