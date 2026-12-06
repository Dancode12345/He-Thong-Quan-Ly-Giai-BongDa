<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="header.jspf" %>
<section class="hero hero-field"><div class="hero-copy">
<span class="pill lime">⚽ <c:out value="${empty seasonLabel ? 'CỔNG THÔNG TIN BÓNG ĐÁ' : seasonLabel}"/></span>
<h1>HỆ THỐNG QUẢN LÝ GIẢI BÓNG ĐÁ TỈNH KHÁNH HÒA</h1>
<p>Lịch thi đấu, kết quả, bảng xếp hạng, tin tức và thống kê giải đấu trên một nền tảng.</p>
<div class="actions"><a class="action lime" href="<c:url value='/competitions'/>">Xem giải đấu</a><a class="action outline" href="<c:url value='/fixtures'/>">Lịch thi đấu</a></div>
</div><div class="hero-side"><div class="notice"><strong>Lưu ý:</strong> Dữ liệu mẫu phục vụ phát triển và kiểm thử, không phải kết quả chính thức.</div>
<c:choose><c:when test="${not empty featured}">
<article class="match-feature"><div class="eyebrow">TRẬN ĐẤU NỔI BẬT</div><span class="match-status"><c:out value="${featured[5]}"/></span>
<div class="match-grid"><div class="club"><img alt="" width="72" height="72" src="<c:url value="${'/assets/v1/teams/'.concat(empty teamLogos[featured[1]] ? 'default.svg' : teamLogos[featured[1]])}"/>"><strong><c:out value="${featured[0]}"/></strong></div>
<div class="score"><c:out value="${featured[4]}"/></div>
<div class="club"><img alt="" width="72" height="72" src="<c:url value="${'/assets/v1/teams/'.concat(empty teamLogos[featured[3]] ? 'default.svg' : teamLogos[featured[3]])}"/>"><strong><c:out value="${featured[2]}"/></strong></div></div>
<p class="muted"><c:out value="${featured[6]}"/> · <c:out value="${featured[7]}"/></p><a class="text-link" href="<c:url value='/results'><c:param name='season' value='${selectedSeason}'/></c:url>">Kết quả thi đấu →</a></article>
</c:when><c:otherwise><div class="match-feature"><h2>Trung tâm trận đấu</h2><p><c:choose><c:when test="${dataUnavailable}">Chưa kết nối được cơ sở dữ liệu. <a href="<c:url value='/api/health'/>">Kiểm tra SQL Server</a></c:when><c:otherwise>Chưa có trận đấu được công bố.</c:otherwise></c:choose></p></div></c:otherwise></c:choose>
</div></section>
<%@ include file="season-filter.jspf" %>
<section class="section"><div class="section-heading"><div><p class="eyebrow">BẢNG TIN</p><h2>Sự kiện nổi bật</h2></div><a class="action navy" href="<c:url value='/news'><c:if test='${not empty selectedSeason}'><c:param name='season' value='${selectedSeason}'/></c:if></c:url>">Xem tất cả</a></div>
<div class="news-grid"><c:forEach var="article" items="${homeNews}"><article class="news-card"><img src="<c:url value='/assets/v1/field.jpg'/>" alt="Ảnh minh họa giải đấu" loading="lazy"><div class="card-body"><span class="pill lime"><c:out value="${article[1]}"/></span><p class="muted"><c:out value="${article[2]}"/></p><h3><c:out value="${article[0]}"/></h3><p><c:out value="${article[3]}"/></p><a class="text-link" href="<c:url value='/news'><c:param name='season' value='${selectedSeason}'/></c:url>">Xem bảng tin →</a></div></article></c:forEach></div>
<c:if test="${empty homeNews}"><p class="empty">Chưa có tin tức được công bố.</p></c:if></section>
<section class="section standings-section"><div class="section-heading"><div><p class="eyebrow">STANDINGS</p><h2>Bảng xếp hạng giải đấu</h2><p class="muted">Tạm tính theo điểm, hiệu số và bàn thắng; chỉ tính trận vòng bảng/vòng tròn đã kết thúc. Chưa áp dụng toàn bộ tiêu chí đối đầu và quyết định kỷ luật.</p></div></div>
<div class="standings-grid"><c:forEach items="${groupStandings}" var="group"><article><h3 class="group-title"><span class="dot"></span><c:out value="${group.key}"/></h3><div class="table-wrap"><table class="compact"><thead><tr><th>#</th><th>Đội bóng</th><th>Tr</th><th>T</th><th>H</th><th>B</th><th>HS</th><th>Đ</th></tr></thead><tbody>
<c:forEach items="${group.value}" var="row" varStatus="n"><tr><td>${n.count}</td><td><c:out value="${row[1]}"/></td><td>${row[3]}</td><td>${row[4]}</td><td>${row[5]}</td><td>${row[6]}</td><td>${row[7]}</td><td class="points">${row[8]}</td></tr></c:forEach>
</tbody></table></div></article></c:forEach></div>
<c:if test="${empty groupStandings}"><div class="empty">Chưa có bảng xếp hạng.</div></c:if></section>
<%@ include file="footer.jspf" %>
