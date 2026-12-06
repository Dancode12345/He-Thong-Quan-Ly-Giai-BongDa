# Hệ thống quản lý giải bóng đá tỉnh Khánh Hòa — Java MVC

Nền tảng phát triển chung của nhóm Web Nhà Làm, tách khỏi bản React/Node/SQLite ở thư mục gốc. Đây là bản nền đọc dữ liệu thật từ MySQL, không phải sản phẩm đã hoàn thành 36 module.

## 1. Môi trường thống nhất

- JDK 17 trở lên; Maven 3.9.x.
- Apache Tomcat 10.1.x (Jakarta Servlet 6.0/JSP 3.1), dùng bản vá còn được hỗ trợ. Không dùng Tomcat 9 hoặc import javax.servlet.
- MySQL Server 8.4 LTS; có thể dùng MySQL Workbench để thực thi SQL.
- Connector/J được khai báo trong pom.xml. Không cần Node.js để chạy Java MVC.

## 2. Tạo dữ liệu phát triển

Mỗi thành viên tạo MySQL **riêng trên máy mình**. Không dùng chung mật khẩu root qua GitHub.
Trong MySQL Workbench, kết nối bằng tài khoản có quyền tạo database và chạy lần lượt:
1. sql/01_schema.sql: tạo database khanh_hoa_football_mvc và 21 bảng, không DROP.
2. sql/02_seed_demo.sql: tạo 1 giải, 1 mùa, 2 bảng, 10 đội, 1 trận demo, tin tức và điều lệ. Chạy lại theo thứ tự không xóa/ghi đè dữ liệu đang có.
3. sql/03_verify.sql: kiểm tra số bảng, dữ liệu mẫu và các đội.
4. Tạo tài khoản MySQL riêng cho ứng dụng. Khi phát triển, chỉ cấp SELECT, INSERT, UPDATE, DELETE cho database này; không cấp CREATE/DROP hay quyền hệ thống. Thao tác quản trị schema dùng tài khoản quản trị riêng. Tách quyền audit khi triển khai chính thức.

Ví dụ (thay mật khẩu bằng mật khẩu mạnh tự đặt; chạy trong Workbench, không lưu vào repo):
~~~sql
CREATE USER 'football_app'@'localhost' IDENTIFIED BY 'THAY_MAT_KHAU_RIENG';
GRANT SELECT, INSERT, UPDATE, DELETE ON khanh_hoa_football_mvc.* TO 'football_app'@'localhost';
~~~
Nếu user đã tồn tại, không tạo lại; đặt lại mật khẩu một cách chủ động nếu cần. Không dùng chuỗi mật khẩu ví dụ thật.

## 3. Build và chạy trên Windows

Từ thư mục repository:
~~~powershell
cd java-web
java -version
mvn -version
mvn clean verify
~~~
WAR tạo tại target/football.war. Đặt CATALINA_HOME trỏ tới Tomcat 10.1 đã giải nén, ví dụ D:\apache-tomcat-10.1.x.
Mở PowerShell, đặt biến trong cùng cửa sổ khởi động Tomcat (không commit mật khẩu):
~~~powershell
$env:FOOTBALL_DB_URL = 'jdbc:mysql://127.0.0.1:3306/khanh_hoa_football_mvc?sslMode=REQUIRED&connectionTimeZone=Asia/Ho_Chi_Minh&connectTimeout=5000&socketTimeout=10000'
$env:FOOTBALL_DB_USER = 'football_app'
$secret = Read-Host 'MySQL password' -AsSecureString
$env:FOOTBALL_DB_PASSWORD = [System.Net.NetworkCredential]::new('', $secret).Password
Copy-Item .\target\football.war "$env:CATALINA_HOME\webapps\football.war"
& "$env:CATALINA_HOME\bin\catalina.bat" run
~~~
Dùng SSL REQUIRED cho kết nối MySQL cục bộ; nếu đưa lên máy chủ, dùng VERIFY_IDENTITY với CA và hostname đúng. Đừng tắt xác minh TLS trên mạng công khai.
Nếu Tomcat đang chạy từ IDE hoặc Windows Service, biến môi trường phải cấu hình cho chính tiến trình Tomcat đó. Dừng Tomcat trước khi thay WAR. Nếu cổng 8080 bận, đổi cổng Tomcat hoặc dừng ứng dụng đang dùng cổng.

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
