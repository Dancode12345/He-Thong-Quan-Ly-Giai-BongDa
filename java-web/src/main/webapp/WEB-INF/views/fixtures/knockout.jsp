<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="moduleTitle" value="Sinh nhánh loại trực tiếp"/><c:set var="moduleDescription" value="Chọn hạt giống và xem trước các vòng đấu."/><c:set var="moduleKicker" value="TỔ CHỨC THI ĐẤU · MOD-04-04"/><c:set var="moduleGroup" value="fixtures"/><c:set var="moduleSeason" value="${seasonId}"/>
<%@ include file="../system/module-start.jspf" %>
<c:set var="fixtureTab" value="knockout"/>
<%@ include file="module-tabs.jspf" %>
<div class="module-stats"><article class="site-surface module-stat"><span>QUY MÔ NHÁNH</span><strong><c:out value="${bracketSize}"/></strong><small>Số đội được chọn</small></article><article class="site-surface module-stat"><span>ĐỘI ĐÃ DUYỆT</span><strong><c:out value="${approvedTeams.size()}"/></strong><small>Có thể chọn</small></article><article class="site-surface module-stat"><span>TRẬN DỰ KIẾN</span><strong><c:out value="${previewMatches.size()}"/></strong><small>Các vòng loại trực tiếp</small></article></div><c:if test="${not empty param.msg}">
        <p class="auth-success" role="status">Thao tác thành công: <c:out value="${param.msg}" /></p>
    </c:if>
    <c:if test="${not empty param.error}">
        <p class="auth-error" role="alert">Lỗi: <c:out value="${param.error}" /></p>
    </c:if>
    <c:if test="${not empty errorMessage}">
        <p class="auth-error" role="alert">Lỗi: <c:out value="${errorMessage}" /></p>
    </c:if><section class="site-surface module-panel"><form class="module-form" method="get" action="<c:url value='/manage/fixtures/knockout'/>">
        <input type="hidden" name="seasonId" value="<c:out value='${seasonId}' />" />
        <p>
            <label for="bracketSize">Quy mô nhánh đấu:</label>
            <select id="bracketSize" name="bracketSize">
                <option value="2" <c:if test="${bracketSize eq 2}">selected</c:if>>2 đội (Chung kết)</option>
                <option value="4" <c:if test="${bracketSize eq 4}">selected</c:if>>4 đội (Bán kết -> Chung kết)</option>
                <option value="8" <c:if test="${bracketSize eq 8}">selected</c:if>>8 đội (Tứ kết -> Bán kết -> Chung kết)</option>
            </select>
        </p>

        <h3>Chọn đúng <c:out value="${bracketSize}" /> đội theo thứ tự hạt giống (cặp 1 vs <c:out value="${bracketSize}" />, 2 vs <c:out value="${bracketSize - 1}" />...):</h3>
        <div class="module-seed-grid"><c:forEach var="slotIdx" begin="0" end="${bracketSize - 1}">
            <c:set var="currentSelectedId" value="${slotIdx lt selectedIds.size() ? selectedIds[slotIdx] : null}" />
            <p>
                <label>Hạt giống #<c:out value="${slotIdx + 1}" />:</label>
                <select name="teamId">
                    <option value="">-- Chọn đội --</option>
                    <c:forEach var="t" items="${approvedTeams}">
                        <option value="${t.teamId}" <c:if test="${currentSelectedId eq t.teamId}">selected</c:if>>
                            #<c:out value="${t.teamId}" /> - <c:out value="${t.name}" />
                            <c:if test="${not empty t.shortName}"> (<c:out value="${t.shortName}" />)</c:if>
                        </option>
                    </c:forEach>
                </select>
            </p>
        </c:forEach></div>

        <button type="submit">Xem trước nhánh đấu</button>
    </form>

    <h2>Xem trước sơ đồ nhánh (<c:out value="${previewMatches.size()}" /> trận)</h2>
    <c:choose>
        <c:when test="${empty previewMatches}">
            <p>Chọn đủ <c:out value="${bracketSize}" /> đội khác nhau (đã approved) rồi bấm <strong>Xem trước nhánh đấu</strong>.</p>
        </c:when>
        <c:otherwise>
            <form class="module-form" method="post" action="<c:url value='/manage/fixtures/knockout'/>">
        <input type="hidden" name="csrf" value="<c:out value='${csrf}'/>" />
                <input type="hidden" name="seasonId" value="<c:out value='${seasonId}' />" />
                <input type="hidden" name="bracketSize" value="<c:out value='${bracketSize}' />" />
                <c:forEach var="id" items="${selectedIds}">
                    <input type="hidden" name="teamId" value="<c:out value='${id}' />" />
                </c:forEach>
                <button type="submit" name="action" value="save_bracket">Lưu nhánh loại trực tiếp chính thức</button>
            </form>
            <br />

            <div class="table-scroll module-table"><table class="data-table">
                <thead>
                    <tr>
                        <th>Vòng</th>
                        <th>Trận</th>
                        <th>Giai đoạn (stage)</th>
                        <th>Đội chủ nhà</th>
                        <th>Đội khách</th>
                        <th>Đẩy lên trận sau</th>
                        <th>Slot</th>
                    </tr>
                </thead>
                <tbody>
                    <c:forEach var="m" items="${previewMatches}">
                        <tr>
                            <td><c:out value="${m.roundNumber}" /></td>
                            <td><c:out value="${m.matchOrderInRound}" /></td>
                            <td><c:out value="${m.stage}" /></td>
                            <td>
                                <c:choose>
                                    <c:when test="${not empty m.homeTeamId}">
                                        <c:out value="${m.homeTeamName}" /> (#<c:out value="${m.homeTeamId}" />)
                                    </c:when>
                                    <c:otherwise><em>Chờ đội thắng</em></c:otherwise>
                                </c:choose>
                            </td>
                            <td>
                                <c:choose>
                                    <c:when test="${not empty m.awayTeamId}">
                                        <c:out value="${m.awayTeamName}" /> (#<c:out value="${m.awayTeamId}" />)
                                    </c:when>
                                    <c:otherwise><em>Chờ đội thắng</em></c:otherwise>
                                </c:choose>
                            </td>
                            <td>
                                <c:choose>
                                    <c:when test="${not empty m.nextTempIndex}">
                                        Trận #<c:out value="${m.nextTempIndex + 1}" />
                                    </c:when>
                                    <c:otherwise>—</c:otherwise>
                                </c:choose>
                            </td>
                            <td><c:out value="${m.nextSlot}" /></td>
                        </tr>
                    </c:forEach>
                </tbody>
            </table></div>
        </c:otherwise>
    </c:choose></section>
<%@ include file="../system/module-end.jspf" %>
