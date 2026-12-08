
<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>

<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Báo cáo mùa giải</title>

    <style>
        * {
            box-sizing: border-box;
        }

        body {
            margin: 0;
            padding: 30px 16px;
            background: #f3f6fa;
            color: #243247;
            font-family: Arial, sans-serif;
        }

        .container {
            max-width: 900px;
            margin: auto;
        }

        h1 {
            color: #005baa;
            margin-bottom: 8px;
        }

        .description {
            color: #64748b;
            line-height: 1.6;
        }

        .panel {
            background: white;
            margin-top: 24px;
            padding: 26px;
            border-radius: 12px;
            box-shadow: 0 3px 12px #0000000d;
        }

        label {
            display: block;
            font-weight: bold;
            margin-bottom: 10px;
        }

        select {
            width: 100%;
            padding: 12px;
            border: 1px solid #cbd5e1;
            border-radius: 7px;
            font-size: 15px;
            background: white;
        }

        .button-group {
            display: flex;
            flex-wrap: wrap;
            gap: 12px;
            margin-top: 22px;
        }

        button {
            border: none;
            border-radius: 7px;
            padding: 12px 20px;
            font-size: 15px;
            font-weight: bold;
            cursor: pointer;
            color: white;
        }

        .excel {
            background: #16834a;
        }

        .pdf {
            background: #c0392b;
        }

        button:hover {
            opacity: 0.9;
        }

        .note {
            margin-top: 22px;
            padding: 14px;
            background: #edf5fc;
            border-left: 4px solid #005baa;
            border-radius: 5px;
            line-height: 1.6;
        }

        .empty {
            color: #b42318;
            padding: 12px 0;
        }

        @media (max-width: 600px) {
            .button-group {
                flex-direction: column;
            }

            button {
                width: 100%;
            }
        }
    </style>
</head>

<body>
<div class="container">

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
