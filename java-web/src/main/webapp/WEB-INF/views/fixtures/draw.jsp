<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="moduleTitle" value="Hạt giống & bốc thăm"/><c:set var="moduleDescription" value="Phân nhóm hạt giống và chia bảng tự động hoặc thủ công."/><c:set var="moduleKicker" value="TỔ CHỨC THI ĐẤU · MOD-04-02"/><c:set var="moduleGroup" value="fixtures"/><c:set var="moduleSeason" value="${seasonId}"/>
<%@ include file="../system/module-start.jspf" %>
<c:set var="fixtureTab" value="draw"/>
<%@ include file="module-tabs.jspf" %>
<div class="module-stats"><article class="site-surface module-stat"><span>ĐỘI ĐÃ DUYỆT</span><strong><c:out value="${teams.size()}"/></strong><small>Đủ điều kiện phân bảng</small></article><article class="site-surface module-stat"><span>BẢNG ĐẤU</span><strong><c:out value="${groups.size()}"/></strong><small>Trong mùa giải</small></article><article class="site-surface module-stat"><span>NHÓM HẠT GIỐNG</span><strong><c:out value="${selectedPotCount}"/></strong><small>Số nhóm đang chọn</small></article></div><c:if test="${not empty param.msg}">
        <p class="auth-success" role="status">Thao tác thành công: <c:out value="${param.msg}" /></p>
    </c:if>
    <c:if test="${not empty param.error}">
        <p class="auth-error" role="alert">Lỗi: <c:out value="${param.error}" /></p>
    </c:if>
    <c:if test="${not empty errorMessage}">
        <p class="auth-error" role="alert">Lỗi: <c:out value="${errorMessage}" /></p>
    </c:if><section class="site-surface module-panel"><h2>Đội bóng &amp; hạt giống</h2>

    <c:choose>
        <c:when test="${empty teams}">
            <p>Chưa có đội bóng nào ở trạng thái approved trong mùa giải này.</p>
        </c:when>
        <c:otherwise>
            <form class="module-form" method="post" action="<c:url value='/manage/fixtures/draw'/>">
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

                <div class="table-scroll module-table"><table class="data-table">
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
                </table></div>

                <br />
                <button type="submit" name="action" value="manual_assign">Lưu phân bảng thủ công</button>
            </form>
        </c:otherwise>
    </c:choose></section>
<%@ include file="../system/module-end.jspf" %>
