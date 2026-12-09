<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="moduleTitle" value="Sinh lịch vòng tròn"/><c:set var="moduleDescription" value="Kiểm tra cặp đấu trước khi lưu lịch chính thức."/><c:set var="moduleKicker" value="TỔ CHỨC THI ĐẤU · MOD-04-03"/><c:set var="moduleGroup" value="fixtures"/><c:set var="moduleSeason" value="${seasonId}"/>
<%@ include file="../system/module-start.jspf" %>
<c:set var="fixtureTab" value="roundrobin"/>
<%@ include file="module-tabs.jspf" %>
<div class="module-stats"><article class="site-surface module-stat"><span>ĐỘI ĐỦ ĐIỀU KIỆN</span><strong><c:out value="${teams.size()}"/></strong><small>Theo phạm vi đang chọn</small></article><article class="site-surface module-stat"><span>TRẬN DỰ KIẾN</span><strong><c:out value="${previewMatches.size()}"/></strong><small>Tính từ thuật toán</small></article><article class="site-surface module-stat"><span>THỂ THỨC</span><strong><c:out value="${doubleRoundRobin ? '2 lượt' : '1 lượt'}"/></strong><small>Cấu hình bên dưới</small></article></div><c:if test="${not empty param.msg}">
        <p class="auth-success" role="status">Thao tác thành công: <c:out value="${param.msg}" /></p>
    </c:if>
    <c:if test="${not empty param.error}">
        <p class="auth-error" role="alert">Lỗi: <c:out value="${param.error}" /></p>
    </c:if>
    <c:if test="${not empty errorMessage}">
        <p class="auth-error" role="alert">Lỗi: <c:out value="${errorMessage}" /></p>
    </c:if><section class="site-surface module-panel"><form class="module-form" method="get" action="<c:url value='/manage/fixtures/roundrobin'/>">
        <input type="hidden" name="seasonId" value="<c:out value='${seasonId}' />" />
        <p>
            <label for="groupId">Phạm vi bảng đấu:</label>
            <select id="groupId" name="groupId">
                <option value="">-- Toàn bộ đội đã duyệt của mùa giải (stage: roundrobin) --</option>
                <c:forEach var="g" items="${groups}">
                    <option value="${g.groupId}" <c:if test="${selectedGroupId eq g.groupId}">selected</c:if>>
                        <c:out value="${g.code}" /> - <c:out value="${g.name}" />
                    </option>
                </c:forEach>
            </select>

            <label for="doubleRoundRobin">Thể thức vòng tròn:</label>
            <select id="doubleRoundRobin" name="doubleRoundRobin">
                <option value="false" <c:if test="${not doubleRoundRobin}">selected</c:if>>1 lượt (Lượt đi)</option>
                <option value="true" <c:if test="${doubleRoundRobin}">selected</c:if>>2 lượt (Lượt đi &amp; Lượt về)</option>
            </select>

            <button type="submit">Xem trước lịch</button>
        </p>
    </form>

    <h2>Danh sách đội đủ điều kiện: <c:out value="${teams.size()}" /> đội</h2>
    <c:choose>
        <c:when test="${empty teams}">
            <p>Không có đội bóng nào ở trạng thái approved trong phạm vi đã chọn.</p>
        </c:when>
        <c:otherwise>
            <div class="table-scroll module-table"><table class="data-table">
                <thead>
                    <tr>
                        <th>ID đội</th>
                        <th>Tên đội</th>
                        <th>Tên viết tắt</th>
                        <th>Bảng</th>
                    </tr>
                </thead>
                <tbody>
                    <c:forEach var="t" items="${teams}">
                        <tr>
                            <td><c:out value="${t.teamId}" /></td>
                            <td><c:out value="${t.name}" /></td>
                            <td><c:out value="${t.shortName}" /></td>
                            <td>
                                <c:choose>
                                    <c:when test="${not empty t.groupCode}">
                                        <c:out value="${t.groupCode}" /> - <c:out value="${t.groupName}" />
                                    </c:when>
                                    <c:otherwise>Chưa gán bảng</c:otherwise>
                                </c:choose>
                            </td>
                        </tr>
                    </c:forEach>
                </tbody>
            </table></div>
        </c:otherwise>
    </c:choose>

    <h2>Xem trước lịch thi đấu dự kiến (<c:out value="${previewMatches.size()}" /> trận)</h2>
    <c:choose>
        <c:when test="${empty previewMatches}">
            <p>Cần ít nhất 2 đội đã duyệt để sinh lịch vòng tròn.</p>
        </c:when>
        <c:otherwise>
            <form class="module-form" method="post" action="<c:url value='/manage/fixtures/roundrobin'/>">
        <input type="hidden" name="csrf" value="<c:out value='${csrf}'/>" />
                <input type="hidden" name="seasonId" value="<c:out value='${seasonId}' />" />
                <c:if test="${not empty selectedGroupId}">
                    <input type="hidden" name="groupId" value="<c:out value='${selectedGroupId}' />" />
                </c:if>
                <input type="hidden" name="doubleRoundRobin" value="<c:out value='${doubleRoundRobin}' />" />

                <button type="submit" name="action" value="save_schedule">Lưu lịch thi đấu chính thức</button>
            </form>
            <br />

            <div class="table-scroll module-table"><table class="data-table">
                <thead>
                    <tr>
                        <th>Vòng</th>
                        <th>Trận số trong vòng</th>
                        <th>Giai đoạn (stage)</th>
                        <th>Đội chủ nhà</th>
                        <th>Đội khách</th>
                    </tr>
                </thead>
                <tbody>
                    <c:forEach var="m" items="${previewMatches}">
                        <tr>
                            <td><c:out value="${m.roundNumber}" /></td>
                            <td><c:out value="${m.matchOrderInRound}" /></td>
                            <td><c:out value="${m.stage}" /></td>
                            <td><c:out value="${m.homeTeamName}" /> (#<c:out value="${m.homeTeamId}" />)</td>
                            <td><c:out value="${m.awayTeamName}" /> (#<c:out value="${m.awayTeamId}" />)</td>
                        </tr>
                    </c:forEach>
                </tbody>
            </table></div>
        </c:otherwise>
    </c:choose></section>
<%@ include file="../system/module-end.jspf" %>
