# Bàn giao mã nguồn và đối chiếu đóng góp — 09/12/2026

Bản sản phẩm dùng Java MVC / SQL Server 2022, triển khai Render từ develop-java-mvc. Mốc mã nguồn tối ưu V3: `729143463783f0b99ebe30c0d58bffa0bc08905b` (PR #13).

## Minh chứng trước khi đồng bộ nhánh
| Thành viên | Nhánh | HEAD trước đồng bộ | Commit nghiệp vụ tiêu biểu | Tài khoản tác giả | Module được giao | Ghi chú |
|---|---|---|---|---|---:|---|
| Nại Thành Duy Đan | feat/duydan-competitions-mvc | [b522362](https://github.com/Dancode12345/He-Thong-Quan-Ly-Giai-BongDa/commit/b5223623d309c6a4d043afe3c5e83a617952e716) | [6a7d28a](https://github.com/Dancode12345/He-Thong-Quan-Ly-Giai-BongDa/commit/6a7d28a) | Dancode12345 | 9 | PR #6; nền tảng, giải/mùa, hệ thống |
| Nguyễn Thanh Phát | feat/phat-fixtures-mvc | [62502f7](https://github.com/Dancode12345/He-Thong-Quan-Ly-Giai-BongDa/commit/62502f7cbc4ecc81566dec71d5ef7a81ee0ee692) | [4548251](https://github.com/Dancode12345/He-Thong-Quan-Ly-Giai-BongDa/commit/4548251) | minato2308 | 6 | MOD-04; trưởng nhóm sửa tích hợp bf6cccd, 62502f7 |
| Võ Huy Khánh | feat/huykhanh-teams-mvc | [957b63a](https://github.com/Dancode12345/He-Thong-Quan-Ly-Giai-BongDa/commit/957b63aa0178bce9e4d83378c1751b47c498187f) | [957b63a](https://github.com/Dancode12345/He-Thong-Quan-Ly-Giai-BongDa/commit/957b63a) | huykhanh046 | 8 | PR #8; MOD-02, MOD-03 |
| Nguyễn Quốc Khánh | feat/quockhanh-results-mvc | [c0202da](https://github.com/Dancode12345/He-Thong-Quan-Ly-Giai-BongDa/commit/c0202da2acd9d6249e36f67423ee89138141c568) | [b6229cb](https://github.com/Dancode12345/He-Thong-Quan-Ly-Giai-BongDa/commit/b6229cb) | khanh1717 | 8 | PR #7; trưởng nhóm bổ sung sửa tích hợp và kiểm thử |
| Phan Minh Tiến | feat/tien-news-mvc | [c20343f](https://github.com/Dancode12345/He-Thong-Quan-Ly-Giai-BongDa/commit/c20343f1e5184b412744f28be3863f3f4bed48c7) | [41cab8d](https://github.com/Dancode12345/He-Thong-Quan-Ly-Giai-BongDa/commit/41cab8d) | Phanminhtien28 | 3 | Đã có trong develop; PR #10 vẫn mở, đích main; không merge lại |
| Xayyasing Fim | feat/fim-statistics-mvc | [7defa94](https://github.com/Dancode12345/He-Thong-Quan-Ly-Giai-BongDa/commit/7defa945bf6a176aaa1a386523219ae4a017bf38) | [72c813b](https://github.com/Dancode12345/He-Thong-Quan-Ly-Giai-BongDa/commit/72c813b) | Dancode12345 | 2 | Duy Đan làm thay; chưa có commit cá nhân Fim được xác nhận |

Cả 6 nhánh có ahead_by=0 so với mốc V3, lần lượt behind_by 45, 39, 50, 39, 39, 40 theo thứ tự bảng. Việc đồng bộ fast-forward không tạo thêm đóng góp cá nhân, không sửa tác giả hoặc lịch sử commit. Số module là số được phân công (36), không phải số nghiệm thu đầy đủ hay tỷ lệ đóng góp. Fim được giao 2 module; hai commit nghiệp vụ trên nhánh mang tác giả Dancode12345. Quốc Khánh phối hợp phân tích và nghiệp vụ kết quả; không gán commit thống kê cho Quốc Khánh khi lịch sử Git không thể hiện điều đó. Các mốc commit không chứng minh số giờ làm, chất lượng hay mức độ hoàn thành cá nhân.

## Phiên bản vận hành
- SQL Server: 21 bảng gốc + result_ban_served và result_event_state (07_results_review.sql) = 23. Các script 06 và 07 bổ sung cấu hình giải và duyệt kết quả.
- Render: Docker, Tomcat 10.1 / Java 17. Health kỳ vọng status=ok, database=true, tables=23, expectedTables=23, competitionProfile=true, resultReview=true.
- PR #11 HikariCP; #12 gộp SQL trang chủ/health; #13 cache công khai 10 giây, kiểm tra công bố mùa giải và đăng ký mới mỗi lần, vô hiệu hóa cache sau POST hợp lệ, GZIP tài nguyên tĩnh, giới hạn 24 HTTP worker.
- Đo từ PowerShell của người dùng: 5 lượt trang chủ HTTP 200; 2.405528, 0.561571, 0.594986, 0.764146, 0.751777 giây. Trung bình toàn bộ 1.015602 giây; 4 lượt sau 0.668120 giây. Chỉ đo phản hồi HTML, không phải toàn bộ trải nghiệm hoặc tải đồng thời.
- Giới hạn: Render Free có cold start, cache công khai có thể trễ khoảng 10 giây; chưa xác nhận nghiệm thu đầy đủ 36 module. Không công bố bí mật kết nối hoặc hồ sơ định danh. Kết nối Somee demo đang dùng trustServerCertificate=true; sản xuất cần xác thực chứng chỉ.

## Quy ước sau bàn giao
Giữ nguyên lịch sử commit; không force push, không giả lập commit cá nhân. Dùng develop-java-mvc làm nhánh tích hợp và triển khai; PR #10 đích main là PR cũ không phải đường triển khai hiện tại. Kiểm tra git status trước khi đồng bộ local. Nếu có commit chưa đẩy, bảo toàn công việc và phối hợp giải quyết xung đột.
