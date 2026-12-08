<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <title>Quản lý bảng đấu - MOD-04-01</title>
    <link rel="stylesheet" href="<c:url value='/assets/app.css'/>">
</head>
<body>
<main style="max-width: 960px; margin: 24px auto; padding: 0 16px;">
    <h1>Quản lý bảng đấu (Mùa giải #<c:out value="${seasonId}"/>)</h1>

    <c:if test="${not empty param.msg}">
        <p style="color: green; font-weight: 600;">
            Thao tác thành công (<c:out value="${param.msg}"/>).
        </p>
    </c:if>

    <c:if test="${not empty error}">
        <p style="color: crimson; font-weight: 600;">
            Lỗi: <c:out value="${error}"/>
        </p>
    </c:if>

    <section style="margin: 20px 0; padding: 16px; border: 1px solid #ddd; border-radius: 8px;">
        <h2>Tạo bảng đấu mới</h2>
        <form method="post" action="<c:url value='/manage/fixtures/groups'/>">
            <input type="hidden" name="action" value="create">
            <input type="hidden" name="seasonId" value="<c:out value='${seasonId}'/>">
            <label>Mã bảng (VD: A, B):
                <input type="text" name="code" maxlength="10" required>
            </label>
            <label style="margin-left: 12px;">Tên bảng:
                <input type="text" name="name" maxlength="80" placeholder="Bảng A">
            </label>
            <label style="margin-left: 12px;">Thứ tự:
                <input type="number" name="sortOrder" value="1" min="0" max="65535" style="width: 80px;">
            </label>
            <button type="submit" style="margin-left: 12px;">Tạo bảng</button>
        </form>
    </section>

    <section>
        <h2>Danh sách bảng đấu</h2>
        <table border="1" cellpadding="8" cellspacing="0" style="width: 100%; border-collapse: collapse;">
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
                    <form method="post" action="<c:url value='/manage/fixtures/groups'/>">
                        <input type="hidden" name="action" value="update">
                        <input type="hidden" name="seasonId" value="<c:out value='${seasonId}'/>">
                        <input type="hidden" name="groupId" value="<c:out value='${g.groupId}'/>">
                        <td><c:out value="${g.groupId}"/></td>
                        <td><input type="text" name="code" value="<c:out value='${g.code}'/>" maxlength="10" required style="width: 70px;"></td>
                        <td><input type="text" name="name" value="<c:out value='${g.name}'/>" maxlength="80"></td>
                        <td><input type="number" name="sortOrder" value="<c:out value='${g.sortOrder}'/>" min="0" max="65535" style="width: 70px;"></td>
                        <td style="text-align: center;">
                            <input type="checkbox" name="locked" <c:if test="${g.locked}">checked</c:if>>
                        </td>
                        <td><button type="submit">Lưu</button></td>
                    </form>
                </tr>
            </c:forEach>
            <c:if test="${empty groups}">
                <tr>
                    <td colspan="6" style="text-align: center;">Chưa có bảng đấu nào cho mùa giải này.</td>
                </tr>
            </c:if>
            </tbody>
        </table>
    </section>
</main>
</body>
</html>