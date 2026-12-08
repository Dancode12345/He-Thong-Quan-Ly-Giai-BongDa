<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <title>Phân nhóm hạt giống &amp; Bốc thăm - MOD-04-02</title>
    <link rel="stylesheet" href="<c:url value='/assets/portal/fixtures.css'/>" />
</head>
<body>
    <nav class="fixture-nav"><a href="<c:url value='/manage/fixtures'><c:param name='season' value='${seasonId}'/></c:url>">← Quản trị lịch thi đấu</a> <a href="<c:url value='/manage/fixtures/groups'><c:param name='seasonId' value='${seasonId}'/></c:url>">Bảng đấu</a> <a href="<c:url value='/manage/fixtures/draw'><c:param name='seasonId' value='${seasonId}'/></c:url>">Bốc thăm</a> <a href="<c:url value='/manage/fixtures/roundrobin'><c:param name='seasonId' value='${seasonId}'/></c:url>">Vòng tròn</a> <a href="<c:url value='/manage/fixtures/knockout'><c:param name='seasonId' value='${seasonId}'/></c:url>">Loại trực tiếp</a> <a href="<c:url value='/manage/fixtures/schedule'><c:param name='seasonId' value='${seasonId}'/></c:url>">Xếp lịch</a> <a href="<c:url value='/manage/fixtures/officials'><c:param name='seasonId' value='${seasonId}'/></c:url>">Trọng tài</a></nav>
    <h1>Phân nhóm hạt giống &amp; Bốc thăm (Mùa giải #<c:out value="${seasonId}" />)</h1>

    <p>
        <a href="<c:url value='/manage/fixtures/groups'><c:param name='seasonId' value='${seasonId}'/></c:url>">
            Quản lý bảng đấu (MOD-04-01)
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

    <h2>Danh sách đội đã duyệt (approved) &amp; Phân bảng</h2>

    <c:choose>
        <c:when test="${empty teams}">
            <p>Chưa có đội bóng nào ở trạng thái approved trong mùa giải này.</p>
        </c:when>
        <c:otherwise>
            <form method="post" action="<c:url value='/manage/fixtures/draw'/>">
        <input type="hidden" name="csrf" value="<c:out value='${csrf}'/>" />
                <input type="hidden" name="seasonId" value="<c:out value='${seasonId}' />" />

                <p>
                    <label for="potCount">Chia tự động theo số Pot:</label>
                    <select id="potCount" name="potCount">
                        <option value="1" <c:if test="${selectedPotCount eq 1}">selected</c:if>>1 Pot</option>
                        <option value="2" <c:if test="${selectedPotCount eq 2}">selected</c:if>>2 Pot</option>
                        <option value="3" <c:if test="${selectedPotCount eq 3}">selected</c:if>>3 Pot</option>
                        <option value="4" <c:if test="${selectedPotCount eq 4}">selected</c:if>>4 Pot</option>
                    </select>
                    <button type="submit" name="action" value="reset_pots">Chia đều theo số Pot</button>
                    <button type="submit" name="action" value="auto_draw">Bốc thăm tự động</button>
                </p>

                <table border="1" cellpadding="6" cellspacing="0">
                    <thead>
                        <tr>
                            <th>ID đội</th>
                            <th>Tên đội</th>
                            <th>Tên viết tắt</th>
                            <th>Hạt giống (Pot)</th>
                            <th>Bảng hiện tại</th>
                            <th>Gán bảng thủ công</th>
                        </tr>
                    </thead>
                    <tbody>
                        <c:forEach var="t" items="${teams}">
                            <c:set var="teamInLockedGroup" value="false" />
                            <c:forEach var="g" items="${groups}">
                                <c:if test="${t.groupId eq g.groupId and g.locked}">
                                    <c:set var="teamInLockedGroup" value="true" />
                                </c:if>
                            </c:forEach>

                            <tr>
                                <td><c:out value="${t.teamId}" /></td>
                                <td><c:out value="${t.name}" /></td>
                                <td><c:out value="${t.shortName}" /></td>
                                <td>
                                    <select name="pot_${t.teamId}">
                                        <option value="1" <c:if test="${t.seedPot eq 1}">selected</c:if>>Pot 1</option>
                                        <option value="2" <c:if test="${t.seedPot eq 2}">selected</c:if>>Pot 2</option>
                                        <option value="3" <c:if test="${t.seedPot eq 3}">selected</c:if>>Pot 3</option>
                                        <option value="4" <c:if test="${t.seedPot eq 4}">selected</c:if>>Pot 4</option>
                                    </select>
                                </td>
                                <td>
                                    <c:choose>
                                        <c:when test="${not empty t.groupCode}">
                                            <c:out value="${t.groupCode}" /> - <c:out value="${t.groupName}" />
                                            <c:if test="${teamInLockedGroup}"> (Đã khóa)</c:if>
                                        </c:when>
                                        <c:otherwise>
                                            Chưa chia bảng
                                        </c:otherwise>
                                    </c:choose>
                                </td>
                                <td>
                                    <c:choose>
                                        <c:when test="${teamInLockedGroup}">
                                            <span>Bảng đang khóa</span>
                                        </c:when>
                                        <c:otherwise>
                                            <select name="group_${t.teamId}">
                                                <option value="" <c:if test="${empty t.groupId}">selected</c:if>>-- Chưa gán --</option>
                                                <c:forEach var="g" items="${groups}">
                                                    <option value="${g.groupId}"
                                                            <c:if test="${t.groupId eq g.groupId}">selected</c:if>
                                                            <c:if test="${g.locked}">disabled</c:if>>
                                                        <c:out value="${g.code}" /> - <c:out value="${g.name}" />
                                                        <c:if test="${g.locked}"> (Đã khóa)</c:if>
                                                    </option>
                                                </c:forEach>
                                            </select>
                                        </c:otherwise>
                                    </c:choose>
                                </td>
                            </tr>
                        </c:forEach>
                    </tbody>
                </table>

                <br />
                <button type="submit" name="action" value="manual_assign">Lưu phân bảng thủ công</button>
            </form>
        </c:otherwise>
    </c:choose>
</body>
</html>
