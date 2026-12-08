
package vn.goalazo.controller.reports;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import vn.goalazo.dao.SeasonDao;
import vn.goalazo.dao.reports.ReportDao;
import vn.goalazo.model.SeasonOption;
import vn.goalazo.service.SeasonSelection;
import vn.goalazo.service.reports.ReportExportService;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;

@WebServlet(urlPatterns = {"/reports", "/reports/export"})
public final class ReportExportServlet extends HttpServlet {

    private final SeasonDao seasonDao = new SeasonDao();
    private final ReportDao reportDao = new ReportDao();

    @Override
    protected void doGet(
            HttpServletRequest req,
            HttpServletResponse resp)
            throws ServletException, IOException {

        try {
            List<SeasonOption> seasons = seasonDao.findPublic();

            Long selectedSeason = SeasonSelection.select(
                    req.getParameter("season"),
                    seasons);

            if ("/reports/export".equals(req.getServletPath())) {
                exportReport(req, resp, selectedSeason);
                return;
            }

            req.setAttribute("title","Báo cáo mùa giải");
            req.setAttribute("pagePath","/reports");
            req.setAttribute("seasons", seasons);
            req.setAttribute("selectedSeason", selectedSeason);

            req.getRequestDispatcher(
                    "/WEB-INF/views/report/index.jsp")
                    .forward(req, resp);

        } catch (IllegalArgumentException e) {
            resp.sendError(
                    HttpServletResponse.SC_BAD_REQUEST,
                    e.getMessage());

        } catch (SQLException e) {
            getServletContext().log(
                    "Report database query failed", e);

            resp.sendError(
                    HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                    "Không thể truy vấn dữ liệu báo cáo.");
        }
    }

    private void exportReport(
            HttpServletRequest req,
            HttpServletResponse resp,
            Long selectedSeason)
            throws SQLException, IOException {

        if (selectedSeason == null) {
            resp.sendError(
                    HttpServletResponse.SC_NOT_FOUND,
                    "Chưa có mùa giải để xuất báo cáo.");
            return;
        }

        String format = req.getParameter("format");

        if (!"xlsx".equalsIgnoreCase(format)
                && !"pdf".equalsIgnoreCase(format)) {
            resp.sendError(
                    HttpServletResponse.SC_BAD_REQUEST,
                    "Định dạng báo cáo không hợp lệ.");
            return;
        }

        ReportDao.Summary summary =
                reportDao.getSummary(selectedSeason);

        var matches = reportDao.getMatches(selectedSeason);
        var players = reportDao.getPlayerStatistics(selectedSeason);

        byte[] file;

        if ("xlsx".equalsIgnoreCase(format)) {
            file = ReportExportService.exportExcel(
                    summary, matches, players);

            resp.setContentType(
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

            resp.setHeader(
                    "Content-Disposition",
                    "attachment; filename=\"bao-cao-mua-giai.xlsx\"");

        } else {
            try (var font=getServletContext().getResourceAsStream("/WEB-INF/fonts/arial.ttf")) {
                if(font==null){resp.sendError(500,"Không tìm thấy font tạo PDF tiếng Việt.");return;}
                file = ReportExportService.exportPdf(summary, matches, players, font.readAllBytes());
            } catch (com.lowagie.text.DocumentException e) {
                getServletContext().log(
                        "Cannot generate PDF report", e);

                resp.sendError(
                        HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                        "Không thể tạo file PDF.");
                return;
            }

            resp.setContentType("application/pdf");

            resp.setHeader(
                    "Content-Disposition",
                    "attachment; filename=\"bao-cao-mua-giai.pdf\"");
        }

        resp.setHeader("Cache-Control","no-store");
        resp.setContentLength(file.length);
        resp.getOutputStream().write(file);
    }
}
