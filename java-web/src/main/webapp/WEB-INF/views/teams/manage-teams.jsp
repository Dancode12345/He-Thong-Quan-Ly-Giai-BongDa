<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="moduleTitle" value="Quản lý hồ sơ & đăng ký đội bóng"/><c:set var="moduleDescription" value="Theo dõi hồ sơ, duyệt đội tham gia và chốt danh sách chính thức."/><c:set var="moduleKicker" value="ĐỘI BÓNG · MOD-02"/><c:set var="moduleGroup" value="teams"/><c:set var="moduleSeason" value="${selectedSeason}"/><c:set var="moduleContext" value=""/>
<%@ include file="../system/module-start.jspf" %>
<div class="module-stats"><article class="site-surface module-stat"><span>ĐỘI BÓNG</span><strong><c:out value="${teams.size()}"/></strong><small>Trong phạm vi được cấp quyền</small></article><article class="site-surface module-stat"><span>MÙA GIẢI</span><strong><c:out value="${selectedSeason}"/></strong><small>Mã mùa giải đang quản lý</small></article></div><section class="site-surface module-panel">
    <h2>Đăng ký đội bóng mới</h2>
    <form method="post" action="<c:url value='/manage/teams'/>" class="module-grid-form">
        <input type="hidden" name="csrf" value="<c:out value='${csrf}'/>">
        <input type="hidden" name="action" value="register">
        <input type="hidden" name="seasonId" value="<c:out value='${selectedSeason}'/>">
        <label>Tên đội bóng<input class="site-select" type="text" name="name" maxlength="150" required></label>
        <label>Mã viết tắt<input class="site-select" type="text" name="shortName" maxlength="40"></label>
        <label>Địa phương<input class="site-select" type="text" name="city" maxlength="120"></label>
        <label>Màu áo sân nhà<input class="site-select" type="text" name="homeColor" maxlength="50"></label>
        <label>Màu áo sân khách<input class="site-select" type="text" name="awayColor" maxlength="50"></label>
        <label>HLV trưởng<input class="site-select" type="text" name="coachName" maxlength="150"></label>
        <button class="site-button site-button-primary" type="submit">Gửi đăng ký</button>
    </form>
</section>

<section class="site-surface module-panel">
    <h2>Danh sách đội bóng trong mùa giải</h2>
    <c:if test="${teamOrganizer}"><form class="module-actions" method="post" action="<c:url value='/manage/teams'/>">
        <input type="hidden" name="csrf" value="<c:out value='${csrf}'/>">
        <input type="hidden" name="action" value="close_registration">
        <input type="hidden" name="seasonId" value="<c:out value='${selectedSeason}'/>">
        <button class="site-button site-button-secondary" type="submit">Chốt đăng ký mùa giải</button>
    </form></c:if>
    <div class="table-scroll module-table">
        <table>
            <thead>
                <tr>
                    <th scope="col">Đội bóng</th>
                    <th scope="col">Mã</th>
                    <th scope="col">Địa phương</th>
                    <th scope="col">HLV</th>
                    <th scope="col">Trạng thái</th>
                    <th scope="col">Ghi chú duyệt</th>
                    <th scope="col">Thao tác</th>
                </tr>
            </thead>
            <tbody>
                <c:forEach items="${teams}" var="t">
                    <tr>
                        <td><c:out value="${t.name}"/></td>
                        <td><c:out value="${empty t.shortName ? '—' : t.shortName}"/></td>
                        <td><c:out value="${empty t.city ? '—' : t.city}"/></td>
                        <td><c:out value="${empty t.coachName ? '—' : t.coachName}"/></td>
                        <td><span class="module-status ${t.status eq 'approved' ? 'positive' : t.status eq 'rejected' ? 'danger' : 'warning'}"><c:out value="${t.status eq 'approved' ? 'Đã duyệt' : t.status eq 'rejected' ? 'Từ chối' : 'Chờ duyệt'}"/></span></td>
                        <td><c:out value="${empty t.reviewNote ? '—' : t.reviewNote}"/></td>
                        <td>
                            <a class="site-button site-button-secondary" href="<c:url value='/manage/teams/players'><c:param name='teamId' value='${t.teamId}'/><c:param name='season' value='${selectedSeason}'/></c:url>">Cầu thủ &amp; giấy tờ</a><details class="module-details"><summary>Chỉnh sửa hồ sơ CLB</summary><form class="module-stack" method="post" action="<c:url value='/manage/teams'/>"><input type="hidden" name="csrf" value="<c:out value='${csrf}'/>"><input type="hidden" name="action" value="update_profile"><input type="hidden" name="seasonId" value="${selectedSeason}"><input type="hidden" name="teamId" value="${t.teamId}"><input type="hidden" name="managementJson" value="<c:out value='${t.managementJson}'/>"><label>Mã viết tắt<input name="shortName" maxlength="40" value="<c:out value='${t.shortName}'/>"></label><label>Địa phương<input name="city" maxlength="120" value="<c:out value='${t.city}'/>"></label><label>Áo sân nhà<input name="homeColor" maxlength="50" value="<c:out value='${t.homeColor}'/>"></label><label>Áo sân khách<input name="awayColor" maxlength="50" value="<c:out value='${t.awayColor}'/>"></label><label>HLV trưởng<input name="coachName" maxlength="150" value="<c:out value='${t.coachName}'/>"></label><button class="site-button site-button-primary" type="submit">Lưu hồ sơ</button></form></details>
                            <c:if test="${teamOrganizer}"><form method="post" action="<c:url value='/manage/teams'/>">
        <input type="hidden" name="csrf" value="<c:out value='${csrf}'/>">
                                <input type="hidden" name="action" value="review">
                                <input type="hidden" name="seasonId" value="<c:out value='${selectedSeason}'/>">
                                <input type="hidden" name="teamId" value="<c:out value='${t.teamId}'/>">
                                <select class="site-select" name="status">
                                    <option value="approved" <c:if test="${t.status eq 'approved'}">selected</c:if>>Duyệt</option>
                                    <option value="pending" <c:if test="${t.status eq 'pending'}">selected</c:if>>Yêu cầu bổ sung</option>
                                    <option value="rejected" <c:if test="${t.status eq 'rejected'}">selected</c:if>>Từ chối</option>
                                </select>
                                <input class="site-select" type="text" name="reviewNote" placeholder="Ghi chú duyệt...">
                                <button class="site-button site-button-secondary" type="submit">Cập nhật</button>
                            </form></c:if>
                        </td>
                    </tr>
                </c:forEach><c:if test="${empty teams}"><tr><td colspan="7">Chưa có đội bóng trong phạm vi quản lý.</td></tr></c:if>
            </tbody>
        </table>
    </div>
</section>
<%@ include file="../system/module-end.jspf" %>
