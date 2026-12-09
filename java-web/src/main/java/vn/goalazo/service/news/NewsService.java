
package vn.goalazo.service.news;

import vn.goalazo.model.news.News;

import java.text.Normalizer;
import java.util.Locale;
import java.util.Set;

public final class NewsService {

    private static final Set<String> ALLOWED_CATEGORIES = Set.of(
        News.CATEGORY_NEWS,
        News.CATEGORY_ANNOUNCEMENT
    );

    private static final Set<String> ALLOWED_STATUSES = Set.of(
        News.STATUS_DRAFT,
        News.STATUS_PUBLISHED,
        News.STATUS_HIDDEN
    );

    private NewsService() {
    }

    /**
     * Kiểm tra và chuẩn hóa dữ liệu trước khi lưu tin tức.
     */
    public static News validate(News news) {

        if (news == null) {
            throw new IllegalArgumentException("Dữ liệu tin tức không hợp lệ.");
        }

        String title = requireText(news.getTitle(), "Tiêu đề", 255);
        String content = requireText(news.getContent(), "Nội dung", 10000);

        String category = normalizeValue(
            news.getCategory(),
            News.CATEGORY_NEWS
        );

        String status = normalizeValue(
            news.getStatus(),
            News.STATUS_DRAFT
        );

        if (!ALLOWED_CATEGORIES.contains(category)) {
            throw new IllegalArgumentException("Loại tin tức không hợp lệ.");
        }

        if (!ALLOWED_STATUSES.contains(status)) {
            throw new IllegalArgumentException("Trạng thái tin tức không hợp lệ.");
        }

        String imageUrl = ContentAccess.optionalUrl(news.getImageUrl());

        news.setTitle(title);
        news.setContent(content);
        news.setCategory(category);
        news.setStatus(status);
        news.setImageUrl(imageUrl);
        if(news.getSlug()==null||news.getSlug().isBlank()){
            String slug=generateSlug(title);
            if(slug.isBlank())slug="tin-tuc";
            news.setSlug(slug.substring(0,Math.min(200,slug.length()))+"-"+java.util.UUID.randomUUID());
        }

        if (news.getSeasonId() == null || news.getSeasonId() <= 0) {
            throw new IllegalArgumentException("Mã mùa giải không hợp lệ.");
        }

        return news;
    }

    /**
     * Tạo slug từ tiêu đề tiếng Việt.
     * Ví dụ: "Khai mạc giải bóng đá" -> "khai-mac-giai-bong-da"
     */
    public static String generateSlug(String title) {

        String normalized = Normalizer.normalize(
            title.trim().toLowerCase(Locale.ROOT),
            Normalizer.Form.NFD
        );

        normalized = normalized.replaceAll("\\p{M}+", "");
        normalized = normalized.replace('đ', 'd');

        normalized = normalized.replaceAll("[^a-z0-9]+", "-");

        normalized = normalized.replaceAll("^-|-$", "");

        return normalized;
    }

    private static String requireText(
        String value,
        String field,
        int maxLength
    ) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " không được để trống.");
        }

        String result = value.trim();

        if (result.length() > maxLength) {
            throw new IllegalArgumentException(
                field + " không được vượt quá " + maxLength + " ký tự."
            );
        }

        return result;
    }

    private static String optionalText(
        String value,
        String field,
        int maxLength
    ) {
        if (value == null || value.isBlank()) {
            return null;
        }

        String result = value.trim();

        if (result.length() > maxLength) {
            throw new IllegalArgumentException(
                field + " không được vượt quá " + maxLength + " ký tự."
            );
        }

        return result;
    }

    private static String normalizeValue(String value, String defaultValue) {
        if (value == null || value.isBlank()) {
            return defaultValue;
        }

        return value.trim().toLowerCase(Locale.ROOT);
    }
}
