<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="moduleTitle" value="Ghi bàn, kiến tạo & phản lưới"/><c:set var="moduleDescription" value="Ghi nhận sự kiện hợp lệ và theo dõi diễn biến trận đấu."/><c:set var="moduleKicker" value="DIỄN BIẾN TRẬN ĐẤU · MOD-06-01"/><c:set var="moduleGroup" value="statistics"/><c:set var="moduleSeason" value="${seasonId}"/>
<%@ include file="../system/module-start.jspf" %>
<div class="module-stats"><article class="site-surface module-stat"><span>TRẬN ĐẤU</span><strong><c:out value="${empty matches ? 0 : matches.size()}"/></strong><small>Trong phạm vi được quản lý</small></article></div><section class="site-surface module-panel">
<c:if test="${param.saved eq '1'}"><p class="auth-success" role="status">Đã lưu sự kiện.</p></c:if>
<c:choose><c:when test="${empty availableSeasons}"><p class="workspace-empty">Bạn chưa có mùa giải được phân quyền ghi sự kiện.</p></c:when><c:otherwise>
<form class="workspace-select" method="get" action="<c:url value='/manage/statistics'/>"><label>Mùa giải<select name="season" class="site-select" required><c:forEach var="s" items="${availableSeasons}"><option value="${s.id}" <c:if test="${s.id eq seasonId}">selected</c:if>><c:out value="${s.label}"/></option></c:forEach></select></label><button type="submit" class="ref-secondary">Chọn</button></form>
<form class="workspace-select" method="get" action="<c:url value='/manage/statistics'/>"><input type="hidden" name="season" value="${seasonId}"><label>Trận đấu<select name="match" class="site-select" required><option value="">Chọn trận</option><c:forEach var="m" items="${matches}"><option value="${m.match_id}" <c:if test="${m.match_id eq selected.match_id}">selected</c:if>><c:out value="${m.home_name}"/> – <c:out value="${m.away_name}"/> (<c:out value="${m.status}"/>)</option></c:forEach></select></label><button type="submit" class="ref-secondary">Xem trận</button></form>
<c:if test="${not empty selected}"><h2><c:out value="${selected.home_name}"/> – <c:out value="${selected.away_name}"/></h2>
<p>Diễn biến đã ghi: <strong><c:out value="${homeGoals}"/> – <c:out value="${awayGoals}"/></strong> (không thay thế tỷ số được duyệt trong biên bản).</p>
<c:choose><c:when test="${editable and not empty players}">
<form class="reference-fields workspace-editor" method="post" action="<c:url value='/manage/statistics'/>">
<input type="hidden" name="csrf" value="<c:out value='${csrf}'/>"><input type="hidden" name="season" value="${seasonId}"><input type="hidden" name="match" value="${selected.match_id}"><input type="hidden" name="action" value="record">
<label>Phút thi đấu<input name="minute" type="number" min="0" max="180" required></label>
<label>Loại sự kiện<select name="type" required><option value="goal">Bàn thắng</option><option value="own_goal">Phản lưới nhà</option></select></label>
<label>Cầu thủ<select name="player" required><option value="">Chọn cầu thủ</option><c:forEach var="p" items="${players}"><option value="${p.player_id}"><c:out value="${p.team_name}"/> · <c:out value="${p.jersey_number}"/> · <c:out value="${p.full_name}"/></option></c:forEach></select></label>
<label>Kiến tạo<select name="assist"><option value="">Không có</option><c:forEach var="p" items="${players}"><option value="${p.player_id}"><c:out value="${p.team_name}"/> · <c:out value="${p.jersey_number}"/> · <c:out value="${p.full_name}"/></option></c:forEach></select></label>
<p class="reference-span muted">Kiến tạo phải cùng đội, khác người ghi bàn; bàn phản lưới không có kiến tạo. Chỉ cầu thủ trong đội hình được duyệt và đang trên sân mới được chọn.</p>
<div class="reference-span"><button class="ref-primary" type="submit">Ghi sự kiện</button></div></form>
</c:when><c:when test="${editable}"><p>Chưa có cầu thủ hợp lệ đang trên sân. Kiểm tra đội hình đã duyệt.</p></c:when><c:otherwise><p>Chỉ xem: trận chưa diễn ra, đã kết thúc hoặc biên bản đã gửi / khóa.</p></c:otherwise></c:choose>
<h3>Diễn biến bàn thắng</h3>
<c:choose><c:when test="${empty events}"><p class="workspace-empty">Chưa ghi nhận bàn thắng.</p></c:when><c:otherwise>
<div class="table-scroll module-table"><table><thead><tr><th>Phút</th><th>Loại</th><th>Đội cầu thủ</th><th>Cầu thủ</th><th>Kiến tạo</th><th>Thao tác</th></tr></thead><tbody>
<c:forEach var="e" items="${events}"><tr><td><c:out value="${e.minute}"/></td><td>${e.event_type eq 'own_goal' ? 'Phản lưới' : 'Bàn thắng'}</td><td><c:out value="${e.team_name}"/></td><td><c:out value="${e.player_name}"/></td><td><c:out value="${e.assist_name}"/></td><td>
<c:if test="${editable and e.can_undo eq 1}"><form method="post" action="<c:url value='/manage/statistics'/>" data-confirm="Hủy sự kiện mới nhất?"><input type="hidden" name="csrf" value="<c:out value='${csrf}'/>"><input type="hidden" name="season" value="${seasonId}"><input type="hidden" name="match" value="${selected.match_id}"><input type="hidden" name="action" value="undo"><input type="hidden" name="event" value="${e.event_id}"><button class="ref-secondary" type="submit">Hủy</button></form></c:if></td></tr></c:forEach>
</tbody></table></div></c:otherwise></c:choose></c:if>
</c:otherwise></c:choose></section>
<%@ include file="../system/module-end.jspf" %>
