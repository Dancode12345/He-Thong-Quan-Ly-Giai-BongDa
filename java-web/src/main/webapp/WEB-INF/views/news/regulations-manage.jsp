
<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Quản lý điều lệ và văn bản</title>
    <style>
        body {
            font-family: Arial, sans-serif;
            background: #f4f7fb;
            color: #243247;
            margin: 0;
            padding: 28px;
        }
        .container {
            max-width: 1150px;
            margin: auto;
        }
        h1 { color: #005baa; }
        .panel {
            background: white;
            padding: 22px;
            margin: 20px 0;
            border-radius: 10px;
            box-shadow: 0 2px 8px #0000000d;
        }
        .form-grid {
            display: grid;
            grid-template-columns: repeat(2, minmax(0, 1fr));
            gap: 14px;
        }
        label {
            display: block;
            font-weight: bold;
            margin-bottom: 6px;
        }
        input, textarea, select {
            width: 100%;
            box-sizing: border-box;
            padding: 10px;
            border: 1px solid #ccd5df;
            border-radius: 6px;
            font: inherit;
        }
        textarea {
            min-height: 120px;
            resize: vertical;
        }
        .full { grid-column: 1 / -1; }
        button, .btn {
            display: inline-block;
            border: 0;
            border-radius: 6px;
            padding: 9px 14px;
            background: #005baa;
            color: white;
            text-decoration: none;
            cursor: pointer;
            font: inherit;
        }
        .secondary { background: #64748b; }
        .warning { background: #b7791f; }
        .danger { background: #b42318; }
        .search {
            display: flex;
            gap: 10px;
        }
        .search input { flex: 1; }
        table {
            width: 100%;
            border-collapse: collapse;
            background: white;
        }
        th, td {
            padding: 11px;
            border-bottom: 1px solid #e5eaf0;
            text-align: left;
            vertical-align: top;
        }
        th { background: #edf4fb; }
        .actions {
            display: flex;
            flex-wrap: wrap;
            gap: 6px;
        }
        .status { font-weight: bold; }
        @media (max-width: 700px) {
            body { padding: 12px; }
            .form-grid { grid-template-columns: 1fr; }
            .full { grid-column: auto; }
            .table-wrap { overflow-x: auto; }
        }
    </style>
</head>
<body>
<div class="container">

    <h1>Quản lý điều lệ và văn bản</h1>
    <p>Thêm mới, chỉnh sửa, tìm kiếm và cập nhật trạng thái văn bản theo mùa giải.</p>

    <c:if test="${not empty sessionScope.regulationError}">
        <div class="panel" style="color:#b42318">
            <c:out value="${sessionScope.regulationError}"/>
        </div>
        <c:remove var="regulationError" scope="session"/>
    </c:if>

    <section class="panel">
        <h2>
            <c:choose>
                <c:when test="${not empty editRegulation}">
                    Chỉnh sửa văn bản
                </c:when>
                <c:otherwise>
                    Thêm văn bản mới
                </c:otherwise>
            </c:choose>
        </h2>

        <form method="post" action="${pageContext.request.contextPath}/manage/regulations">
            <input type="hidden" name="csrf" value="<c:out value='${csrf}'/>">
            <input type="hidden" name="action" value="save">

            <c:if test="${not empty editRegulation}">
                <input type="hidden" name="regulationId"
                       value="<c:out value='${editRegulation.regulationId}'/>">
            </c:if>

            <div class="form-grid">
                <div>
                    <label for="seasonId">Mã mùa giải</label>
                    <input id="seasonId" name="seasonId" type="number"
                           min="1" required
                           value="<c:out value='${editRegulation.seasonId}'/>">
                </div>

                <div>
                    <label for="version">Phiên bản</label>
                    <input id="version" name="version" type="number"
                           min="0" max="65535" required
                           value="<c:out value='${not empty editRegulation ? editRegulation.version : 1}'/>">
                </div>

                <div class="full">
                    <label for="title">Tên văn bản</label>
                    <input id="title" name="title" type="text"
                           maxlength="255" required
                           value="<c:out value='${editRegulation.title}'/>">
                </div>

                <div class="full">
                    <label for="content">Nội dung</label>
                    <textarea id="content" name="content"><c:out value="${editRegulation.content}"/></textarea>
                </div>

                <div class="full">
                    <label for="attachmentUrl">Đường dẫn tệp đính kèm</label>
                    <input id="attachmentUrl" name="attachmentUrl"
                           type="url" maxlength="500"
                           value="<c:out value='${editRegulation.attachmentUrl}'/>">
                </div>

                <div>
                    <label for="effectiveAt">Ngày có hiệu lực</label>
                    <input id="effectiveAt" name="effectiveAt" type="date"
                           value="<c:out value='${editRegulation.effectiveAt}'/>">
                </div>

                <div>
                    <label for="status">Trạng thái</label>
                    <select id="status" name="status">
                        <option value="draft"
                            ${editRegulation.status == 'draft' ? 'selected' : ''}>
                            Bản nháp
                        </option>
                        <option value="published"
                            ${editRegulation.status == 'published' ? 'selected' : ''}>
                            Đã công bố
                        </option>
                        <option value="hidden"
                            ${editRegulation.status == 'hidden' ? 'selected' : ''}>
                            Đã ẩn
                        </option>
                    </select>
                </div>
            </div>

            <p style="margin-top:18px">
                <button type="submit">Lưu văn bản</button>
                <a class="btn secondary"
                   href="${pageContext.request.contextPath}/manage/regulations">
                    Làm mới
                </a>
            </p>
        </form>
    </section>

    <section class="panel">
        <h2>Danh sách văn bản</h2>

        <form class="search" method="get"
              action="${pageContext.request.contextPath}/manage/regulations">
            <input type="text" name="keyword"
                   placeholder="Nhập tên văn bản cần tìm..."
                   value="<c:out value='${keyword}'/>">
            <button type="submit">Tìm kiếm</button>
        </form>

        <div class="table-wrap" style="margin-top:18px">
            <table>
                <thead>
                <tr>
                    <th>Mã</th>
                    <th>Mùa giải</th>
                    <th>Tên văn bản</th>
                    <th>Phiên bản</th>
                    <th>Hiệu lực</th>
                    <th>Trạng thái</th>
                    <th>Thao tác</th>
                </tr>
                </thead>
                <tbody>
                <c:forEach var="item" items="${regulationList}">
                    <tr>
                        <td><c:out value="${item.regulationId}"/></td>
                        <td><c:out value="${item.seasonId}"/></td>
                        <td><c:out value="${item.title}"/></td>
                        <td><c:out value="${item.version}"/></td>
                        <td><c:out value="${item.effectiveAt}"/></td>
                        <td class="status">
                            <c:choose>
                                <c:when test="${item.status == 'published'}">Đã công bố</c:when>
                                <c:when test="${item.status == 'hidden'}">Đã ẩn</c:when>
                                <c:otherwise>Bản nháp</c:otherwise>
                            </c:choose>
                        </td>
                        <td>
                            <div class="actions">
                                <a class="btn"
                                   href="${pageContext.request.contextPath}/manage/regulations?editId=${item.regulationId}">
                                    Sửa
                                </a>

                                <form method="post"
                                      action="${pageContext.request.contextPath}/manage/regulations">
                                    <input type="hidden" name="csrf"
                                           value="<c:out value='${csrf}'/>">
                                    <input type="hidden" name="action" value="status">
                                    <input type="hidden" name="regulationId"
                                           value="<c:out value='${item.regulationId}'/>">

                                    <select name="status" aria-label="Trạng thái mới">
                                        <option value="draft">Bản nháp</option>
                                        <option value="published">Công bố</option>
                                        <option value="hidden">Ẩn</option>
                                    </select>
                                    <button type="submit" class="warning">Cập nhật</button>
                                </form>
                            </div>
                        </td>
                    </tr>
                </c:forEach>

                <c:if test="${empty regulationList}">
                    <tr>
                        <td colspan="7">Chưa có văn bản phù hợp.</td>
                    </tr>
                </c:if>
                </tbody>
            </table>
        </div>
    </section>

</div>
</body>
</html>
