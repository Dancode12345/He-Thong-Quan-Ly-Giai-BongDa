package vn.goalazo.controller.news;

import jakarta.servlet.annotation.WebServlet;
import vn.goalazo.controller.BaseReadServlet;
import vn.goalazo.dao.news.NewsDao;
import java.util.List;

@WebServlet("/news")
public final class NewsServlet extends BaseReadServlet {
    public NewsServlet() {
        super("Tin tức", "Chỉ hiển thị bài đã công bố của mùa đã chọn. MOD-07 sẽ bổ sung quản lý và chi tiết bài.", List.of("Tiêu đề", "Loại", "Ngày đăng", "Nội dung"), NewsDao.PUBLIC_LIST, true);
    }
}
