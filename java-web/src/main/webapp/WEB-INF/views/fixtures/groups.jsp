<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <title>Quản lý bảng đấu - MOD-04-01</title>
    <link rel="stylesheet" href="<c:url value='/assets/app.css'/>">
    <link rel="stylesheet" href="<c:url value='/assets/portal/fixtures.css'/>" />
</head>
<body>
    <nav class="fixture-nav"><a href="<c:url value='/manage/fixtures'><c:param name='season' value='${seasonId}'/></c:url>">← Quản trị lịch thi đấu</a> <a href="<c:url value='/manage/fixtures/groups'><c:param name='seasonId' value='${seasonId}'/></c:url>">Bảng đấu</a> <a href="<c:url value='/manage/fixtures/draw'><c:param name='seasonId' value='${seasonId}'/></c:url>">Bốc thăm</a> <a href="<c:url value='/manage/fixtures/roundrobin'><c:param name='seasonId' value='${seasonId}'/></c:url>">Vòng tròn</a> <a href="<c:url value='/manage/fixtures/knockout'><c:param name='seasonId' value='${seasonId}'/></c:url>">Loại trực tiếp</a> <a href="<c:url value='/manage/fixtures/schedule'><c:param name='seasonId' value='${seasonId}'/></c:url>">Xếp lịch</a> <a href="<c:url value='/manage/fixtures/officials'><c:param name='seasonId' value='${seasonId}'/></c:url>">Trọng tài</a></nav>
<main>
    <h1>Quản lý bảng đấu (Mùa giải #<c:out value="${seasonId}"/>)</h1>

    <c:if test="${not empty param.msg}">
        <p>
            Thao tác thành công (<c:out value="${param.msg}"/>).
        </p>
    </c:if>

    <c:if test="${not empty error}">
        <p>
            Lỗi: <c:out value="${error}"/>
        </p>
    </c:if>

    <section>
        <h2>Tạo bảng đấu mới</h2>
        <form method="post" action="<c:url value='/manage/fixtures/groups'/>">
        <input type="hidden" name="csrf" value="<c:out value='${csrf}'/>" />
            <input type="hidden" name="action" value="create">
            <input type="hidden" name="seasonId" value="<c:out value='${seasonId}'/>">
            <label>Mã bảng (VD: A, B):
                <input type="text" name="code" maxlength="10" required>
            </label>
            <label>Tên bảng:
                <input type="text" name="name" maxlength="80" placeholder="Bảng A">
            </label>
            <label>Thứ tự:
                <input type="number" name="sortOrder" value="1" min="0" max="65535">
            </label>
            <button type="submit">Tạo bảng</button>
        </form>
    </section>

    <section>
        <h2>Danh sách bảng đấu</h2>
        <table border="1" cellpadding="8" cellspacing="0">
            <thead>
            <tr>
                <th>ID</th>
                <th>Mã bảng</th>
                <th>Tên bảng</th>
                <th>Thứ tự</th>
                <th>Khóa</th>
                <th>Cập nhật</th>
            </tr>
            </thead>
            <tbody>
            <c:forEach var="g" items="${groups}">
                <tr>
                    <td><form id="group-${g.groupId}" method="post" action="<c:url value='/manage/fixtures/groups'/>">
        <input type="hidden" name="csrf" value="<c:out value='${csrf}'/>" />
                        <input type="hidden" name="action" value="update">
                        <input type="hidden" name="seasonId" value="<c:out value='${seasonId}'/>">
                        <input type="hidden" name="groupId" value="<c:out value='${g.groupId}'/>">
                        </form><c:out value="${g.groupId}"/></td>
                        <td><input form="group-${g.groupId}" type="text" name="code" value="<c:out value='${g.code}'/>" maxlength="10" required></td>
                        <td><input form="group-${g.groupId}" type="text" name="name" value="<c:out value='${g.name}'/>" maxlength="80"></td>
                        <td><input form="group-${g.groupId}" type="number" name="sortOrder" value="<c:out value='${g.sortOrder}'/>" min="0" max="65535"></td>
                        <td>
                            <input form="group-${g.groupId}" type="checkbox" name="locked" <c:if test="${g.locked}">checked</c:if>>
                        </td>
                        <td><button form="group-${g.groupId}" type="submit">Lưu</button></td>
                    
                </tr>
            </c:forEach>
            <c:if test="${empty groups}">
                <tr>
                    <td colspan="6">Chưa có bảng đấu nào cho mùa giải này.</td>
                </tr>
            </c:if>
            </tbody>
        </table>
    </section>
</main>
</body>
</html>
