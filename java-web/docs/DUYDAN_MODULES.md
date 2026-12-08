# Duy Đan — quản lý giải đấu và hệ thống

Chạy `./run.cmd` từ thư mục gốc trên Windows (PowerShell: `.\run.cmd`). Dùng tài khoản admin đã tạo; không tạo lại database hoặc tài khoản. Nếu chưa có admin, chạy `.\create-admin.cmd` một lần.

- MOD-01-01: tạo/sửa giải, mùa, trạng thái công bố; cấu hình khóa khi có đội/bảng/trận.
- MOD-01-02: lưu thể thức vòng tròn/chia bảng, điểm và thứ tự tiêu chí bằng điểm. Thuật toán BXH chính thức và đối đầu vẫn do module kết quả thực hiện.
- MOD-01-03: cấp/thu hồi quyền theo giải/mùa; Super Admin quản lý tài khoản.
- MOD-01-04: soạn, sửa, công bố, ẩn thông báo theo mùa; phối hợp với module tin tức.
- MOD-01-05: danh mục sân, giờ mở/đóng hằng ngày, trạng thái hoạt động; không ngừng sân có trận chưa xong. Kiểm tra xung đột giờ từng trận thuộc module lịch.
- MOD-08-01: đăng nhập, đăng xuất, đổi mật khẩu, session/CSRF.
- MOD-08-02: tìm kiếm/lọc các danh sách được tải; giới hạn dữ liệu theo màn hình.
- MOD-08-03: nhập mới danh mục giải/sân bằng CSV UTF-8 (500 dòng, 256 KB); xuất giải/mùa/sân/audit (10.000 dòng), mở Excel. Chưa hỗ trợ XLSX nguyên bản hay nhập đội/cầu thủ. Lô lỗi rollback toàn bộ; công thức trong CSV xuất được vô hiệu hóa.
- MOD-08-04: nhật ký thao tác và xuất CSV. Chạy `sql/04_audit_append_only.sql` một lần trong SSMS với quyền quản trị, đúng database QL_GIAIBONGDA_KHANHHOA. Không chạy lại seed. Trigger chống UPDATE/DELETE; DENY cho football_app nếu không là db_owner. DBA vẫn có thể thay đổi bảo vệ; không coi là nhật ký bất biến tuyệt đối.

Kiểm thử: đăng nhập admin, tạo giải/mùa nháp, sửa quy tắc, công bố, thêm sân, tạo thông báo rồi công bố, kiểm tra trang công khai; nhập CSV mẫu và thử lô lỗi; kiểm tra lịch sử, xuất CSV, thử quyền tài khoản thường. Chạy Maven verify và kiểm thử tích hợp trước khi merge vào develop. Không lưu mật khẩu hoặc dữ liệu riêng lên GitHub.

## Giao diện điều hành

Quản trị tổ chức theo từng màn hình riêng, dựa trên Do-An-Chuyen-Nganh: Giải đấu (mùa giải/thể thức hoặc danh mục giải), Sân thi đấu, Thông báo, Tài khoản, Nhân sự & phân quyền, Nhập/xuất, Nhật ký. Thao tác lưu giữ nguyên màn hình. Biểu mẫu tạo/sửa mở khi cần. Không thay đổi schema hay quyền truy cập nghiệp vụ.
