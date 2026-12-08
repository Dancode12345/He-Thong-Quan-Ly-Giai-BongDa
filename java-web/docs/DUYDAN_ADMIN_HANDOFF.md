# Bàn giao giao diện quản trị — Java MVC

Nguồn đối chiếu: Do-An-Chuyen-Nganh commit 3c109af07109e41c5c9dd24a8bb0657f15c0ed15, AdminDashboard.jsx, TournamentManager.jsx, CompetitionProfileFields.jsx, RosterManager.jsx, CompetitionManager.jsx, ContentManager.jsx, StaffManager.jsx.

## Cập nhật trên máy đã có SQL Server

1. Dừng Tomcat bằng Ctrl+C. Nhận commit bàn giao trên nhánh cá nhân bằng fast-forward. Không reset hoặc force push.
2. Trong SSMS chọn database QL_GIAIBONGDA_KHANHHOA, mở sql/06_competition_profile.sql và Execute. Script idempotent, chỉ thêm 5 cột cấu hình và mở rộng CHECK thể thức; giữ 21 bảng và tất cả bản ghi. Không chạy seed hay 05_reference_demo14.sql.
3. Nếu chưa bảo vệ audit, chạy sql/04_audit_append_only.sql một lần.
4. Từ thư mục gốc chạy .\run.cmd. Mở URL GOALAZO mới và đăng nhập tài khoản hiện tại. Health phải trả status ok, competitionProfile true. Nếu schema_upgrade_required, kiểm tra script 06 đã chạy đúng database.

## Phạm vi
- Tám mục quản trị theo nguồn: Tổng quan, Giải đấu, Đội & cầu thủ, Lịch & kết quả, Tin tức & điều lệ, Nhân sự & phân công, Đổi mật khẩu, Tài khoản.
- Tạo/sửa giải và loại hình, điều kiện tham dự; công bố/ẩn độc lập; mở/đóng đăng ký và nhận tên đội online; lọc giải, chọn mùa và thống kê.
- Đội/cầu thủ: thêm, duyệt, từ chối, kiểm tra điều kiện, tạo bảng, phân bảng thủ công.
- Lịch: sinh cặp đấu vòng tròn một/hai lượt hoặc vòng bảng; tạo cặp loại trực tiếp thủ công; xếp giờ/sân, kiểm tra trùng chính xác giờ bắt đầu, cập nhật tỷ số cơ bản và luân lưu. BXH tạm tính, không tự chọn đội đi tiếp. Không sửa kết quả có biên bản/diễn biến.
- Nội dung: tin tức, thông báo và điều lệ; staff: phân công trọng tài có quyền đúng giải; tài khoản: đặt lại mật khẩu bởi Super Admin (không reset tài khoản Super Admin), phiên cũ bị từ chối ở trang bảo vệ. Sân, CSV, nhật ký nằm trong chức năng bổ sung.
- Không nhập thêm dữ liệu demo trong lúc nâng cấp. Dữ liệu CI chỉ chạy trong database tạm của GitHub Actions.

## Các giới hạn còn lại
Đây là bản chuyển giao để kiểm thử, không tuyên bố giao diện pixel-perfect. Cần nghiệm thu bằng trình duyệt với bản React gốc. Chưa hoàn thiện thuật toán tự động vòng loại trực tiếp, đối đầu/BXH đầy đủ, bốc thăm nâng cao, biên bản trọng tài và diễn biến, giải thưởng, hồ sơ/ảnh đính kèm, cấp quyền chi tiết HLV theo đội, workflow xử lý kỷ luật và các module nâng cao của thành viên. Đăng ký công khai hiện nhận tên đội, giới hạn 128 hồ sơ/mùa và chống gửi quá nhiều theo IP; duyệt hồ sơ thủ công. Không tự xác minh nhóm tuổi. Reset mật khẩu không ép đổi mật khẩu ở lần đăng nhập tiếp theo. Phần kiểm tra trùng lịch chưa xét thời lượng trận. Không ghép sang develop/main trước khi kiểm thử tích hợp và thống nhất phần việc.
