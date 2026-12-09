<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="../header.jspf" %>
<section class="home-hero page-hero">
    <div class="home-field-lines"></div>
    <div class="page-hero-copy">
        <p class="hero-feature-kicker">ĐĂNG KÝ ĐỘI HÌNH TRẬN ĐẤU (MOD-03-04)</p>
        <h1>Đội hình thi đấu chính thức &amp; dự bị</h1>
        <p>Trận đấu #<c:out value="${matchId}"/> · Đội bóng #<c:out value="${teamId}"/></p>
    </div>
</section>

<c:if test="${canSubmitLineup and not empty roster}"><section class="site-surface pad"><h2>Nộp đội hình</h2>
<form method="post" action="<c:url value='/manage/teams/lineups'/>"><input type="hidden" name="csrf" value="<c:out value='${csrf}'/>"><input type="hidden" name="action" value="submit_lineup"><input type="hidden" name="matchId" value="${matchId}"><input type="hidden" name="teamId" value="${teamId}">
<div class="table-scroll"><table><thead><tr><th>Cầu thủ</th><th>Vị trí</th><th>Đăng ký</th><th>Đội trưởng</th></tr></thead><tbody><c:forEach var="p" items="${roster}"><c:if test="${p.eligible and not empty p.jerseyNumber}"><tr><td><c:out value="${p.jerseyNumber}"/> · <c:out value="${p.fullName}"/><input type="hidden" name="playerId" value="${p.playerId}"></td><td><c:out value="${p.position}"/></td><td><select name="selectionType"><option value="omit">Không chọn</option><option value="starter">Đá chính</option><option value="substitute">Dự bị</option></select></td><td><input type="radio" name="captainPlayerId" value="${p.playerId}" required></td></tr></c:if></c:forEach></tbody></table></div><button class="site-button site-button-primary" type="submit">Nộp đội hình</button></form></section></c:if>
<section class="site-surface pad">
    <h2>Đội hình đã nộp (${lineup.size()})</h2>
    <c:choose>
        <c:when test="${empty lineup}">
            <div class="ui-empty">
                <p>Chưa có đội hình được đăng ký cho trận đấu này.</p>
            </div>
        </c:when>
        <c:otherwise>
            <div class="table-scroll">
                <table>
                    <thead>
                        <tr>
                            <th scope="col">Số áo</th>
                            <th scope="col">Cầu thủ</th>
                            <th scope="col">Vị trí</th>
                            <th scope="col">Vai trò</th>
                            <th scope="col">Đội trưởng</th>
                            <th scope="col">Trạng thái</th>
                        </tr>
                    </thead>
                    <tbody>
                        <c:forEach items="${lineup}" var="e">
                            <tr>
                                <td><c:out value="${e.jerseyNumber}"/></td>
                                <td><c:out value="${e.playerName}"/></td>
                                <td><c:out value="${e.position}"/></td>
                                <td><c:out value="${e.selectionType eq 'starter' ? 'Đá chính' : 'Dự bị'}"/></td>
                                <td><c:out value="${e.captain ? 'C' : '—'}"/></td>
                                <td><span class="status-tag"><c:out value="${empty e.approvedAt ? 'Chờ duyệt' : 'Đã duyệt'}"/></span></td>
                            </tr>
                        </c:forEach>
                    </tbody>
                </table>
            </div>
            <c:if test="${canApproveLineup}"><form method="post" action="<c:url value='/manage/teams/lineups'/>">
        <input type="hidden" name="csrf" value="<c:out value='${csrf}'/>">
                <input type="hidden" name="action" value="approve_lineup">
                <input type="hidden" name="matchId" value="<c:out value='${matchId}'/>">
                <input type="hidden" name="teamId" value="<c:out value='${teamId}'/>">
                <button class="site-button site-button-primary" type="submit">Phê duyệt đội hình</button>
            </form></c:if>
        </c:otherwise>
    </c:choose>
</section>
<%@ include file="../footer.jspf" %>
