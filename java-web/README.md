# Hệ thống quản lý giải bóng đá tỉnh Khánh Hòa — Java MVC

Nền tảng phát triển chung của nhóm Web Nhà Làm, tách khỏi bản React/Node/SQLite ở thư mục gốc. Đây là bản nền đọc dữ liệu thật từ MySQL, không phải sản phẩm đã hoàn thành 36 module.

## 1. Chạy nhanh (Windows)

Chỉ cần Git, JDK 17 trở lên và Internet cho lần tải thư viện đầu tiên. Maven Wrapper 3.3.4 tải Maven 3.9.16, Tomcat nhúng 10.1.62 chạy JSP/Servlet; không cần cài Maven, Tomcat hay Node.js riêng.

Từ thư mục gốc của repository (ví dụ D:\Football-MVC):
~~~powershell
.\run.cmd
~~~
Hoặc từ java-web cũng chạy .\run.cmd. Website: http://localhost:8080/football/. Dừng bằng Ctrl+C. Nếu cổng bận: .\run.cmd -Dfootball.port=8081.
Lệnh tự build, test và chạy; sau khi sửa Java/JSP, dừng rồi chạy lại để build WAR mới. Linux/macOS: cd java-web && ./run.sh. Chỉ build/test trên Windows: cd java-web rồi .\mvnw.cmd clean verify.

Trang chủ chạy được chưa cần MySQL, nhưng các trang dữ liệu và health trả 503 cho tới khi có DB hợp lệ.

## 2. Kết nối MySQL một lần

Mỗi người có một database phát triển riêng; MySQL 8.4 LTS local hoặc cloud. Không dùng chung root, không ghi mật khẩu lên GitHub.
Tạo database trống (ví dụ khanh_hoa_football_mvc) qua dashboard nhà cung cấp hoặc bằng tài khoản MySQL có quyền tạo database. Tạo user riêng và cấp quyền trên database đó.

Từ thư mục gốc repository:
~~~powershell
Copy-Item .\java-web\config.local.properties.example .\java-web\config.local.properties
code .\java-web\config.local.properties
~~~
Chỉ chạy Copy-Item nếu chưa có file config. Nhập JDBC URL, username và password của database riêng vào file config.local.properties, đã được Git ignore. Biến môi trường FOOTBALL_DB_URL, FOOTBALL_DB_USER, FOOTBALL_DB_PASSWORD được ưu tiên hơn file. Không chứa mật khẩu trong URL. Với Java properties, ký tự backslash cần ghi thành hai backslash.

- Local: JDBC URL ví dụ có sẵn trong file mẫu.
- Cloud: nhập hostname/port/tên database nhà cung cấp cấp, dùng sslMode=VERIFY_IDENTITY và CA/truststore theo nhà cung cấp. Không tắt xác minh TLS trên mạng công khai.

Khởi tạo 21 bảng và seed demo bằng JDBC, không cần Workbench:
~~~powershell
.\setup-db.cmd
~~~
Lệnh yêu cầu xác nhận và chỉ chạy trong database đã chọn trong URL (bỏ qua CREATE DATABASE/USE trong SQL). Tài khoản chạy setup cần quyền tạo bảng, index, tham chiếu FK và ghi dữ liệu. Chạy setup bằng tài khoản phát triển có quyền phù hợp; dùng tài khoản ít quyền hơn cho ứng dụng sau khi khởi tạo. Không chạy setup với database production. Có thể chạy lại trên schema v1 sạch mà không reset dữ liệu. Sau đó chạy .\run.cmd.

Nếu thích dùng MySQL Workbench, có thể chạy sql/01_schema.sql, sql/02_seed_demo.sql, sql/03_verify.sql theo thứ tự; khi chạy cloud với tên database khác, thay CREATE DATABASE/USE phù hợp hoặc dùng setup-db.cmd. SQL chưa hỗ trợ migration từ schema khác, không xóa bảng đã tồn tại.

## 3. Deploy bằng Tomcat độc lập (tùy chọn)

Maven Wrapper vẫn đóng gói java-web/target/football.war, tương thích Tomcat 10.1. Đặt WAR vào webapps, cấu hình các biến môi trường FOOTBALL_DB_* cho tiến trình Tomcat rồi chạy catalina. Không cần dev-runner khi deploy. Dev-runner chỉ bind 127.0.0.1, không dùng để phục vụ production.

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
- POST bất kỳ endpoint nào — HTTP 405; nền tảng cố ý khóa các thao tác ghi cho đến khi tích hợp xác thực và CSRF.
- /football/WEB-INF/views/list.jsp — không được mở trực tiếp.

Maven kiểm thử chọn mùa giải; health kiểm tra sự hiện diện của 21 bảng, không thay thế kiểm thử toàn bộ ràng buộc/36 module. Cần xác nhận build WAR và smoke test trên Tomcat/MySQL thực tế trước khi nhóm nghiệm thu nền tảng. Khi DB chưa kết nối, các trang dữ liệu trả HTTP 503 và thông báo rõ ràng.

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
Xem [phân công chính xác 36 module](docs/TEAM_WORKFLOW.md). Chưa có đăng nhập, CRUD, tính BXH chính thức, kiểm tra lịch trùng, upload, export, migration dữ liệu thật từ SQLite; đây là phần nhóm cần lập trình. Các ràng buộc nghiệp vụ nhiều bảng phải được thực thi trong service/transaction và test, không chỉ trong SQL.
