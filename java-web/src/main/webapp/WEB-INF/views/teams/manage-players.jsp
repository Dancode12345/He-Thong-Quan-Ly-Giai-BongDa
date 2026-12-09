<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="moduleTitle" value="Danh sách cầu thủ, số áo & giấy tờ"/><c:set var="moduleDescription" value="Đăng ký cầu thủ, quản lý số áo và thẩm định điều kiện thi đấu."/><c:set var="moduleKicker" value="CẦU THỦ · MOD-03"/><c:set var="moduleGroup" value="teams"/><c:set var="moduleSeason" value="${param.season}"/><c:set var="moduleContext" value="Đội bóng #${teamId}"/>
<%@ include file="../system/module-start.jspf" %>
<c:if test="${not empty param.season}"><div class="module-tabs"><a href="<c:url value='/manage/teams'><c:param name='season' value='${param.season}'/></c:url>">← Danh sách đội bóng</a><a href="<c:url value='/manage/fixtures'><c:param name='season' value='${param.season}'/></c:url>">Lịch thi đấu</a></div></c:if><div class="module-stats"><article class="site-surface module-stat"><span>CẦU THỦ</span><strong><c:out value="${players.size()}"/></strong><small>Trong hồ sơ đội bóng</small></article><article class="site-surface module-stat"><span>ĐỘI BÓNG</span><strong><c:out value="${teamId}"/></strong><small>Mã đội đang quản lý</small></article></div><section class="site-surface module-panel">
    <h2>Đăng ký cầu thủ mới</h2>
    <form method="post" action="<c:url value='/manage/teams/players'/>" class="module-grid-form">
        <input type="hidden" name="csrf" value="<c:out value='${csrf}'/>">
        <input type="hidden" name="action" value="register_player">
        <input type="hidden" name="teamId" value="<c:out value='${teamId}'/>">
        <label>Họ và tên<input class="site-select" type="text" name="fullName" maxlength="150" required></label>
        <label>Ngày sinh<input class="site-select" type="date" name="birthDate"></label>
        <label>Vị trí
            <select class="site-select" name="position" required>
                <option value="GK">GK - Thủ môn</option>
                <option value="DF">DF - Hậu vệ</option>
                <option value="MF">MF - Tiền vệ</option>
                <option value="FW">FW - Tiền đạo</option>
            </select>
        </label>
        <label>Số áo (1–99)<input class="site-select" type="number" name="jerseyNumber" min="1" max="99"></label>
        <button class="site-button site-button-primary" type="submit">Thêm cầu thủ</button>
    </form>
</section>

<section class="site-surface module-panel">
    <h2>Danh sách cầu thủ, số áo &amp; thẩm định giấy tờ</h2>
    <div class="table-scroll module-table">
        <table>
            <thead>
                <tr>
                    <th scope="col">Số áo</th>
                    <th scope="col">Họ tên</th>
                    <th scope="col">Vị trí</th>
                    <th scope="col">Đủ điều kiện</th>
                    <th scope="col">Đổi số áo</th>
                    <th scope="col">Giấy tờ (CCCD / Y tế / Bảo hiểm)</th>
                </tr>
            </thead>
            <tbody>
                <c:forEach items="${players}" var="p">
                    <tr>
                        <td><c:out value="${empty p.jerseyNumber ? '—' : p.jerseyNumber}"/></td>
                        <td><c:out value="${p.fullName}"/></td>
                        <td><c:out value="${p.position}"/></td>
                        <td><span class="module-status ${p.eligible ? 'positive' : 'warning'}"><c:out value="${p.eligible ? 'Đủ điều kiện' : 'Chưa đủ'}"/></span></td>
                        <td>
                            <form method="post" action="<c:url value='/manage/teams/players'/>">
        <input type="hidden" name="csrf" value="<c:out value='${csrf}'/>">
                                <input type="hidden" name="action" value="assign_jersey">
                                <input type="hidden" name="teamId" value="<c:out value='${teamId}'/>">
                                <input type="hidden" name="playerId" value="<c:out value='${p.playerId}'/>">
                                <input class="site-select" type="number" name="jerseyNumber" min="1" max="99" value="<c:out value='${p.jerseyNumber}'/>" required>
                                <button class="site-button site-button-secondary" type="submit">Lưu</button>
                            </form>
                        </td>
                        <td><details class="module-details"><summary>Hồ sơ giấy tờ</summary>
                            <form class="module-stack" method="post" action="<c:url value='/manage/teams/players'/>">
                                <input type="hidden" name="csrf" value="<c:out value='${csrf}'/>"><input type="hidden" name="action" value="submit_document"><input type="hidden" name="teamId" value="${teamId}"><input type="hidden" name="playerId" value="${p.playerId}">
                                <label>Loại giấy tờ<select name="docType"><option value="identity">Định danh</option><option value="medical">Y tế</option><option value="insurance">Bảo hiểm</option></select></label><label>Mã tệp riêng tư<input name="privateFileKey" maxlength="500" required></label><button type="submit">Nộp hồ sơ</button>
                            </form>
                            <c:forEach items="${docsByPlayer[p.playerId]}" var="d">
                                <div>
                                    <strong><c:out value="${d.docType eq 'identity' ? 'Định danh' : d.docType eq 'medical' ? 'Y tế' : d.docType eq 'insurance' ? 'Bảo hiểm' : d.docType}"/></strong>:
                                    <span class="module-status ${d.verifyStatus eq 'approved' ? 'positive' : d.verifyStatus eq 'rejected' ? 'danger' : 'warning'}"><c:out value="${d.verifyStatus eq 'approved' ? 'Đã duyệt' : d.verifyStatus eq 'rejected' ? 'Từ chối' : 'Chờ duyệt'}"/></span>
                                    <c:if test="${teamOrganizer}"><form method="post" action="<c:url value='/manage/teams/players'/>">
        <input type="hidden" name="csrf" value="<c:out value='${csrf}'/>">
                                        <input type="hidden" name="action" value="verify_document">
                                        <input type="hidden" name="teamId" value="<c:out value='${teamId}'/>">
                                        <input type="hidden" name="documentId" value="<c:out value='${d.documentId}'/>">
                                        <select class="site-select" name="verifyStatus">
                                            <option value="approved">Duyệt</option>
                                            <option value="rejected">Từ chối</option>
                                            <option value="pending">Chờ duyệt</option>
                                        </select>
                                        <button class="site-button site-button-secondary" type="submit">Thẩm định</button>
                                    </form></c:if>
                                </div>
                            </c:forEach></details>
                        </td>
                    </tr>
                </c:forEach><c:if test="${empty players}"><tr><td colspan="6">Chưa có cầu thủ được đăng ký.</td></tr></c:if>
            </tbody>
        </table>
    </div>
</section>
<%@ include file="../system/module-end.jspf" %>
