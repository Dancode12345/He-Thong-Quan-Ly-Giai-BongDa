package vn.goalazo.controller.results;

import jakarta.servlet.annotation.WebServlet;
import vn.goalazo.controller.BaseReadServlet;
import vn.goalazo.dao.results.ResultDao;
import java.util.List;

@WebServlet("/results")
public final class ResultServlet extends BaseReadServlet {
    public ResultServlet() {
        super("Kết quả thi đấu", "Kết quả demo đọc từ MySQL. Biên bản, phê duyệt và BXH đầy đủ do MOD-05 triển khai.", List.of("Đội nhà", "Tỷ số", "Đội khách", "Vòng", "Loại kết quả"), ResultDao.PUBLIC_LIST, true);
    }
}
