<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="moduleTitle" value="Quản lý bảng đấu"/><c:set var="moduleDescription" value="Tạo, sắp xếp và khóa bảng đấu."/><c:set var="moduleKicker" value="TỔ CHỨC THI ĐẤU · MOD-04-01"/><c:set var="moduleGroup" value="fixtures"/><c:set var="moduleSeason" value="${seasonId}"/>
<%@ include file="../system/module-start.jspf" %>
<c:set var="fixtureTab" value="groups"/>
<%@ include file="module-tabs.jspf" %>
<c:set var="lockedCount" value="0"/><c:forEach var="g" items="${groups}"><c:if test="${g.locked}"><c:set var="lockedCount" value="${lockedCount+1}"/></c:if></c:forEach><div class="module-stats"><article class="site-surface module-stat"><span>TỔNG SỐ BẢNG</span><strong><c:out value="${groups.size()}"/></strong><small>Bảng trong mùa giải</small></article><article class="site-surface module-stat"><span>ĐANG MỞ</span><strong><c:out value="${groups.size()-lockedCount}"/></strong><small>Chưa khóa bảng</small></article><article class="site-surface module-stat"><span>ĐÃ KHÓA</span><strong><c:out value="${lockedCount}"/></strong><small>Bảo vệ kết quả chia bảng</small></article></div><c:if test="${not empty param.msg}">
        <p class="auth-success" role="status">Đã lưu thay đổi bảng đấu.</p>
    </c:if>

    <c:if test="${not empty error}">
        <p class="auth-error" role="alert"><c:out value="${error}"/>
        </p>
    </c:if>

    <section class="site-surface module-panel">
        <h2>Tạo bảng đấu mới</h2>
        <form class="module-grid-form" method="post" action="<c:url value='/manage/fixtures/groups'/>">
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
            <button class="site-button site-button-primary" type="submit">+ Tạo bảng</button>
        </form>
    </section>

    <section class="site-surface module-panel">
        <h2>Danh sách bảng đấu</h2>
        <div class="table-scroll module-table"><table class="data-table">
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
                            <label class="module-lock"><input aria-label="Khóa bảng" form="group-${g.groupId}" type="checkbox" name="locked" <c:if test="${g.locked}">checked</c:if>><span class="module-status ${g.locked ? 'warning' : 'positive'}">${g.locked ? 'Đã khóa' : 'Đang mở'}</span></label>
                        </td>
                        <td><button form="group-${g.groupId}" class="site-button site-button-secondary" type="submit">Lưu</button></td>
                    
                </tr>
            </c:forEach>
            <c:if test="${empty groups}">
                <tr>
                    <td colspan="6">Chưa có bảng đấu nào cho mùa giải này.</td>
                </tr>
            </c:if>
            </tbody>
        </table></div>
    </section>
<%@ include file="../system/module-end.jspf" %>
