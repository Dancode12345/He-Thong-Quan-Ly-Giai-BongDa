# Frontend JSP — thiết kế đồ án chuyên ngành
Reference: Dancode12345/Do-An-Chuyen-Nganh, develop @ 3c109af07109e41c5c9dd24a8bb0657f15c0ed15.
- Sử dụng CSS thiết kế gốc (loại bỏ Tailwind build directives, đổi URL tài nguyên về local), CSS tin tức/điều lệ, logo WebP, stadium SVG và CSS adapter cho JSP.
- Navbar responsive, thanh chọn mùa, score rail, slider ba slide, shortcut, tin nổi bật, chỉ số, bảng xếp hạng tạm tính, ghi bàn và dải đội bóng. JS local, hỗ trợ reduced motion, tạm dừng khi hover/focus. Lọc danh sách trong trình duyệt trên tối đa 500 bản ghi đã tải. Không dùng Node/React, CDN hay dữ liệu giả.
- Giữ route public, SQL Server 21 bảng, bộ lọc read-only. Bổ sung truy vấn chỉ đọc cho các view model trang chủ (tối đa 60 trận, 3 tin), không mở thao tác ghi hoặc thay đổi schema. Nút Đăng nhập bị disable cho đến khi auth được tích hợp.
- Giao diện tham chiếu gần nhất trong phạm vi dữ liệu hiện có; không sao chép dữ liệu, video, chức năng CRUD, sơ đồ knockout, champion, chi tiết cầu thủ/đội/trận hoặc quản trị khi module chưa có. Tin chưa có ảnh dùng placeholder đúng kiểu portal, không bịa ảnh.
