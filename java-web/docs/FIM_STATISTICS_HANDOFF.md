# MOD-06-01 và MOD-06-03 — Bàn giao hỗ trợ nhóm trưởng

Phần triển khai này được bổ sung theo yêu cầu nhóm trưởng trên nhánh feat/fim-statistics-mvc; không phải bằng chứng Fim đã tự lập trình.

## Cách dùng

- Đăng nhập tài khoản Admin/BTC được cấp quyền theo mùa hoặc trọng tài chính được phân công trận.
- Vào Điều hành > Ghi bàn & kiến tạo (/manage/statistics), chọn mùa giải và trận đang diễn ra. Đội hình phải được duyệt, cầu thủ phải đang trên sân.
- Ghi phút, loại bàn thắng/phản lưới, cầu thủ và kiến tạo (nếu có). Hủy chỉ sự kiện hợp lệ mới nhất trong toàn bộ diễn biến trận; thao tác hủy giữ lịch sử bằng is_valid=0.
- Trang Thống kê (/statistics) có hai bảng độc lập. Chỉ công bố thành tích từ trận kết thúc và có kết quả chính thức (nếu có biên bản, phải khóa và duyệt). Dữ liệu cũ không có biên bản vẫn được đọc.
- Sự kiện phản lưới lưu team_id của cầu thủ phản lưới, điểm diễn biến cộng cho đối phương; không cộng bàn cá nhân/kiến tạo. Không tính loạt luân lưu và trận xử thua. Đồng hạng theo chỉ tiêu chính, dùng chỉ tiêu phụ/tên/ID để ổn định thứ tự hiển thị.

## Hợp đồng tích hợp

Dùng schema hiện có: match_events, matches, players, teams, match_lineups, match_reports, match_officials, user_roles, audit_logs. Không thêm bảng hoặc migration. Ghi goal/own_goal riêng; không ghi yellow/red/substitution; không sửa điểm, tỷ số hoặc biên bản của module kết quả. Đếm tỷ số diễn biến để hỗ trợ kiểm tra, không tự chốt kết quả. Khi ghép nhánh Quốc Khánh giữ cơ chế khóa mùa -> trận và đồng bộ đường dẫn filter/menu, kiểm tra lại báo cáo Tiến dùng cùng chính sách thống kê.

Giới hạn: phút 0–180; sự kiện trùng hoàn toàn bị từ chối để tránh gửi lặp. URL quản trị không công khai. Phân quyền và CSRF được kiểm tra tại filter và giao dịch ghi; audit append-only. Kiểm thử Java và HTTP/SQL Server trên GitHub Actions; không dùng cơ sở dữ liệu thật cho smoke test.
