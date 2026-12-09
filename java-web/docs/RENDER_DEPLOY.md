# Triển khai GOALAZO Java MVC trên Render

Cấu hình này build WAR bằng Maven/Java 17 và chạy JSP/Servlet trên Tomcat 10.1. Không build React ở thư mục gốc. Không đổi schema, dữ liệu hoặc nghiệp vụ. 

## Web Service

- Repository: Dancode12345/He-Thong-Quan-Ly-Giai-BongDa
- Branch: develop-java-mvc
- Runtime: Docker
- Root Directory: java-web
- Dockerfile Path: ./Dockerfile
- Docker Build Context: . (nếu có mục này)
- Docker Command: để trống
- Region: Singapore (đề xuất)
- Instance Type: Free cho demo nếu khả dụng; chưa bao gồm SQL Server.
- PORT: Render tự cấp; có thể dùng 8080 nếu đặt biến PORT=8080. Script khởi động cấu hình Tomcat theo biến này.
- Health Check Path: để trống trong lần thử máy chủ chưa có DB (TCP). Sau khi SQL Server hoạt động, dùng /football/api/health và kiểm tra phản hồi.

Tên miền gốc chuyển hướng phía trình duyệt đến /football/home. URL ứng dụng là https://<ten-service>.onrender.com/football/home.

## SQL Server trực tuyến (bắt buộc cho nghiệp vụ)

Ứng dụng cần SQL Server tương thích với các script T-SQL của dự án và database tên QL_GIAIBONGDA_KHANHHOA. Không sử dụng localhost hoặc 127.0.0.1 để kết nối SQL Server trên máy cá nhân từ Render. Không mở cổng SQL Server cá nhân ra Internet. Dùng máy chủ DB được bảo vệ, TLS có chứng chỉ tin cậy, giới hạn nguồn kết nối và tài khoản ít quyền.

Trên database mới, quản trị viên DB chạy các script theo hướng dẫn java-web/README.md: 00_create_database.sql nếu cần, 01_schema.sql, 02_seed_demo.sql (chỉ dữ liệu demo), 06_competition_profile.sql, 07_results_review.sql, 03_verify.sql; thiết lập bảo vệ audit bằng 04_audit_append_only.sql với quyền phù hợp. Không chạy lại seed trên dữ liệu thật. Tạo tài khoản quản trị đầu tiên theo docs/DUYDAN_AUTH.md và công cụ BootstrapAdmin, không dùng tài khoản mặc định. Nếu dùng dịch vụ SQL được quản lý, kiểm tra tương thích script và quyền trước khi triển khai.

Render > Environment Variables:
- FOOTBALL_DB_URL=jdbc:sqlserver://<db-host>:1433;databaseName=QL_GIAIBONGDA_KHANHHOA;encrypt=true;trustServerCertificate=false;loginTimeout=5;socketTimeout=10000
- FOOTBALL_DB_USER: tài khoản ứng dụng riêng
- FOOTBALL_DB_PASSWORD: mật khẩu của tài khoản trên

Chỉ nhập thông tin thật trong Render hoặc môi trường an toàn; không commit file config.local.properties hay mật khẩu. Không dùng tài khoản sa cho ứng dụng.

## Kiểm thử

Từ thư mục java-web nếu có Docker:
```sh
docker build -t goalazo-java-mvc .
docker run --rm -p 8080:8080 goalazo-java-mvc
```
Mở http://localhost:8080/football/home. Chưa có DB: trang chủ có thể hiện thông báo thiếu dữ liệu; /football/api/health phải trả 503. Sau khi cấu hình DB, /football/api/health phải trả 200 với status ok. Kiểm thử dữ liệu công khai, đăng nhập, phân quyền, CRUD, kết quả, thống kê và xuất báo cáo trước khi bàn giao. Render Free có giới hạn tài nguyên; không coi build thành công là nghiệm thu hệ thống.

## Phạm vi

Docker không tự tạo database, không chạy migration/seed tự động, không cấp tài khoản mặc định và không thay đổi triển khai Vercel cũ.
