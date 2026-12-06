package vn.goalazo.controller.statistics;

import jakarta.servlet.annotation.WebServlet;
import vn.goalazo.controller.BaseReadServlet;
import vn.goalazo.dao.statistics.StatisticsDao;
import java.util.List;

@WebServlet("/statistics")
public final class StatisticsServlet extends BaseReadServlet {
    public StatisticsServlet() {
        super("Thống kê cầu thủ", "Bản đọc dữ liệu sự kiện hợp lệ ở các trận đã kết thúc, chưa phải bảng xếp hạng chính thức.", List.of("Cầu thủ", "Đội bóng", "Bàn thắng", "Kiến tạo"), StatisticsDao.PUBLIC_LIST, true);
    }
}
