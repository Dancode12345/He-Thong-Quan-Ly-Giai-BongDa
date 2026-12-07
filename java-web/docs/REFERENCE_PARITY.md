# Đối chiếu đồ án chuyên ngành

Nguồn tham chiếu: [Do-An-Chuyen-Nganh @ 3c109af](https://github.com/Dancode12345/Do-An-Chuyen-Nganh/tree/3c109af07109e41c5c9dd24a8bb0657f15c0ed15).
Giao diện quản trị đối chiếu AdminDashboard.jsx, DashboardWorkspace.jsx, TournamentManager.jsx. Giữ Java JSP/Servlet MVC và 21 bảng SQL Server.

## Nâng cấp
- Trung tâm quản trị có bộ chọn giải, số liệu đội/cầu thủ/trận/bàn thắng từ SQL Server, tiến độ, việc cần xử lý, trận sắp tới, nhật ký theo phạm vi giải, trạng thái tin tức/điều lệ và nhà vô địch nếu có trận chung kết xác định đội thắng.
- Tạo giải và mùa cùng lúc bằng một transaction; vẫn hỗ trợ thêm mùa vào giải hiện có. Công bố theo trạng thái mùa, mở/đóng đăng ký, bắt đầu khi đã có trận; cấu hình khóa khi có đội/lịch. Các link đội và lịch hiện là tra cứu công khai, không thay phần việc của thành viên.
- Nhập DEMO 14 đội nguyên bản từ mã sinh dữ liệu của đồ án chuyên ngành. Mở SSMS, chọn QL_GIAIBONGDA_KHANHHOA và Execute sql/05_reference_demo14.sql (một lần). Chạy lại an toàn, giữ nguyên dữ liệu hiện có. Không chạy tự động.
- Chọn giải “Giải bóng đá truyền thống TN–HS–SV Palei Thuen — Demo 14 đội / Hè 2026” trong bộ chọn. Bộ mẫu có 14 đội, 196 cầu thủ, 2 bảng, 45 trận, 135 bàn, 109 kiến tạo, 113 thẻ vàng, 4 thẻ đỏ, 8 tin và 8 điều lệ; vô địch LQ10-11 (chung kết 3–2). Đây là dữ liệu giả lập, không phải dữ liệu thực tế của Neon.

## Khác biệt cần tích hợp tiếp
SQL Server chỉ có format roundrobin/groups; PostgreSQL có thêm knockout/double_round_robin và competition_profile, đăng ký online, cờ công bố độc lập. Chưa tự thêm format không có thuật toán. Không chuyển người dùng/mật khẩu/hồ sơ cá nhân. ID số của SQL Server được ánh xạ từ ID chữ, assist lưu qua assist_player_id của bàn thắng (252 hàng sự kiện tương ứng 361 sự kiện nguồn). Thời gian chuyển sang giờ Việt Nam không offset; vai trò, hạng mục tin, MVP từng trận/giải, metadata và giải thưởng nguồn giữ trong data/reference-demo14.json, không giả định đã có đủ cột hoặc UI tương ứng. Đăng ký online, phân công đội/trọng tài, lịch, kết quả, vinh danh và kỷ luật cần các module liên quan; chưa claim giống 100% production.


**Cập nhật quản trị:** xem [DUYDAN_ADMIN_HANDOFF.md](DUYDAN_ADMIN_HANDOFF.md). Script 06 là nâng cấp cấu hình bắt buộc; script 05 chỉ là dữ liệu tham chiếu tùy chọn, không dùng để cập nhật giao diện.
