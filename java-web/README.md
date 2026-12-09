# Hệ thống quản lý giải bóng đá tỉnh Khánh Hòa — Java MVC

Nền tảng phát triển chung của nhóm Web Nhà Làm, tách khỏi bản React/Node/SQLite ở thư mục gốc. Đây là bản nền đọc dữ liệu thật từ SQL Server, không phải sản phẩm đã hoàn thành 36 module.

## 1. Chạy nhanh (Windows)

JDK 17+ (Java 25 cũng được), JSP/Servlet MVC, SQL Server 2022 Developer/Express, Microsoft JDBC, Maven Wrapper và Tomcat nhúng. Không cần cài Maven, Tomcat, MySQL hay Node riêng.

~~~powershell
.\run.cmd
~~~
Mở địa chỉ GOALAZO hiển thị cuối Terminal (mặc định http://127.0.0.1:8080/football/). Nếu cổng 8080 bận, bộ chạy tự chọn cổng khả dụng trong 8081–8099 hoặc để hệ điều hành cấp cổng, không cần thêm tham số. Dừng bằng Ctrl+C. Nếu muốn chọn cổng cố định, vẫn có thể dùng .\run.cmd "-Dfootball.port=8081". Không tự dừng tiến trình khác. Sau khi sửa Java/JSP, dừng và chạy lại. Linux/macOS: cd java-web && ./run.sh. Chỉ build/test: cd java-web rồi .\mvnw.cmd clean verify.
Trang chủ mở được khi chưa cấu hình SQL Server; health và các trang dữ liệu trả 503. Khi kiểm thử, thay cổng trong ví dụ dưới đây bằng cổng được in ra ở Terminal.

## 2. Khởi tạo SQL Server bằng SSMS (một lần)

Mỗi người dùng một SQL Server phát triển riêng, cùng tên database QL_GIAIBONGDA_KHANHHOA. Developer Edition chỉ dùng phát triển/kiểm thử. Kết nối SSMS bằng Windows Authentication. Kiểm tra TCP/IP trong SQL Server Configuration Manager; cổng JDBC phải là cổng T-SQL thông thường (không phải DAC 1434). Không mở cổng public Internet. Nếu cần, bật TCP/IP và khởi động lại đúng instance; dùng địa chỉ loopback cho kết nối cục bộ.

1. Mở java-web/sql/00_create_database.sql trong SSMS, Execute. Tạo QL_GIAIBONGDA_KHANHHOA nếu chưa có.
2. Chọn đúng database QL_GIAIBONGDA_KHANHHOA trong dropdown. Mở và chạy 01_schema.sql, 02_seed_demo.sql, 06_competition_profile.sql, 07_results_review.sql, 03_verify.sql lần lượt. 23 bảng, 10 đội, 1 trận demo khi khởi tạo mới. Không chạy trên database khác.
3. Dùng chế độ mixed mode và tạo login riêng (thay mật khẩu mẫu bằng mật khẩu mạnh của bạn, không lưu vào Git). Chỉ chạy CREATE LOGIN/USER nếu chưa tồn tại:
~~~sql
USE master;
GO
CREATE LOGIN football_app WITH PASSWORD = 'THAY_MAT_KHAU_MANH_CUA_BAN';
GO
USE QL_GIAIBONGDA_KHANHHOA;
GO
CREATE USER football_app FOR LOGIN football_app WITH DEFAULT_SCHEMA=dbo;
ALTER ROLE db_datareader ADD MEMBER football_app;
ALTER ROLE db_datawriter ADD MEMBER football_app;
GO
~~~
Không sử dụng sa cho ứng dụng. Quyền writer chỉ phục vụ phát triển; cần tách quyền audit và giới hạn theo module khi deploy. Thao tác ghi vẫn khóa tới khi có auth/CSRF.

## 3. Cấu hình JDBC

Từ thư mục gốc (chỉ copy nếu chưa có file config):
~~~powershell
Copy-Item .\java-web\config.local.properties.example .\java-web\config.local.properties
code .\java-web\config.local.properties
~~~
Điền cổng TCP thực tế, username/password riêng. File đã git ignore. Ví dụ với cổng 1433:
~~~properties
FOOTBALL_DB_URL=jdbc:sqlserver://127.0.0.1:1433;databaseName=QL_GIAIBONGDA_KHANHHOA;encrypt=true;trustServerCertificate=true;loginTimeout=5;socketTimeout=10000
FOOTBALL_DB_USER=football_app
FOOTBALL_DB_PASSWORD=
~~~
trustServerCertificate=true chỉ dành cho local dev. Với server từ xa dùng false và chứng chỉ tin cậy. Biến môi trường FOOTBALL_DB_* ưu tiên hơn file. Không commit mật khẩu hay gửi lên chat. Java properties: escape backslash thành hai backslash.
Lựa chọn khác: sau khi tạo database trống, .\setup-db.cmd chạy 01, 02, 06 và 07 bằng JDBC; cần quyền DDL/ghi trên DB phát triển, sau đó đổi về login ít quyền. Không cần setup-db.cmd nếu đã chạy đủ schema/seed/migration bằng SSMS. Với DB đã có dữ liệu từ trước, sao lưu rồi chạy riêng 07_results_review.sql bằng tài khoản có quyền DDL (không reset dữ liệu).
Dừng website cũ rồi .\run.cmd. WAR target/football.war vẫn deploy được trên Tomcat 10.1 độc lập với các biến môi trường.

## 4. Kiểm thử nền tảng

- http://localhost:8080/football/ — trang chủ JSP.
- http://localhost:8080/football/api/health — HTTP 200, JSON status=ok, tables=21.
- /football/competitions — giải/mùa giải đã công bố.
- /football/teams — 10 đội của mùa demo nếu chạy seed trên DB sạch.
- /football/fixtures — 1 trận demo.
- /football/results — Phố Biển Nha Trang 2–1 Công An Tỉnh (demo).
- /football/news, /football/regulations — nội dung demo.
- /football/statistics — trạng thái chưa có dữ liệu sự kiện cầu thủ là bình thường.
- /football/teams?season=-1 — HTTP 400.
- /football/manage — HTTP 403.
- POST vào route chưa tích hợp — HTTP 405. Các form đăng nhập, đăng xuất, đổi mật khẩu và quản trị tài khoản được kiểm tra CSRF; các thao tác quản trị yêu cầu quyền phù hợp.
- /football/WEB-INF/views/list.jsp — không được mở trực tiếp.

Maven kiểm thử chọn mùa giải; health kiểm tra sự hiện diện của 23 bảng và các cột nâng cấp kết quả, không thay thế kiểm thử toàn bộ ràng buộc/36 module. Cần xác nhận build WAR và smoke test trên Tomcat/SQL Server thực tế trước khi nhóm nghiệm thu nền tảng. Khi DB chưa kết nối, các trang dữ liệu trả HTTP 503 và thông báo rõ ràng.

## 5. Cấu trúc MVC

- src/main/java/vn/goalazo/config: JDBC cấu hình tập trung.
- model: các JavaBean/DTO nghiệp vụ.
- dao: truy vấn bằng PreparedStatement, không viết SQL trong JSP.
- service: kiểm tra nghiệp vụ, transaction và phân quyền.
- controller: Servlet với @WebServlet, nhận request, gọi service/DAO rồi forward.
- filter: mã hóa UTF-8, bảo mật cơ bản, khóa ghi ở bản nền.
- src/main/webapp/WEB-INF/views: JSP và layout dùng chung; c:out cho dữ liệu động.
- src/main/webapp/assets: CSS giao diện nền xanh đậm, xanh sân cỏ.
- sql: schema và seed.
- src/test/java: kiểm thử Java.

BaseReadServlet/ReadDao là mẫu tra cứu có PreparedStatement. Mỗi người viết Model/DAO/Service riêng khi triển khai nghiệp vụ thực; các câu truy vấn public chỉ đọc dữ liệu được công bố. Không đưa hồ sơ giấy tờ, password_hash, số điện thoại hoặc nội dung audit vào trang public.
Xem [phân công chính xác 36 module](docs/TEAM_WORKFLOW.md). Đã bổ sung nền tảng đăng nhập và quản lý tài khoản trên nhánh Duy Đan; xem [hướng dẫn tạo tài khoản](docs/DUYDAN_AUTH.md). Chưa hoàn thiện CRUD giải đấu, tính BXH chính thức, kiểm tra lịch trùng, upload, export, migration dữ liệu thật từ SQLite; đây là phần nhóm cần lập trình. Các ràng buộc nghiệp vụ nhiều bảng phải được thực thi trong service/transaction và test, không chỉ trong SQL.

