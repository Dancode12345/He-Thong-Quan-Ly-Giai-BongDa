# Giao diện dùng chung V1 (JSP)
Khôi phục palette, logo, thẻ trận, bảng tin, đội bóng và bố cục bảng xếp hạng từ bản React V1. Không dùng React runtime, mock data, CDN hoặc localStorage cho Java MVC. Ảnh/logo được sao chép bằng cùng Git blob từ public/logodoi/BTT.jpg, public/gallery/10doi.jpg, public/LOGO_NEW. Ảnh bài viết hiện là ảnh minh họa dùng chung; upload và quản lý ảnh thuộc các module sau.
- JSP: dùng header.jspf, footer.jspf, season-filter.jspf và assets/app.css. Dùng c:url, c:out cho URL và dữ liệu động. Không thêm script inline hoặc HTML thô từ DB.
- Các route public giữ nguyên. Trang chủ chọn mùa công khai, truy vấn SQL Server qua HomeDao, hiển thị dữ liệu trống khi chưa có DB. Bảng xếp hạng là tạm tính; đối đầu, xử phạt và tiêu chí chính thức thuộc MOD-05.
- Ảnh đội dựa trên mã đội allowlist trong TeamLogos; mã mới dùng logo mặc định đến khi MOD-02 có upload an toàn.
- Không sao chép video lớn, dữ liệu cá nhân hoặc thông tin liên hệ không được xác nhận.
- Không thay đổi schema trong giai đoạn giao diện. Các thành viên thêm view theo package của mình; không tự sửa layout chung.
