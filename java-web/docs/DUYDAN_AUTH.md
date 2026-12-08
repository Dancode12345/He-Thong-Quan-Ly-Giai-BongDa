# Duy Đan — Bản tích hợp đăng nhập và quản trị

## Khởi tạo tài khoản lần đầu (Windows)

Giữ nguyên database SQL Server đã có 21 bảng, không chạy lại seed hoặc xóa dữ liệu. Từ thư mục gốc, chạy lệnh sau và nhập tên đăng nhập (ví dụ admin), email hợp lệ, họ tên và mật khẩu riêng 12–128 ký tự. Mật khẩu được nhập ẩn và băm PBKDF2-SHA256. Script chỉ tạo quản trị cấp cao đầu tiên, không ghi đè tài khoản.

~~~powershell
.\create-admin.cmd
.\run.cmd
~~~

Mở URL GOALAZO, bấm Đăng nhập. Sau đăng nhập, mở khu vực Điều hành. Quản trị cấp cao có thể tạo tài khoản, cấp/thu hồi quyền theo giải hoặc mùa, khóa/mở khóa tài khoản thường, xem nhật ký. Đổi mật khẩu làm hết hiệu lực các phiên cũ trên trang được bảo vệ. Không đưa mật khẩu, file config.local.properties hoặc dữ liệu thật lên GitHub.

## Kiểm thử

1. Kiểm tra /api/health: status ok, 21 bảng.
2. Đăng nhập sai mật khẩu -> thông báo lỗi, không tạo phiên quản trị.
3. Đăng nhập tài khoản đã tạo -> dashboard; mở Tài khoản & nhật ký.
4. Tạo tài khoản thường và cấp quyền cho một mùa; đăng nhập tài khoản đó không được truy cập /manage/system.
5. Đăng xuất; truy cập /manage khi chưa đăng nhập trả 403.
6. Đổi mật khẩu và đăng nhập lại; mật khẩu cũ không dùng được.
7. Các trang công khai vẫn truy cập được. POST vào các route chưa tích hợp vẫn bị khóa.

Không có tài khoản mặc định trong source. Không cần migration để chạy phần này. Các chức năng tạo/cấu hình giải, sân, thông báo, nhập/xuất và bảo đảm append-only ở cấp quyền SQL Server chưa được triển khai đầy đủ. Nhật ký chỉ có thao tác thêm từ ứng dụng, chưa phải bảo đảm chống sửa ở cấp DB. Đây là bản tích hợp cần CI và kiểm thử thực tế trước khi hợp nhất nhánh chung.
