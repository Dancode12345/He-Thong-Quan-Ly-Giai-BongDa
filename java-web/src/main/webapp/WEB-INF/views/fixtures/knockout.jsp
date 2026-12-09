<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <title>Sinh nhánh loại trực tiếp - MOD-04-04</title>
    <link rel="stylesheet" href="<c:url value='/assets/portal/fixtures.css'/>" />
</head>
<body>
    <nav class="fixture-nav"><a href="<c:url value='/manage/fixtures'><c:param name='season' value='${seasonId}'/></c:url>">← Quản trị lịch thi đấu</a> <a href="<c:url value='/manage/fixtures/groups'><c:param name='seasonId' value='${seasonId}'/></c:url>">Bảng đấu</a> <a href="<c:url value='/manage/fixtures/draw'><c:param name='seasonId' value='${seasonId}'/></c:url>">Bốc thăm</a> <a href="<c:url value='/manage/fixtures/roundrobin'><c:param name='seasonId' value='${seasonId}'/></c:url>">Vòng tròn</a> <a href="<c:url value='/manage/fixtures/knockout'><c:param name='seasonId' value='${seasonId}'/></c:url>">Loại trực tiếp</a> <a href="<c:url value='/manage/fixtures/schedule'><c:param name='seasonId' value='${seasonId}'/></c:url>">Xếp lịch</a> <a href="<c:url value='/manage/fixtures/officials'><c:param name='seasonId' value='${seasonId}'/></c:url>">Trọng tài</a></nav>
    <h1>Sinh nhánh loại trực tiếp (Mùa giải #<c:out value="${seasonId}" />)</h1>

    <p>
        <a href="<c:url value='/manage/fixtures/groups'><c:param name='seasonId' value='${seasonId}'/></c:url>">
            MOD-04-01: Quản lý bảng đấu
        </a>
        |
        <a href="<c:url value='/manage/fixtures/draw'><c:param name='seasonId' value='${seasonId}'/></c:url>">
            MOD-04-02: Hạt giống &amp; Bốc thăm
        </a>
        |
        <a href="<c:url value='/manage/fixtures/roundrobin'><c:param name='seasonId' value='${seasonId}'/></c:url>">
            MOD-04-03: Sinh lịch vòng tròn
        </a>
    </p>

    <c:if test="${not empty param.msg}">
        <p class="fixture-success">Thao tác thành công: <c:out value="${param.msg}" /></p>
    </c:if>
    <c:if test="${not empty param.error}">
        <p class="fixture-error">Lỗi: <c:out value="${param.error}" /></p>
    </c:if>
    <c:if test="${not empty errorMessage}">
        <p class="fixture-error">Lỗi: <c:out value="${errorMessage}" /></p>
    </c:if>

    <form method="get" action="<c:url value='/manage/fixtures/knockout'/>">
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
        <c:forEach var="slotIdx" begin="0" end="${bracketSize - 1}">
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
        </c:forEach>

        <button type="submit">Xem trước nhánh đấu</button>
    </form>

    <h2>Xem trước sơ đồ nhánh (<c:out value="${previewMatches.size()}" /> trận)</h2>
    <c:choose>
        <c:when test="${empty previewMatches}">
            <p>Chọn đủ <c:out value="${bracketSize}" /> đội khác nhau (đã approved) rồi bấm <strong>Xem trước nhánh đấu</strong>.</p>
        </c:when>
        <c:otherwise>
            <form method="post" action="<c:url value='/manage/fixtures/knockout'/>">
        <input type="hidden" name="csrf" value="<c:out value='${csrf}'/>" />
                <input type="hidden" name="seasonId" value="<c:out value='${seasonId}' />" />
                <input type="hidden" name="bracketSize" value="<c:out value='${bracketSize}' />" />
                <c:forEach var="id" items="${selectedIds}">
                    <input type="hidden" name="teamId" value="<c:out value='${id}' />" />
                </c:forEach>
                <button type="submit" name="action" value="save_bracket">Lưu nhánh loại trực tiếp xuống DB</button>
            </form>
            <br />

            <table border="1" cellpadding="6" cellspacing="0">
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
            </table>
        </c:otherwise>
    </c:choose>
</body>
</html>
