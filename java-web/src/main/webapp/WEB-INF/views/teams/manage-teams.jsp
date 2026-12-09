<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="../header.jspf" %>
<section class="home-hero page-hero">
    <div class="home-field-lines"></div>
    <div class="page-hero-copy">
        <p class="hero-feature-kicker">QUẢN TRỊ ĐỘI BÓNG (MOD-02-01..04)</p>
        <h1>Quản lý hồ sơ &amp; đăng ký đội bóng</h1>
        <p>Mùa giải #<c:out value="${selectedSeason}"/></p>
    </div>
</section>

<section class="site-surface pad">
    <h2>Đăng ký đội bóng mới (MOD-02-01)</h2>
    <form method="post" action="<c:url value='/manage/teams'/>" class="filter-grid">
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

<section class="site-surface pad">
    <h2>Danh sách đội bóng trong mùa giải (MOD-02-02..04)</h2>
    <c:if test="${teamOrganizer}"><form method="post" action="<c:url value='/manage/teams'/>">
        <input type="hidden" name="csrf" value="<c:out value='${csrf}'/>">
        <input type="hidden" name="action" value="close_registration">
        <input type="hidden" name="seasonId" value="<c:out value='${selectedSeason}'/>">
        <button class="site-button site-button-secondary" type="submit">Chốt đăng ký mùa giải</button>
    </form></c:if>
    <div class="table-scroll">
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
                        <td><span class="status-tag"><c:out value="${t.status}"/></span></td>
                        <td><c:out value="${empty t.reviewNote ? '—' : t.reviewNote}"/></td>
                        <td>
                            <a href="<c:url value='/manage/teams/players'><c:param name='teamId' value='${t.teamId}'/></c:url>">Cầu thủ</a>
                            <c:if test="${teamOrganizer}"><form method="post" action="<c:url value='/manage/teams'/>">
        <input type="hidden" name="csrf" value="<c:out value='${csrf}'/>">
                                <input type="hidden" name="action" value="review">
                                <input type="hidden" name="seasonId" value="<c:out value='${selectedSeason}'/>">
                                <input type="hidden" name="teamId" value="<c:out value='${t.teamId}'/>">
                                <select class="site-select" name="status">
                                    <option value="approved">Duyệt</option>
                                    <option value="pending">Yêu cầu bổ sung</option>
                                    <option value="rejected">Từ chối</option>
                                </select>
                                <input class="site-select" type="text" name="reviewNote" placeholder="Ghi chú duyệt...">
                                <button class="site-button site-button-secondary" type="submit">Cập nhật</button>
                            </form></c:if>
                        </td>
                    </tr>
                </c:forEach>
            </tbody>
        </table>
    </div>
</section>
<%@ include file="../footer.jspf" %>
