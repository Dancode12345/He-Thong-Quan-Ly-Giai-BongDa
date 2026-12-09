<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="moduleTitle" value="Xếp sân & giờ thi đấu"/><c:set var="moduleDescription" value="Điều phối sân, giờ và trạng thái lịch thi đấu."/><c:set var="moduleKicker" value="TỔ CHỨC THI ĐẤU · MOD-04-05"/><c:set var="moduleGroup" value="fixtures"/><c:set var="moduleSeason" value="${seasonId}"/>
<%@ include file="../system/module-start.jspf" %>
<c:set var="fixtureTab" value="schedule"/>
<%@ include file="module-tabs.jspf" %>
<div class="module-stats"><article class="site-surface module-stat"><span>TRẬN ĐẤU</span><strong><c:out value="${matches.size()}"/></strong><small>Trong mùa giải</small></article><article class="site-surface module-stat"><span>SÂN THI ĐẤU</span><strong><c:out value="${venues.size()}"/></strong><small>Sân đang hoạt động</small></article></div><c:if test="${not empty param.msg}">
        <p class="auth-success" role="status">Thao tác thành công: <c:out value="${param.msg}" /></p>
    </c:if>
    <c:if test="${not empty param.error}">
        <p class="auth-error" role="alert">Lỗi: <c:out value="${param.error}" /></p>
    </c:if>
    <c:if test="${not empty errorMessage}">
        <p class="auth-error" role="alert">Lỗi: <c:out value="${errorMessage}" /></p>
    </c:if><section class="site-surface module-panel"><form class="module-form" method="post" action="<c:url value='/manage/fixtures/schedule'/>">
        <input type="hidden" name="csrf" value="<c:out value='${csrf}'/>" />
        <input type="hidden" name="seasonId" value="<c:out value='${seasonId}' />" />
        <p>
            <label for="venueName">Nhập tên sân mới:</label>
            <input id="venueName" type="text" name="venueName" placeholder="VD: Sân 19/8 Nha Trang" required />
            <button type="submit" name="action" value="add_venue">Thêm sân</button>
        </p>
    </form>

    <c:choose>
        <c:when test="${empty matches}">
            <p>Mùa giải này chưa có trận đấu nào trong bảng <code>matches</code>.</p>
        </c:when>
        <c:otherwise>
            <div class="table-scroll module-table"><table class="data-table">
                <thead>
                    <tr>
                        <th>ID trận</th>
                        <th>Vòng / Giai đoạn</th>
                        <th>Cặp đấu</th>
                        <th>Sân thi đấu</th>
                        <th>Thời gian</th>
                        <th>Trạng thái</th>
                        <th>Thao tác</th>
                    </tr>
                </thead>
                <tbody>
                    <c:forEach var="m" items="${matches}">
                        <tr>
                            <td><form id="match-${m.matchId}" method="post" action="<c:url value='/manage/fixtures/schedule'/>">
        <input type="hidden" name="csrf" value="<c:out value='${csrf}'/>" />
                                <input type="hidden" name="seasonId" value="<c:out value='${seasonId}' />" />
                                <input type="hidden" name="matchId" value="<c:out value='${m.matchId}' />" />

                                </form>#<c:out value="${m.matchId}" /></td>
                                <td>
                                    Vòng <c:out value="${m.roundNumber}" /> (<c:out value="${m.stage}" />)
                                    <c:if test="${not empty m.groupCode}">
                                        <br />Bảng <c:out value="${m.groupCode}" />
                                    </c:if>
                                </td>
                                <td>
                                    <c:out value="${not empty m.homeTeamName ? m.homeTeamName : 'Chờ đội'}" />
                                    vs
                                    <c:out value="${not empty m.awayTeamName ? m.awayTeamName : 'Chờ đội'}" />
                                </td>
                                <td>
                                    <select form="match-${m.matchId}" name="venueId">
                                        <option value="">-- Chưa chọn sân --</option>
                                        <c:forEach var="v" items="${venues}">
                                            <option value="${v.key}" <c:if test="${m.venueId eq v.key}">selected</c:if>>
                                                <c:out value="${v.value}" />
                                            </option>
                                        </c:forEach>
                                    </select>
                                </td>
                                <td>
                                    <input form="match-${m.matchId}" type="datetime-local" name="scheduledAt" value="<c:out value='${m.scheduledAtInputValue}' />" />
                                </td>
                                <td>
                                    <select form="match-${m.matchId}" name="status">
                                        <option value="upcoming" <c:if test="${m.status eq 'upcoming'}">selected</c:if>>Sắp diễn ra</option>
                                        <option value="live" disabled <c:if test="${m.status eq 'live'}">selected</c:if>>Đang diễn ra</option>
                                        <option value="finished" disabled <c:if test="${m.status eq 'finished'}">selected</c:if>>Đã kết thúc</option>
                                        <option value="cancelled" <c:if test="${m.status eq 'cancelled'}">selected</c:if>>Đã hủy</option>
                                    </select>
                                </td>
                                <td>
                                    <button form="match-${m.matchId}" type="submit" <c:if test="${m.status ne 'upcoming'}">disabled</c:if> name="action" value="save_schedule">Lưu lịch</button>
                                    <button form="match-${m.matchId}" type="submit" <c:if test="${m.status ne 'upcoming'}">disabled</c:if> name="action" value="postpone">Hoãn (gỡ giờ/sân)</button>
                                    <button form="match-${m.matchId}" type="submit" <c:if test="${m.status ne 'upcoming'}">disabled</c:if> name="action" value="cancel">Hủy trận</button>
                                </td>
                            
                        </tr>
                    </c:forEach>
                </tbody>
            </table></div>
        </c:otherwise>
    </c:choose></section>
<%@ include file="../system/module-end.jspf" %>
