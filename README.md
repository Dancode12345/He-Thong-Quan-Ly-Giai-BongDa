# Hệ thống quản lý giải bóng đá tỉnh Khánh Hòa

Dự án môn Thiết kế và Lập trình Web — Nhóm Web Nhà Làm, 6 thành viên.

**Phiên bản chính thức của môn học: Java JSP/Servlet, MVC và SQL Server 2022.**

## 1. Khởi chạy dự án

Sau khi đã thiết lập SQL Server lần đầu, mở Terminal tại thư mục gốc và chạy:

~~~powershell
.\run.cmd
~~~

Maven Wrapper tự biên dịch, kiểm thử và đóng gói WAR; Tomcat tự khởi động Frontend JSP và Backend Java trong cùng một ứng dụng. Mở địa chỉ GOALAZO hiển thị trong Terminal (mặc định http://127.0.0.1:8080/football/). Nếu cổng bận, hệ thống tự chọn cổng còn trống. Dừng bằng Ctrl+C.

**Không cần npm install, npm run dev, Node.js hoặc cài Maven/Tomcat riêng để chạy phiên bản Java MVC.** Dịch vụ SQL Server phải đang hoạt động.

## 2. Công nghệ

| Thành phần | Công nghệ |
|---|---|
| Frontend | JSP, HTML, CSS, JavaScript |
| Backend | Java Servlet, MVC |
| Cơ sở dữ liệu | Microsoft SQL Server 2022, T-SQL, JDBC |
| Build và kiểm thử | Maven Wrapper, JUnit |
| Web server | Apache Tomcat 10.1 tích hợp |
| Quản lý mã nguồn | Git, GitHub |

Cài Git, JDK 17 trở lên, SQL Server 2022 Developer/Express và SSMS. JDK 25 đã được kiểm thử. Có thể dùng VS Code hoặc IDE Java phù hợp.

## 3. Clone đúng nhánh cá nhân

| Thành viên | Nhánh |
|---|---|
| Nại Thành Duy Đan | feat/duydan-competitions-mvc |
| Nguyễn Thanh Phát | feat/phat-fixtures-mvc |
| Võ Huy Khánh | feat/huykhanh-teams-mvc |
| Nguyễn Quốc Khánh | feat/quockhanh-results-mvc |
| Phan Minh Tiến | feat/tien-news-mvc |
| Xayyasing Fim | feat/fim-statistics-mvc |

Ví dụ cho Thanh Phát (thay tên nhánh theo thành viên):

~~~powershell
git clone -b feat/phat-fixtures-mvc https://github.com/Dancode12345/He-Thong-Quan-Ly-Giai-BongDa.git Football-MVC
cd Football-MVC
git branch --show-current
~~~

Nếu đã clone, kiểm tra đúng nhánh và lưu công việc cá nhân trước khi chạy:

~~~powershell
git status
git fetch origin
git pull --ff-only
~~~

Không force push hoặc reset mất công việc của thành viên.

## 4. Thiết lập SQL Server lần đầu

Mỗi thành viên dùng database phát triển riêng trên máy cá nhân.

1. Khởi động SQL Server, bật TCP/IP cho instance sử dụng, kiểm tra cổng TCP và chế độ mixed authentication.
2. Dùng SSMS chạy các script theo thứ tự: [00_create_database.sql](java-web/sql/00_create_database.sql), [01_schema.sql](java-web/sql/01_schema.sql), [02_seed_demo.sql](java-web/sql/02_seed_demo.sql), [03_verify.sql](java-web/sql/03_verify.sql). Chọn đúng database QL_GIAIBONGDA_KHANHHOA.
3. Tạo login và user riêng cho website theo [hướng dẫn SQL Server chi tiết](java-web/README.md). Không sử dụng sa cho ứng dụng.
4. Tạo cấu hình cục bộ nếu chưa có:

~~~powershell
if (-not (Test-Path .\java-web\config.local.properties)) {
    Copy-Item .\java-web\config.local.properties.example .\java-web\config.local.properties
}
~~~

Điền thông tin riêng trong java-web/config.local.properties, ví dụ instance dùng cổng 1433:

~~~properties
FOOTBALL_DB_URL=jdbc:sqlserver://127.0.0.1:1433;databaseName=QL_GIAIBONGDA_KHANHHOA;encrypt=true;trustServerCertificate=true;loginTimeout=5;socketTimeout=10000
FOOTBALL_DB_USER=football_app
FOOTBALL_DB_PASSWORD=
~~~

Điền mật khẩu thật đã đặt cho login. Không commit hoặc chia sẻ mật khẩu. trustServerCertificate=true chỉ dùng cho local. Không cần khởi tạo lại database đã cấu hình đúng.

## 5. Kiểm tra hệ thống

Chạy lại lệnh duy nhất:

~~~powershell
.\run.cmd
~~~

Mở đường dẫn Health được in ở Terminal. Kết quả mong đợi:

~~~json
{"status":"ok","database":true,"tables":21,"expectedTables":21}
~~~

Database mới có dữ liệu demo 10 đội và 1 trận đấu (2–1). Nếu health trả 503, kiểm tra dịch vụ SQL Server, cổng TCP, login và cấu hình. Không cần mở SSMS thường xuyên khi website đang chạy.

## 6. Cấu trúc MVC

- java-web/src/main/java/vn/goalazo/: config, model, DAO, service, controller và filter.
- java-web/src/main/webapp/WEB-INF/views/: giao diện JSP.
- java-web/src/main/webapp/assets/: CSS, JavaScript, hình ảnh.
- java-web/sql/: script SQL Server.
- java-web/src/test/java/: kiểm thử.
- java-web/dev-runner/: Tomcat tích hợp.
- run.cmd: lệnh chạy từ thư mục gốc.

## 7. Làm việc nhóm

Mỗi thành viên commit công việc thực tế trên nhánh riêng, tạo Pull Request vào develop-java-mvc. Trưởng nhóm kiểm tra, tích hợp và cập nhật main. Không tự thay đổi schema hoặc layout chung, không commit dữ liệu cá nhân hoặc mật khẩu. Cần quyền push GitHub.

## 8. Trạng thái và tài liệu

Nền tảng Java MVC, cơ sở dữ liệu, giao diện dùng chung, UTF-8 và lệnh chạy một bước đã được thiết lập. Các trang công khai đọc dữ liệu SQL Server. Nhánh kiểm thử Duy Đan bổ sung đăng nhập, đổi mật khẩu, dashboard và tài khoản. Xem [hướng dẫn tạo quản trị viên](java-web/docs/DUYDAN_AUTH.md). Các module nghiệp vụ còn lại vẫn cần tiếp tục hoàn thiện. Bảng xếp hạng là tạm tính; dữ liệu demo không phải kết quả chính thức.

- [Cài đặt Java MVC và SQL Server chi tiết](java-web/README.md)
- [Danh sách module đề xuất và Git workflow](java-web/docs/TEAM_WORKFLOW.md) (đối chiếu phân công chính thức của nhóm)
- [Hướng dẫn Frontend JSP](java-web/docs/UI_GUIDE.md)

Các file React/Vite/Node.js ở thư mục gốc được giữ làm mã nguồn tham chiếu, không dùng để chạy bản Java MVC của môn học. Website hosting cũ có thể khác phiên bản Java MVC local.
