# Phân công lập trình 36 module và Git workflow

Phương án phân công triển khai dựa trên 8 phân hệ trong báo cáo. Đây là phân công lập trình đề xuất để nhóm trưởng thông báo cho nhóm, không tự thay đổi bảng phân công báo cáo hay xác nhận mức hoàn thành của từng người.

| Thành viên | Nhánh | Module |
|---|---|---:|
| Nại Thành Duy Đan | feat/duydan-competitions-mvc | 9 |
| Nguyễn Thanh Phát | feat/phat-fixtures-mvc | 6 |
| Võ Huy Khánh | feat/huykhanh-teams-mvc | 8 |
| Nguyễn Quốc Khánh | feat/quockhanh-results-mvc | 8 |
| Phan Minh Tiến | feat/tien-news-mvc | 3 |
| Xayyasing Fim | feat/fim-statistics-mvc | 2 |

## Danh sách công việc (36/36, không trùng mã)

### Duy Đan — 9 module, package competitions và system

- MOD-01-01: tạo/cấu hình giải và mùa giải.
- MOD-01-02: thiết lập thể thức, quy tắc điểm và tiêu chí bằng điểm.
- MOD-01-03: phân quyền nhân sự theo giải/mùa.
- MOD-01-04: thông báo giải; dùng chung bảng news, phối hợp Tiến.
- MOD-01-05: sân và khung giờ sân.
- MOD-08-01: tài khoản, đăng nhập, đổi mật khẩu, session.
- MOD-08-02: tìm kiếm và lọc dữ liệu.
- MOD-08-03: nhập/xuất Excel/CSV.
- MOD-08-04: nhật ký hệ thống, append-only, không lưu bí mật.

Ưu tiên bắt đầu MOD-08-01 và MOD-01-03. Duy Đan sở hữu config, filter, quyền và quy ước bảo mật chung; chỉ mở thao tác ghi khi login, phân quyền phía server, CSRF và giới hạn thử mật khẩu đã kiểm thử. Bảng liên quan: competitions, seasons, venues, users, user_roles, audit_logs, import_jobs.

### Thanh Phát — 6 module, package fixtures

- MOD-04-01: tạo và quản lý bảng đấu.
- MOD-04-02: phân nhóm hạt giống, bốc thăm.
- MOD-04-03: thuật toán sinh lịch vòng tròn.
- MOD-04-04: sinh nhánh loại trực tiếp.
- MOD-04-05: xếp sân/giờ, hoãn trận, kiểm tra xung đột.
- MOD-04-06: phân công trọng tài.

Bảng liên quan: groups, matches, venues, match_officials. Chỉ làm việc trên đội đã approved, cùng season. Viết test vòng tròn (số trận, mỗi cặp một lần, số đội lẻ) trước khi tích hợp.

### Huy Khánh — 8 module, package teams

- MOD-02-01: đăng ký đội bóng.
- MOD-02-02: duyệt và yêu cầu bổ sung hồ sơ.
- MOD-02-03: hồ sơ CLB, trang phục, BHL.
- MOD-02-04: chốt đăng ký và danh sách chính thức.
- MOD-03-01: đăng ký cầu thủ và vị trí.
- MOD-03-02: kiểm tra giấy tờ, y tế, bảo hiểm.
- MOD-03-03: quản lý số áo.
- MOD-03-04: đăng ký đội hình trận.

Bảng liên quan: teams, players, player_documents, match_lineups. Không lưu giấy tờ cá nhân vào public hoặc GitHub. Kiểm thử đội trùng tên theo mùa, số áo 1–99, đội/cầu thủ đúng phạm vi.

### Quốc Khánh — 8 module, package results và discipline

- MOD-05-01: trạng thái và tỷ số trận.
- MOD-05-02: xử thua, luân lưu, kết quả đặc biệt.
- MOD-05-03: biên bản điện tử, khóa/mở khóa.
- MOD-05-04: tính điểm, hiệu số, đối đầu.
- MOD-05-05: bảng xếp hạng.
- MOD-06-02: thẻ và thay người.
- MOD-06-04: tích lũy thẻ, treo giò, quỹ kỷ luật.
- MOD-06-05: khiếu nại và quyết định kỷ luật.

Bảng liên quan: matches, match_reports, match_events, disciplinary_cases, appeals, team_finances. Phối hợp Phát (lịch, chỉ cập nhật trường kết quả), Fim (sự kiện) và Huy Khánh (đội hình). BXH chỉ tính trận đủ điều kiện theo quy tắc mùa, không tính vòng loại trực tiếp như trận vòng bảng.

### Minh Tiến — 3 module, package news và reports

- MOD-07-01: tin tức.
- MOD-07-02: điều lệ và văn bản.
- MOD-06-06: xuất báo cáo PDF/Excel.

Bảng liên quan: news, regulations; báo cáo đọc dữ liệu do các module khác cung cấp. Phụ trách bổ sung giao diện công khai cho phần của mình, slide và demo.

### Fim — 2 module, package statistics

- MOD-06-01: ghi nhận bàn thắng, kiến tạo, phản lưới.
- MOD-06-03: bảng vua phá lưới/kiến tạo.

Bảng liên quan: match_events, players, matches, teams. Chỉ tính sự kiện hợp lệ; không cộng bàn phản lưới vào thành tích ghi bàn cá nhân. Thống nhất contract sự kiện với Quốc Khánh.

## Bắt đầu trên nhánh riêng

Người chưa có repository: clone trực tiếp nhánh được giao, ví dụ của Phát:
~~~powershell
git clone -b feat/phat-fixtures-mvc https://github.com/Dancode12345/He-Thong-Quan-Ly-Giai-BongDa.git
cd He-Thong-Quan-Ly-Giai-BongDa
git branch --show-current
~~~

Người đã có repository: dừng tiến trình, dùng git status trước; nếu có file chưa commit, sao lưu hoặc commit đúng nhánh trước khi chuyển. Nếu đã có thư mục java-web cũ chưa commit, giữ nguyên bản cũ, clone mới sang thư mục khác để so sánh, không dùng reset --hard hoặc clean -fd.

~~~powershell
git fetch origin
git switch feat/phat-fixtures-mvc
git branch --set-upstream-to=origin/feat/phat-fixtures-mvc
git pull --ff-only
git merge --ff-only origin/develop-java-mvc
~~~
Lệnh merge --ff-only sẽ dừng nếu có commit riêng. Khi đó trao đổi nhóm trưởng để merge thường và giải quyết xung đột; không force push. Thay tên nhánh bằng nhánh được phân công.

Sau khi đồng bộ, dùng .\run.cmd từ thư mục gốc để build/test/chạy. Xem java-web/README.md để cấu hình và khởi tạo DB riêng.

## Quy ước tránh xung đột

- Mỗi người tạo model/{package}, dao/{package}, service/{package}, controller/{package} và WEB-INF/views/{package}. Không tự sửa phần của người khác.
- Giữ URL public có sẵn; thao tác quản trị mới dưới /manage/{package}/..., route duy nhất, chỉ mở khi tích hợp filter bảo mật. Sử dụng contextPath/c:url thay vì hardcode /football.
- Duy Đan review mọi thay đổi pom.xml, schema, BaseReadServlet, header, footer, filter. Không đồng thời tự sửa 01_schema.sql; viết đề xuất migration mới có số thứ tự, nhóm trưởng duyệt.
- Khóa season_id là phạm vi chính; kiểm tra quyền trên mọi thao tác ghi bằng server. Coach chỉ thao tác đội của mình; referee chỉ trận được phân công; Admin/BTC trong phạm vi giải/mùa.
- Kết quả trận, diễn biến, cập nhật tiếp nhánh, biên bản và các cập nhật liên quan cần transaction, khóa phù hợp, validate liên kết cùng mùa/cùng đội.
- Đặc biệt: audit_logs phải append-only, cần tài khoản DB/quyền và service riêng; schema hiện tạo bảng chưa thực thi append-only. Không log password, session token, giấy tờ cá nhân.
- Không commit target/, dữ liệu SQL Server, mật khẩu, file giấy tờ, .env, server/goalazo.db hoặc mã ngoài phạm vi.
- Viết ít nhất test hợp lệ, không hợp lệ và phân quyền cho từng nghiệp vụ. Chạy .\mvnw.cmd clean verify (từ java-web) trước PR. Nếu test không chạy được, ghi rõ trong PR.
- Nội dung PR: mã module, chức năng, file/SQL ảnh hưởng, bằng chứng test, ảnh minh họa nếu có, ràng buộc còn thiếu.

~~~powershell
git status --short
git add java-web/src/main/java/vn/goalazo/dao/fixtures
# Thêm tường minh các file thuộc module đang thực hiện; không git add . 
git commit -m "MOD-04-03: implement round robin fixture generation"
git push -u origin HEAD
~~~
Tạo Pull Request từ nhánh riêng -> develop-java-mvc. Nhóm trưởng kiểm thử và hợp nhất; main giữ nguyên đến khi nghiệm thu sản phẩm.

## Mốc phối hợp

1. Cả nhóm dùng SQL Server 2022, T-SQL, database phát triển riêng; chạy WAR và kiểm tra health 21 bảng.
2. Song song làm các Model/DAO/service/test độc lập; Duy Đan hoàn tất auth/role/CSRF; Khánh hoàn tất roster đã duyệt.
3. Phát tích hợp fixture; Quốc Khánh và Fim tích hợp kết quả/sự kiện; Tiến tích hợp tin tức và xuất báo cáo.
4. Kiểm thử nghiệp vụ end-to-end từ tạo giải -> duyệt đội -> chia bảng -> sinh lịch -> kết quả -> BXH -> tổng kết.
