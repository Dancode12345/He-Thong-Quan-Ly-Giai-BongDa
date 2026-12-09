<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="../header.jspf" %>
<div class="module-public">
<section class="home-hero page-hero"><div class="home-field-lines"></div><div class="page-hero-copy">
<p class="hero-feature-kicker">TRUNG TÂM THỐNG KÊ</p><h1>Vua phá lưới &amp; vua kiến tạo</h1><p><c:out value="${seasonLabel}"/></p></div></section>
<p class="muted">Chỉ tính bàn thắng và kiến tạo hợp lệ ở trận đã kết thúc có kết quả chính thức. Không tính phản lưới, loạt luân lưu, sự kiện đã hủy hoặc trận xử thua. Cùng thành tích được xếp đồng hạng.</p>
<nav class="center-tabs center-links site-surface" aria-label="Bảng thống kê"><a class="center-tab" href="#goals">Vua phá lưới</a><a class="center-tab" href="#assists">Vua kiến tạo</a></nav>
<c:forTokens var="kind" items="goals,assists" delims=",">
<c:set var="ranking" value="${kind eq 'goals' ? scorers : assistLeaders}"/>
<section id="${kind}" class="site-surface module-panel" data-filter-root>
<h2><c:choose><c:when test="${kind eq 'goals'}">Bảng vua phá lưới</c:when><c:otherwise>Bảng vua kiến tạo</c:otherwise></c:choose></h2>
<c:choose><c:when test="${empty ranking}"><div class="ui-empty"><p>Chưa có dữ liệu công bố.</p></div></c:when><c:otherwise>
<div class="filter-grid"><label>Tìm cầu thủ hoặc đội bóng<input type="search" data-search class="site-select" placeholder="Tên cầu thủ, đội bóng"></label><button class="site-button site-button-secondary" type="button" data-reset>Xóa bộ lọc</button></div>
<div class="table-scroll module-table"><table><thead><tr><th scope="col">Hạng</th><th scope="col">Cầu thủ</th><th scope="col">Đội bóng</th><th scope="col">Bàn thắng</th><th scope="col">Kiến tạo</th></tr></thead><tbody>
<c:forEach var="row" items="${ranking}"><tr data-filter-item><td><c:out value="${row.rank}"/></td><td><c:out value="${row.player.playerName}"/></td><td><c:out value="${row.player.teamName}"/></td><td><c:out value="${row.player.goals}"/></td><td><c:out value="${row.player.assists}"/></td></tr></c:forEach>
</tbody></table></div><p data-filter-empty hidden>Không có cầu thủ phù hợp.</p></c:otherwise></c:choose>
</section></c:forTokens>
</div>
<%@ include file="../footer.jspf" %>
