
<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="../header.jspf" %>

<main class="site-container">
    <section class="manage-card site-surface">
        <div class="workspace-heading">
            <div>
                <h1>Quản lý tin tức</h1>
                <p>Thêm, chỉnh sửa, tìm kiếm và quản lý trạng thái tin tức.</p>
            </div>
            <a class="site-button site-button-secondary"
               href="<c:url value='/manage/competitions'/>">
                Quay lại quản lý
            </a>
        </div>

        <c:if test="${not empty param.saved}">
            <p class="auth-success" role="status">Đã lưu thay đổi thành công.</p>
        </c:if>

        <c:if test="${not empty error}">
            <p class="auth-error" role="alert">
                <c:out value="${error}"/>
            </p>
        </c:if>

        <!-- FORM THÊM / CHỈNH SỬA -->
        <section class="manage-section">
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

            <form class="manage-form" method="post"
                  action="<c:url value='/manage/content'/>">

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

                <label>
                    Mùa giải (ID, có thể để trống)
                    <input type="number" name="seasonId" min="1"
                           value="<c:out value='${editNews.seasonId}'/>">
                </label>

                <label>
                    Đường dẫn hình ảnh
                    <input type="text" name="imageUrl" maxlength="500"
                           value="<c:out value='${editNews.imageUrl}'/>">
                </label>

                <label>
                    Nội dung
                    <textarea name="content" rows="8" required><c:out value="${editNews.content}"/></textarea>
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
                       href="<c:url value='/manage/content'/>">
                        Làm mới biểu mẫu
                    </a>
                </div>
            </form>
        </section>

        <!-- TÌM KIẾM -->
        <section class="manage-section">
            <h2>Danh sách tin tức</h2>

            <form method="get" action="<c:url value='/manage/content'/>"
                  class="filter-grid">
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
                   href="<c:url value='/manage/content'/>">
                    Xóa tìm kiếm
                </a>
            </form>

            <div class="management-list record-grid">
                <c:forEach items="${newsList}" var="item">
                    <article class="management-item">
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
                               href="<c:url value='/manage/content'>
                                   <c:param name='editId' value='${item.newsId}'/>
                               </c:url>">
                                Chỉnh sửa
                            </a>

                            <c:if test="${item.status ne 'published'}">
                                <form method="post"
                                      action="<c:url value='/manage/content'/>">
                                    <input type="hidden" name="csrf"
                                           value="<c:out value='${csrf}'/>">
                                    <input type="hidden" name="action" value="status">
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
                                      action="<c:url value='/manage/content'/>">
                                    <input type="hidden" name="csrf"
                                           value="<c:out value='${csrf}'/>">
                                    <input type="hidden" name="action" value="status">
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
    </section>
</main>

<%@ include file="../footer.jspf" %>
