<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="../header.jspf" %>
<section class="home-hero page-hero">
    <div class="home-field-lines"></div>
    <div class="page-hero-copy">
        <p class="hero-feature-kicker">QUẢN LÝ CẦU THỦ &amp; HỒ SƠ (MOD-03-01..03)</p>
        <h1>Danh sách cầu thủ, số áo &amp; giấy tờ</h1>
        <p>Đội bóng #<c:out value="${teamId}"/></p>
    </div>
</section>

<section class="site-surface pad">
    <h2>Đăng ký cầu thủ mới (MOD-03-01)</h2>
    <form method="post" action="<c:url value='/manage/teams/players'/>" class="filter-grid">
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

<section class="site-surface pad">
    <h2>Danh sách cầu thủ, số áo &amp; thẩm định giấy tờ (MOD-03-02, MOD-03-03)</h2>
    <div class="table-scroll">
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
                        <td><span class="status-tag"><c:out value="${p.eligible ? 'Đủ điều kiện' : 'Chưa đủ'}"/></span></td>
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
                        <td>
                            <form method="post" action="<c:url value='/manage/teams/players'/>">
                                <input type="hidden" name="csrf" value="<c:out value='${csrf}'/>"><input type="hidden" name="action" value="submit_document"><input type="hidden" name="teamId" value="${teamId}"><input type="hidden" name="playerId" value="${p.playerId}">
                                <label>Loại giấy tờ<select name="docType"><option value="identity">Định danh</option><option value="medical">Y tế</option><option value="insurance">Bảo hiểm</option></select></label><label>Mã tệp riêng tư<input name="privateFileKey" maxlength="500" required></label><button type="submit">Nộp hồ sơ</button>
                            </form>
                            <c:forEach items="${docsByPlayer[p.playerId]}" var="d">
                                <div>
                                    <strong><c:out value="${d.docType}"/></strong>:
                                    <span class="status-tag"><c:out value="${d.verifyStatus}"/></span>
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
                            </c:forEach>
                        </td>
                    </tr>
                </c:forEach>
            </tbody>
        </table>
    </div>
</section>
<%@ include file="../footer.jspf" %>
