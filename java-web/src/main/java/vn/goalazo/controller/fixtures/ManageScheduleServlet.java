package vn.goalazo.controller.fixtures;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import vn.goalazo.model.fixtures.ScheduleMatchItem;
import vn.goalazo.service.fixtures.ScheduleMatchService;

@WebServlet(name = "ManageScheduleServlet", urlPatterns = {"/manage/fixtures/schedule"})
public class ManageScheduleServlet extends HttpServlet {

    private final ScheduleMatchService scheduleService = new ScheduleMatchService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        long seasonId = parsePositiveLongOrDefault(req.getParameter("seasonId"), 1L);
        req.setAttribute("seasonId", seasonId);

        if (seasonId <= 0) {
            req.setAttribute("errorMessage", "seasonId không hợp lệ");
            req.setAttribute("venues", Collections.emptyMap());
            req.setAttribute("matches", Collections.emptyList());
            req.getRequestDispatcher("/WEB-INF/views/fixtures/schedule.jsp").forward(req, resp);
            return;
        }

        try {
            Map<Long, String> venues = scheduleService.listActiveVenues();
            List<ScheduleMatchItem> matches = scheduleService.listMatchesBySeason(seasonId);
            req.setAttribute("venues", venues);
            req.setAttribute("matches", matches);
            req.getRequestDispatcher("/WEB-INF/views/fixtures/schedule.jsp").forward(req, resp);
        } catch (Exception ex) {
            req.setAttribute("errorMessage", ex instanceof java.sql.SQLException ? "Không thể truy cập dữ liệu. Kiểm tra cấu hình SQL Server." : ex.getMessage());
            req.setAttribute("venues", Collections.emptyMap());
            req.setAttribute("matches", Collections.emptyList());
            req.getRequestDispatcher("/WEB-INF/views/fixtures/schedule.jsp").forward(req, resp);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        long seasonId = parsePositiveLongOrDefault(req.getParameter("seasonId"), -1L);
        if (seasonId <= 0) {
            redirectWithError(resp, req.getContextPath(), 1L, "seasonId không hợp lệ");
            return;
        }

        String action = req.getParameter("action");
        try {
            if ("add_venue".equals(action)) {
                String venueName = req.getParameter("venueName");
                long venueId = scheduleService.createOrGetVenueByName(venueName);
                redirectWithMsg(resp, req.getContextPath(), seasonId,
                        "Đã sẵn sàng sân thi đấu #" + venueId + " (" + venueName.trim() + ")");
                return;
            }

            long matchId = parsePositiveLongOrDefault(req.getParameter("matchId"), -1L);
            if (matchId <= 0) {
                redirectWithError(resp, req.getContextPath(), seasonId, "matchId không hợp lệ");
                return;
            }

            if ("postpone".equals(action)) {
                scheduleService.updateSchedule(seasonId, matchId, null, null, "upcoming");
                redirectWithMsg(resp, req.getContextPath(), seasonId,
                        "Đã hoãn / gỡ lịch giờ sân cho trận #" + matchId);
                return;
            }
            if ("cancel".equals(action)) {
                scheduleService.updateSchedule(seasonId, matchId, null, null, "cancelled");
                redirectWithMsg(resp, req.getContextPath(), seasonId,
                        "Đã hủy trận #" + matchId);
                return;
            }
            if ("save_schedule".equals(action)) {
                Long venueId = parseOptionalPositiveLong(req.getParameter("venueId"));
                LocalDateTime scheduledAt = parseDateTime(req.getParameter("scheduledAt"));
                String status = req.getParameter("status");

                scheduleService.updateSchedule(seasonId, matchId, venueId, scheduledAt, status);
                redirectWithMsg(resp, req.getContextPath(), seasonId,
                        "Đã cập nhật sân & thời gian cho trận #" + matchId);
                return;
            }
            redirectWithError(resp, req.getContextPath(), seasonId, "Hành động không hỗ trợ");
        } catch (Exception ex) {
            String msg = ex instanceof java.sql.SQLException ? "Không lưu được dữ liệu. Kiểm tra ràng buộc hoặc dữ liệu trùng." : ex.getMessage() != null ? ex.getMessage() : "Lỗi khi cập nhật lịch thi đấu";
            redirectWithError(resp, req.getContextPath(), seasonId, msg);
        }
    }

    private long parsePositiveLongOrDefault(String raw, long defaultValue) {
        if (raw == null || raw.isBlank()) {
            return defaultValue;
        }
        try {
            return Long.parseLong(raw.trim());
        } catch (NumberFormatException ex) {
            return -1L;
        }
    }

    private Long parseOptionalPositiveLong(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            long val = Long.parseLong(raw.trim());
            if (val <= 0) throw new IllegalArgumentException("ID sân thi đấu không hợp lệ");
            return val;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("ID sân thi đấu không hợp lệ");
        }
    }

    private LocalDateTime parseDateTime(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return LocalDateTime.parse(raw.trim());
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Định dạng thời gian không hợp lệ (dùng yyyy-MM-ddTHH:mm)");
        }
    }

    private void redirectWithMsg(HttpServletResponse resp, String contextPath, long seasonId, String msg)
            throws IOException {
        String encoded = URLEncoder.encode(msg, StandardCharsets.UTF_8);
        resp.sendRedirect(contextPath + "/manage/fixtures/schedule?seasonId=" + seasonId + "&msg=" + encoded);
    }

    private void redirectWithError(HttpServletResponse resp, String contextPath, long seasonId, String error)
            throws IOException {
        String encoded = URLEncoder.encode(error, StandardCharsets.UTF_8);
        resp.sendRedirect(contextPath + "/manage/fixtures/schedule?seasonId=" + seasonId + "&error=" + encoded);
    }
}
