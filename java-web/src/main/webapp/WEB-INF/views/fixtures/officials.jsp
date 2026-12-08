<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <title>Phân công trọng tài &amp; cán bộ - MOD-04-06</title>
    <link rel="stylesheet" href="<c:url value='/assets/portal/fixtures.css'/>" />
</head>
<body>
    <nav class="fixture-nav"><a href="<c:url value='/manage/fixtures'><c:param name='season' value='${seasonId}'/></c:url>">← Quản trị lịch thi đấu</a> <a href="<c:url value='/manage/fixtures/groups'><c:param name='seasonId' value='${seasonId}'/></c:url>">Bảng đấu</a> <a href="<c:url value='/manage/fixtures/draw'><c:param name='seasonId' value='${seasonId}'/></c:url>">Bốc thăm</a> <a href="<c:url value='/manage/fixtures/roundrobin'><c:param name='seasonId' value='${seasonId}'/></c:url>">Vòng tròn</a> <a href="<c:url value='/manage/fixtures/knockout'><c:param name='seasonId' value='${seasonId}'/></c:url>">Loại trực tiếp</a> <a href="<c:url value='/manage/fixtures/schedule'><c:param name='seasonId' value='${seasonId}'/></c:url>">Xếp lịch</a> <a href="<c:url value='/manage/fixtures/officials'><c:param name='seasonId' value='${seasonId}'/></c:url>">Trọng tài</a></nav>
    <h1>Phân công trọng tài &amp; cán bộ trận đấu (Mùa giải #<c:out value="${seasonId}" />)</h1>

    <p>
        <a href="<c:url value='/manage/fixtures/groups'><c:param name='seasonId' value='${seasonId}'/></c:url>">
            MOD-04-01: Bảng đấu
        </a>
        |
        <a href="<c:url value='/manage/fixtures/draw'><c:param name='seasonId' value='${seasonId}'/></c:url>">
            MOD-04-02: Hạt giống &amp; Bốc thăm
        </a>
        |
        <a href="<c:url value='/manage/fixtures/roundrobin'><c:param name='seasonId' value='${seasonId}'/></c:url>">
            MOD-04-03: Vòng tròn
        </a>
        |
        <a href="<c:url value='/manage/fixtures/knockout'><c:param name='seasonId' value='${seasonId}'/></c:url>">
            MOD-04-04: Loại trực tiếp
        </a>
        |
        <a href="<c:url value='/manage/fixtures/schedule'><c:param name='seasonId' value='${seasonId}'/></c:url>">
            MOD-04-05: Xếp sân &amp; giờ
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

    <p>Chỉ phân công tài khoản đã được cấp quyền trọng tài cho giải. <a href="<c:url value='/manage/staff'><c:param name='season' value='${seasonId}'/></c:url>">Quản lý nhân sự</a></p>

    <h2>Phân công mới</h2>
    <form method="post" action="<c:url value='/manage/fixtures/officials'/>">
        <input type="hidden" name="csrf" value="<c:out value='${csrf}'/>" />
        <input type="hidden" name="seasonId" value="<c:out value='${seasonId}' />" />
        <p>
            <label for="matchId">Trận đấu:</label>
            <select id="matchId" name="matchId" required>
                <option value="">-- Chọn trận --</option>
                <c:forEach var="m" items="${matches}">
                    <option value="${m.matchId}">
                        #<c:out value="${m.matchId}" /> - Vòng <c:out value="${m.roundNumber}" /> (<c:out value="${m.stage}" />):
                        <c:out value="${not empty m.homeTeamName ? m.homeTeamName : 'Chờ đội'}" />
                        vs
                        <c:out value="${not empty m.awayTeamName ? m.awayTeamName : 'Chờ đội'}" />
                    </option>
                </c:forEach>
            </select>

            <label for="userId">Trọng tài / Cán bộ:</label>
            <select id="userId" name="userId" required>
                <option value="">-- Chọn người dùng --</option>
                <c:forEach var="u" items="${candidates}">
                    <option value="${u.key}"><c:out value="${u.value}" /></option>
                </c:forEach>
            </select>

            <label for="officialRole">Vai trò:</label>
            <select id="officialRole" name="officialRole" required>
                <option value="referee">referee (Trọng tài chính)</option>
                <option value="assistant">assistant (Trợ lý trọng tài)</option>
                <option value="supervisor">supervisor (Giám sát trận đấu)</option>
            </select>

            <button type="submit" name="action" value="assign">Phân công</button>
        </p>
    </form>

    <h2>Danh sách đã phân công trong mùa giải (<c:out value="${officials.size()}" />)</h2>
    <c:choose>
        <c:when test="${empty officials}">
            <p>Chưa có bản ghi phân công trọng tài/cán bộ nào cho mùa giải này.</p>
        </c:when>
        <c:otherwise>
            <table border="1" cellpadding="6" cellspacing="0">
                <thead>
                    <tr>
                        <th>ID</th>
                        <th>Trận</th>
                        <th>Cán bộ / Trọng tài</th>
                        <th>Vai trò</th>
                        <th>Trạng thái</th>
                        <th>Thao tác</th>
                    </tr>
                </thead>
                <tbody>
                    <c:forEach var="o" items="${officials}">
                        <tr>
                            <td><form id="official-${o.matchOfficialId}" method="post" action="<c:url value='/manage/fixtures/officials'/>">
        <input type="hidden" name="csrf" value="<c:out value='${csrf}'/>" />
                                <input type="hidden" name="seasonId" value="<c:out value='${seasonId}' />" />
                                <input type="hidden" name="matchOfficialId" value="<c:out value='${o.matchOfficialId}' />" />

                                </form>#<c:out value="${o.matchOfficialId}" /></td>
                                <td>Trận #<c:out value="${o.matchId}" /></td>
                                <td><c:out value="${o.officialName}" /> (#<c:out value="${o.userId}" />)</td>
                                <td><c:out value="${o.officialRole}" /></td>
                                <td>
                                    <select form="official-${o.matchOfficialId}" name="status">
                                        <option value="assigned" <c:if test="${o.status eq 'assigned'}">selected</c:if>>assigned</option>
                                        <option value="confirmed" <c:if test="${o.status eq 'confirmed'}">selected</c:if>>confirmed</option>
                                        <option value="cancelled" <c:if test="${o.status eq 'cancelled'}">selected</c:if>>cancelled</option>
                                    </select>
                                </td>
                                <td>
                                    <button form="official-${o.matchOfficialId}" type="submit" name="action" value="update_status">Cập nhật</button>
                                    <button form="official-${o.matchOfficialId}" type="submit" name="action" value="remove">Gỡ</button>
                                </td>
                            
                        </tr>
                    </c:forEach>
                </tbody>
            </table>
        </c:otherwise>
    </c:choose>
</body>
</html>
