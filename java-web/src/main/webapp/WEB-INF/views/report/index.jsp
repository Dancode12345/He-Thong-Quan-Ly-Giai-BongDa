
<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Báo cáo mùa giải</title>

    <link rel="stylesheet" href="<c:url value='/assets/portal/report-export.css'/>">
</head>

<body>
<div class="container">

    <p><a href="<c:url value='/statistics'><c:if test='${not empty selectedSeason}'><c:param name='season' value='${selectedSeason}'/></c:if></c:url>">← Thống kê</a></p>
    <h1>Báo cáo và thống kê giải bóng đá</h1>

    <p class="description">
        Tổng hợp tình hình tổ chức mùa giải, kết quả thi đấu
        và thống kê thành tích cầu thủ.
    </p>

    <section class="panel">

        <h2>Xuất báo cáo</h2>

        <c:choose>
            <c:when test="${not empty seasons}">

                <form method="get"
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

                    <div class="button-group">
                        <button class="excel"
                                type="submit"
                                name="format"
                                value="xlsx">
                            Xuất Excel (.xlsx)
                        </button>

                        <button class="pdf"
                                type="submit"
                                name="format"
                                value="pdf">
                            Xuất PDF (.pdf)
                        </button>
                    </div>

                </form>

            </c:when>

            <c:otherwise>
                <p class="empty">
                    Hiện chưa có mùa giải được công bố để tạo báo cáo.
                </p>
            </c:otherwise>
        </c:choose>

        <div class="note">
            <strong>Nội dung báo cáo:</strong>
            <ul>
                <li>Tổng số đội bóng đã được duyệt.</li>
                <li>Tổng số trận đấu và số trận đã kết thúc.</li>
                <li>Kết quả các trận đấu đã hoàn thành.</li>
                <li>Thống kê bàn thắng và kiến tạo của cầu thủ.</li>
            </ul>
        </div>

    </section>
</div>
</body>
</html>
