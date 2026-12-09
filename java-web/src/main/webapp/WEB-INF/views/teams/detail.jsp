<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="../header.jspf" %>
<div class="module-public">
<section class="home-hero page-hero">
    <div class="home-field-lines"></div>
    <div class="page-hero-copy">
        <p class="hero-feature-kicker">
            <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true"><use href="<c:url value='/assets/portal/icons.svg'/>#shield"/></svg>
            HỒ SƠ ĐỘI BÓNG CHÍNH THỨC
        </p>
        <h1><c:out value="${team.name}"/></h1>
        <p>
            <c:if test="${not empty team.shortName}"><c:out value="${team.shortName}"/> · </c:if>
            <c:if test="${not empty team.groupCode}">Bảng <c:out value="${team.groupCode}"/> · </c:if>
            <c:out value="${empty team.city ? 'Tỉnh Khánh Hòa' : team.city}"/>
        </p>
    </div>
</section>

<section class="site-surface module-panel">
    <h2>Thông tin câu lạc bộ &amp; trang phục</h2>
    <div class="club-card-stats">
        <div>
            <strong><c:out value="${empty team.coachName ? 'Đang cập nhật' : team.coachName}"/></strong>
            <span>HLV trưởng</span>
        </div>
        <div>
            <strong><c:out value="${empty team.homeColor ? '—' : team.homeColor}"/></strong>
            <span>Áo sân nhà</span>
        </div>
        <div>
            <strong><c:out value="${empty team.awayColor ? '—' : team.awayColor}"/></strong>
            <span>Áo sân khách</span>
        </div>
    </div>
</section>

<section class="site-surface module-panel">
    <h2>Danh sách cầu thủ đủ điều kiện thi đấu (${players.size()})</h2>
    <c:choose>
        <c:when test="${empty players}">
            <div class="ui-empty">
                <svg class="ui-icon" viewBox="0 0 24 24" aria-hidden="true"><use href="<c:url value='/assets/portal/icons.svg'/>#users"/></svg>
                <p>Chưa có cầu thủ đủ điều kiện được công bố.</p>
            </div>
        </c:when>
        <c:otherwise>
            <div class="table-scroll module-table">
                <table>
                    <thead>
                        <tr>
                            <th scope="col">Số áo</th>
                            <th scope="col">Họ và tên</th>
                            <th scope="col">Vị trí</th>
                            <th scope="col">Trạng thái</th>
                        </tr>
                    </thead>
                    <tbody>
                        <c:forEach items="${players}" var="p">
                            <tr>
                                <td><c:out value="${empty p.jerseyNumber ? '—' : p.jerseyNumber}"/></td>
                                <td><c:out value="${p.fullName}"/></td>
                                <td><c:out value="${empty p.position ? '—' : p.position}"/></td>
                                <td><span class="status-tag">Đủ điều kiện</span></td>
                            </tr>
                        </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
    <p class="muted">
        <a href="<c:url value='/teams'><c:if test='${not empty selectedSeason}'><c:param name='season' value='${selectedSeason}'/></c:if></c:url>">&larr; Quay lại danh sách đội bóng</a>
    </p>
</section>
</div>
<%@ include file="../footer.jspf" %>
