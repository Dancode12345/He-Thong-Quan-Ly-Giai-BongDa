<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="header.jspf" %>
<section class="hero"><p class="eyebrow">NỀN TẢNG DÙNG CHUNG · MVC</p><h1>Quản lý giải bóng đá tỉnh Khánh Hòa</h1>
<p>Tra cứu giải đấu, đội bóng, lịch thi đấu và kết quả. Đây là nền tảng để 6 thành viên triển khai các module theo báo cáo.</p>
<a class="action" href="<c:url value='/competitions'/>">Xem giải đấu</a> <a class="action secondary" href="<c:url value='/api/health'/>">Kiểm tra SQL Server</a></section>
<section class="cards"><article><h2>Giải đấu</h2><p>Quản lý mùa giải, điều lệ và đội đăng ký.</p><a href="<c:url value='/teams'/>">Danh sách đội bóng</a></article>
<article><h2>Trung tâm trận đấu</h2><p>Lịch và kết quả thi đấu theo mùa.</p><a href="<c:url value='/fixtures'/>">Lịch thi đấu</a></article>
<article><h2>Thông tin giải</h2><p>Tin tức, điều lệ và thống kê.</p><a href="<c:url value='/news'/>">Tin tức</a></article></section>
<%@ include file="footer.jspf" %>
