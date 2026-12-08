
<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Quản lý điều lệ và văn bản</title>
    <link rel="stylesheet" href="<c:url value='/assets/portal/regulations-admin.css'/>">
</head>
<body>
<div class="container">

    <h1>Quản lý điều lệ và văn bản</h1>
    <p>Thêm mới, chỉnh sửa, tìm kiếm và cập nhật trạng thái văn bản theo mùa giải.</p>

    <c:if test="${not empty sessionScope.regulationError}">
        <div class="panel" class="panel-error">
            <c:out value="${sessionScope.regulationError}"/>
        </div>
        <c:remove var="regulationError" scope="session"/>
    </c:if>

    <p><a class="btn secondary" href="<c:url value='/manage/content'><c:param name='season' value='${selectedSeason}'/></c:url>">← Quản lý nội dung</a></p>
    <form method="get" action="<c:url value='/manage/content/regulations'/>" class="content-season"><label>Mùa giải <select name="season" required><c:forEach var="s" items="${availableSeasons}"><option value="${s.id}" <c:if test="${s.id eq selectedSeason}">selected</c:if>><c:out value="${s.label}"/></option></c:forEach></select></label> <button type="submit">Chọn mùa giải</button></form>
<c:if test="${empty selectedSeason}"><p>Chưa có mùa giải được phân quyền.</p></c:if>
    <c:if test="${not empty param.saved}"><p>Đã lưu thay đổi.</p></c:if>
<c:if test="${not empty selectedSeason}">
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

        <form method="post" action="${pageContext.request.contextPath}/manage/content/regulations">
            <input type="hidden" name="csrf" value="<c:out value='${csrf}'/>">
            <input type="hidden" name="action" value="save">

            <c:if test="${not empty editRegulation}">
                <input type="hidden" name="regulationId"
                       value="<c:out value='${editRegulation.regulationId}'/>">
            </c:if>

            <div class="form-grid">
                <input type="hidden" name="seasonId" value="<c:out value='${selectedSeason}'/>">

                <div>
                    <label for="version">Phiên bản</label>
                    <input id="version" name="version" type="number"
                           min="1" max="65535" required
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
                    <textarea id="content" name="content" maxlength="10000" required><c:out value="${editRegulation.content}"/></textarea>
                </div>

                <div class="full">
                    <label for="attachmentUrl">Đường dẫn tệp đính kèm</label>
                    <input id="attachmentUrl" name="attachmentUrl"
                           type="text" maxlength="500"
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

            <p class="content-spacing">
                <button type="submit">Lưu văn bản</button>
                <a class="btn secondary"
                   href="<c:url value='/manage/content/regulations'><c:param name='season' value='${selectedSeason}'/></c:url>">
                    Làm mới
                </a>
            </p>
        </form>
    </section>

    <section class="panel">
        <h2>Danh sách văn bản</h2>

        <form class="search" method="get"
              action="${pageContext.request.contextPath}/manage/content/regulations">
<input type="hidden" name="season" value="<c:out value='${selectedSeason}'/>">
            <input type="text" name="keyword"
                   placeholder="Nhập tên văn bản cần tìm..."
                   value="<c:out value='${keyword}'/>">
            <button type="submit">Tìm kiếm</button>
        </form>

        <div class="table-wrap content-spacing">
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
                                <c:if test="${item.status ne 'published'}"><a class="btn"
                                   href="<c:url value='/manage/content/regulations'><c:param name='season' value='${selectedSeason}'/><c:param name='editId' value='${item.regulationId}'/></c:url>">Sửa</a></c:if>

                                <form method="post"
                                      action="${pageContext.request.contextPath}/manage/content/regulations">
                                    <input type="hidden" name="csrf"
                                           value="<c:out value='${csrf}'/>">
                                    <input type="hidden" name="action" value="status">
<input type="hidden" name="seasonId" value="<c:out value='${selectedSeason}'/>">
                                    <input type="hidden" name="regulationId"
                                           value="<c:out value='${item.regulationId}'/>">

                                    <select name="status" aria-label="Trạng thái mới">
                                        <c:if test="${item.status ne 'published'}"><option value="draft" <c:if test="${item.status eq 'draft'}">selected</c:if>>Bản nháp</option></c:if>
                                        <option value="published" <c:if test="${item.status eq 'published'}">selected</c:if>>Công bố</option>
                                        <option value="hidden" <c:if test="${item.status eq 'hidden'}">selected</c:if>>Ẩn</option>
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

</c:if>
</div>
</body>
</html>
