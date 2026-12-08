<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <title>Sinh lịch vòng tròn - MOD-04-03</title>
    <link rel="stylesheet" href="<c:url value='/assets/portal/fixtures.css'/>" />
</head>
<body>
    <nav class="fixture-nav"><a href="<c:url value='/manage/fixtures'><c:param name='season' value='${seasonId}'/></c:url>">← Quản trị lịch thi đấu</a> <a href="<c:url value='/manage/fixtures/groups'><c:param name='seasonId' value='${seasonId}'/></c:url>">Bảng đấu</a> <a href="<c:url value='/manage/fixtures/draw'><c:param name='seasonId' value='${seasonId}'/></c:url>">Bốc thăm</a> <a href="<c:url value='/manage/fixtures/roundrobin'><c:param name='seasonId' value='${seasonId}'/></c:url>">Vòng tròn</a> <a href="<c:url value='/manage/fixtures/knockout'><c:param name='seasonId' value='${seasonId}'/></c:url>">Loại trực tiếp</a> <a href="<c:url value='/manage/fixtures/schedule'><c:param name='seasonId' value='${seasonId}'/></c:url>">Xếp lịch</a> <a href="<c:url value='/manage/fixtures/officials'><c:param name='seasonId' value='${seasonId}'/></c:url>">Trọng tài</a></nav>
    <h1>Sinh lịch vòng tròn (Mùa giải #<c:out value="${seasonId}" />)</h1>

    <p>
        <a href="<c:url value='/manage/fixtures/groups'><c:param name='seasonId' value='${seasonId}'/></c:url>">
            MOD-04-01: Quản lý bảng đấu
        </a>
        |
        <a href="<c:url value='/manage/fixtures/draw'><c:param name='seasonId' value='${seasonId}'/></c:url>">
            MOD-04-02: Hạt giống &amp; Bốc thăm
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

    <form method="get" action="<c:url value='/manage/fixtures/roundrobin'/>">
        <input type="hidden" name="seasonId" value="<c:out value='${seasonId}' />" />
        <p>
            <label for="groupId">Phạm vi bảng đấu:</label>
            <select id="groupId" name="groupId">
                <option value="">-- Toàn bộ đội approved của mùa giải (stage: roundrobin) --</option>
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

    <h2>Danh sách đội đủ điều kiện (approved): <c:out value="${teams.size()}" /> đội</h2>
    <c:choose>
        <c:when test="${empty teams}">
            <p>Không có đội bóng nào ở trạng thái approved trong phạm vi đã chọn.</p>
        </c:when>
        <c:otherwise>
            <table border="1" cellpadding="6" cellspacing="0">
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
            </table>
        </c:otherwise>
    </c:choose>

    <h2>Xem trước lịch thi đấu dự kiến (<c:out value="${previewMatches.size()}" /> trận)</h2>
    <c:choose>
        <c:when test="${empty previewMatches}">
            <p>Cần ít nhất 2 đội approved để sinh lịch vòng tròn.</p>
        </c:when>
        <c:otherwise>
            <form method="post" action="<c:url value='/manage/fixtures/roundrobin'/>">
        <input type="hidden" name="csrf" value="<c:out value='${csrf}'/>" />
                <input type="hidden" name="seasonId" value="<c:out value='${seasonId}' />" />
                <c:if test="${not empty selectedGroupId}">
                    <input type="hidden" name="groupId" value="<c:out value='${selectedGroupId}' />" />
                </c:if>
                <input type="hidden" name="doubleRoundRobin" value="<c:out value='${doubleRoundRobin}' />" />

                <button type="submit" name="action" value="save_schedule">Lưu lịch thi đấu xuống DB</button>
            </form>
            <br />

            <table border="1" cellpadding="6" cellspacing="0">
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
            </table>
        </c:otherwise>
    </c:choose>
</body>
</html>
