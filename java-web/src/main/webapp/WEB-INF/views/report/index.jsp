<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="../header.jspf" %>
<div class="module-public"><header class="home-hero module-hero"><div class="home-field-lines"></div><div class="module-hero-copy"><p class="module-kicker">TRUNG TÂM BÁO CÁO</p><h1>Báo cáo và thống kê giải bóng đá</h1><p>Tổng hợp kết quả, thành tích và tình hình tổ chức mùa giải.</p></div></header><section class="site-surface module-panel">

        <h2>Xuất báo cáo</h2>

        <c:choose>
            <c:when test="${not empty seasons}">

                <form class="module-form module-export-form" method="get"
                      action="${pageContext.request.contextPath}/reports/export">

                    <label for="season">
                        Chọn mùa giải
                    </label>

                    <select id="season" name="season" required>
                        <c:forEach items="${seasons}" var="item">
                            <option value="${item.id}"
                                ${item.id == selectedSeason ? 'selected' : ''}>
                                <c:out value="${item.label}"/>
                            </option>
                        </c:forEach>
                    </select>

                    <div class="module-actions">
                        <button class="site-button site-button-primary"
                                type="submit"
                                name="format"
                                value="xlsx">
                            Xuất Excel (.xlsx)
                        </button>

                        <button class="site-button site-button-secondary"
                                type="submit"
                                name="format"
                                value="pdf">
                            Xuất PDF (.pdf)
                        </button>
                    </div>

                </form>

            </c:when>

            <c:otherwise>
                <p class="module-empty">
                    Hiện chưa có mùa giải được công bố để tạo báo cáo.
                </p>
            </c:otherwise>
        </c:choose>

        <div class="module-info">
            <strong>Nội dung báo cáo:</strong>
            <ul>
                <li>Tổng số đội bóng đã được duyệt.</li>
                <li>Tổng số trận đấu và số trận đã kết thúc.</li>
                <li>Kết quả các trận đấu đã hoàn thành.</li>
                <li>Thống kê bàn thắng và kiến tạo của cầu thủ.</li>
            </ul>
        </div>

    </section></div>
<%@ include file="../footer.jspf" %>
