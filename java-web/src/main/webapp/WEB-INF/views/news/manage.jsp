<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="moduleTitle" value="Quản lý tin tức"/><c:set var="moduleDescription" value="Soạn, biên tập và công bố thông tin theo từng mùa giải."/><c:set var="moduleKicker" value="TRUNG TÂM NỘI DUNG · MOD-07-01"/><c:set var="moduleGroup" value="content"/><c:set var="moduleSeason" value="${selectedSeason}"/>
<%@ include file="../system/module-start.jspf" %>
<c:set var="contentTab" value="news"/>
<%@ include file="content-tabs.jspf" %>
<c:if test="${not empty param.saved}">
            <p class="auth-success" role="status">Đã lưu thay đổi thành công.</p>
        </c:if>

        <c:if test="${not empty error}">
            <p class="auth-error" role="alert">
                <c:out value="${error}"/>
            </p>
        </c:if>

        <form method="get" action="<c:url value='/manage/content/news'/>" class="content-season module-toolbar module-season-toolbar"><label>Mùa giải <select name="season" required><c:forEach var="s" items="${availableSeasons}"><option value="${s.id}" <c:if test="${s.id eq selectedSeason}">selected</c:if>><c:out value="${s.label}"/></option></c:forEach></select></label> <button type="submit">Chọn mùa giải</button></form>
<c:if test="${empty selectedSeason}"><p>Chưa có mùa giải được phân quyền.</p></c:if>
<c:if test="${not empty selectedSeason}">
        <!-- FORM THÊM / CHỈNH SỬA -->
        <section class="site-surface module-panel manage-section">
            <h2>
                <c:choose>
                    <c:when test="${not empty editNews}">
                        Chỉnh sửa tin tức
                    </c:when>
                    <c:otherwise>
                        Thêm tin tức mới
                    </c:otherwise>
                </c:choose>
            </h2>

            <form class="manage-form module-content-form" method="post"
                  action="<c:url value='/manage/content/news'/>">

                <input type="hidden" name="csrf"
                       value="<c:out value='${csrf}'/>">

                <input type="hidden" name="action" value="save">

                <c:if test="${not empty editNews}">
                    <input type="hidden" name="newsId"
                           value="<c:out value='${editNews.newsId}'/>">
                </c:if>

                <label>
                    Tiêu đề
                    <input type="text" name="title" maxlength="255"
                           value="<c:out value='${editNews.title}'/>"
                           required>
                </label>

                <label>
                    Loại tin tức
                    <select name="category" required>
                        <option value="news"
                            <c:if test="${empty editNews or editNews.category eq 'news'}">
                                selected
                            </c:if>>
                            Tin tức
                        </option>
                        <option value="announcement"
                            <c:if test="${editNews.category eq 'announcement'}">
                                selected
                            </c:if>>
                            Thông báo
                        </option>
                    </select>
                </label>

                <input type="hidden" name="seasonId" value="<c:out value='${selectedSeason}'/>">

                <label>
                    Đường dẫn hình ảnh
                    <input type="text" name="imageUrl" maxlength="500"
                           value="<c:out value='${editNews.imageUrl}'/>">
                </label>

                <label>
                    Nội dung
                    <textarea name="content" rows="8" maxlength="10000" required><c:out value="${editNews.content}"/></textarea>
                </label>

                <label>
                    Trạng thái
                    <select name="status" required>
                        <option value="draft"
                            <c:if test="${empty editNews or editNews.status eq 'draft'}">
                                selected
                            </c:if>>
                            Bản nháp
                        </option>
                        <option value="published"
                            <c:if test="${editNews.status eq 'published'}">
                                selected
                            </c:if>>
                            Công khai
                        </option>
                        <option value="hidden"
                            <c:if test="${editNews.status eq 'hidden'}">
                                selected
                            </c:if>>
                            Đã ẩn
                        </option>
                    </select>
                </label>

                <div class="reference-card-actions">
                    <button type="submit" class="site-button site-button-primary">
                        Lưu tin tức
                    </button>

                    <a class="site-button site-button-secondary"
                       href="<c:url value='/manage/content/news'><c:param name='season' value='${selectedSeason}'/></c:url>">
                        Làm mới biểu mẫu
                    </a>
                </div>
            </form>
        </section>

        <!-- TÌM KIẾM -->
        <section class="site-surface module-panel manage-section">
            <h2>Danh sách tin tức</h2>

            <form method="get" action="<c:url value='/manage/content/news'/>"
                  class="filter-grid">
<input type="hidden" name="season" value="<c:out value='${selectedSeason}'/>">
                <label>
                    Tìm theo tiêu đề
                    <input type="search" name="keyword"
                           value="<c:out value='${keyword}'/>"
                           placeholder="Nhập tiêu đề cần tìm">
                </label>

                <button type="submit"
                        class="site-button site-button-secondary">
                    Tìm kiếm
                </button>

                <a class="site-button site-button-secondary"
                   href="<c:url value='/manage/content/news'><c:param name='season' value='${selectedSeason}'/></c:url>">
                    Xóa tìm kiếm
                </a>
            </form>

            <div class="management-list record-grid">
                <c:forEach items="${newsList}" var="item">
                    <article class="management-item module-record">
                        <h3><c:out value="${item.title}"/></h3>

                        <p class="muted">
                            Loại:
                            <c:choose>
                                <c:when test="${item.category eq 'announcement'}">
                                    Thông báo
                                </c:when>
                                <c:otherwise>
                                    Tin tức
                                </c:otherwise>
                            </c:choose>
                        </p>

                        <p class="manage-description">
                            <c:out value="${item.content}"/>
                        </p>

                        <p class="muted">
                            Trạng thái:
                            <c:choose>
                                <c:when test="${item.status eq 'published'}">
                                    Đã công khai
                                </c:when>
                                <c:when test="${item.status eq 'hidden'}">
                                    Đã ẩn
                                </c:when>
                                <c:otherwise>
                                    Bản nháp
                                </c:otherwise>
                            </c:choose>
                        </p>

                        <div class="management-actions">
                            <a class="site-button site-button-secondary"
                               href="<c:url value='/manage/content/news'>
                                   <c:param name='season' value='${selectedSeason}'/><c:param name='editId' value='${item.newsId}'/>
                               </c:url>">
                                Chỉnh sửa
                            </a>

                            <c:if test="${item.status ne 'published'}">
                                <form method="post"
                                      action="<c:url value='/manage/content/news'/>">
                                    <input type="hidden" name="csrf"
                                           value="<c:out value='${csrf}'/>">
                                    <input type="hidden" name="action" value="status">
<input type="hidden" name="seasonId" value="<c:out value='${selectedSeason}'/>">
                                    <input type="hidden" name="newsId"
                                           value="<c:out value='${item.newsId}'/>">
                                    <input type="hidden" name="status" value="published">

                                    <button type="submit"
                                            class="site-button site-button-primary">
                                        Công khai
                                    </button>
                                </form>
                            </c:if>

                            <c:if test="${item.status eq 'published'}">
                                <form method="post"
                                      action="<c:url value='/manage/content/news'/>">
                                    <input type="hidden" name="csrf"
                                           value="<c:out value='${csrf}'/>">
                                    <input type="hidden" name="action" value="status">
<input type="hidden" name="seasonId" value="<c:out value='${selectedSeason}'/>">
                                    <input type="hidden" name="newsId"
                                           value="<c:out value='${item.newsId}'/>">
                                    <input type="hidden" name="status" value="hidden">

                                    <button type="submit"
                                            class="site-button site-button-secondary">
                                        Ẩn tin
                                    </button>
                                </form>
                            </c:if>
                        </div>
                    </article>
                </c:forEach>
            </div>

            <c:if test="${empty newsList}">
                <p class="muted">Chưa có tin tức nào.</p>
            </c:if>
        </section>
</c:if>
<%@ include file="../system/module-end.jspf" %>
