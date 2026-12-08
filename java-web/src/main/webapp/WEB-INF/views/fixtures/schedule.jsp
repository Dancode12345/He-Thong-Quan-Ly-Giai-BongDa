<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <title>Xếp sân, giờ &amp; điều phối lịch - MOD-04-05</title>
    <link rel="stylesheet" href="<c:url value='/assets/portal/fixtures.css'/>" />
</head>
<body>
    <nav class="fixture-nav"><a href="<c:url value='/manage/fixtures'><c:param name='season' value='${seasonId}'/></c:url>">← Quản trị lịch thi đấu</a> <a href="<c:url value='/manage/fixtures/groups'><c:param name='seasonId' value='${seasonId}'/></c:url>">Bảng đấu</a> <a href="<c:url value='/manage/fixtures/draw'><c:param name='seasonId' value='${seasonId}'/></c:url>">Bốc thăm</a> <a href="<c:url value='/manage/fixtures/roundrobin'><c:param name='seasonId' value='${seasonId}'/></c:url>">Vòng tròn</a> <a href="<c:url value='/manage/fixtures/knockout'><c:param name='seasonId' value='${seasonId}'/></c:url>">Loại trực tiếp</a> <a href="<c:url value='/manage/fixtures/schedule'><c:param name='seasonId' value='${seasonId}'/></c:url>">Xếp lịch</a> <a href="<c:url value='/manage/fixtures/officials'><c:param name='seasonId' value='${seasonId}'/></c:url>">Trọng tài</a></nav>
    <h1>Xếp sân, giờ thi đấu &amp; điều phối lịch (Mùa giải #<c:out value="${seasonId}" />)</h1>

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

    <form method="post" action="<c:url value='/manage/fixtures/schedule'/>">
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
            <table border="1" cellpadding="6" cellspacing="0">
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
                                        <option value="upcoming" <c:if test="${m.status eq 'upcoming'}">selected</c:if>>upcoming</option>
                                        <option value="live" disabled <c:if test="${m.status eq 'live'}">selected</c:if>>live</option>
                                        <option value="finished" disabled <c:if test="${m.status eq 'finished'}">selected</c:if>>finished</option>
                                        <option value="cancelled" <c:if test="${m.status eq 'cancelled'}">selected</c:if>>cancelled</option>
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
            </table>
        </c:otherwise>
    </c:choose>
</body>
</html>
