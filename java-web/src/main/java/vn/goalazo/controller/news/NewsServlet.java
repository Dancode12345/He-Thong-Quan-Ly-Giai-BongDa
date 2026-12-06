package vn.goalazo.controller.news;

import jakarta.servlet.annotation.WebServlet;
import vn.goalazo.controller.BaseReadServlet;
import vn.goalazo.dao.news.NewsDao;
import java.util.List;

@WebServlet("/news")
public final class NewsServlet extends BaseReadServlet {
    public NewsServlet() {
        super("Tin tức", "Tin tức và thông báo đã công bố của mùa giải.", List.of("Tiêu đề", "Loại", "Ngày đăng", "Nội dung"), NewsDao.PUBLIC_LIST, true);
    }
}
