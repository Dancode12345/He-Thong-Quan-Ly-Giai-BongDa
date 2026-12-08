
package vn.goalazo.service.news;

import vn.goalazo.model.news.Regulation;

import java.text.Normalizer;
import java.util.Set;

public final class RegulationService {

    private static final Set<String> STATUSES =
            Set.of("draft", "published", "hidden");

    private RegulationService() {
    }

    public static void validate(Regulation regulation) {

        if (regulation == null) {
            throw new IllegalArgumentException(
                    "Thông tin điều lệ không hợp lệ."
            );
        }

        String title = regulation.getTitle();

        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException(
                    "Tiêu đề điều lệ không được để trống."
            );
        }

        title = title.trim();

        if (title.length() > 255) {
            throw new IllegalArgumentException(
                    "Tiêu đề không được vượt quá 255 ký tự."
            );
        }

        if (regulation.getSeasonId() <= 0) {
            throw new IllegalArgumentException(
                    "Mùa giải không hợp lệ."
            );
        }

        if (regulation.getVersion() < 1
                || regulation.getVersion() > 65535) {
            throw new IllegalArgumentException(
                    "Phiên bản phải nằm trong khoảng 1 đến 65535."
            );
        }

        String status = regulation.getStatus();

        if (status == null) {
            status = "draft";
        }

        status = status.trim().toLowerCase();

        if (!STATUSES.contains(status)) {
            throw new IllegalArgumentException(
                    "Trạng thái điều lệ không hợp lệ."
            );
        }

        String attachmentUrl = regulation.getAttachmentUrl();

        if (attachmentUrl != null) {
            attachmentUrl = attachmentUrl.trim();

            if (attachmentUrl.isEmpty()) {
                attachmentUrl = null;
            }

            if (attachmentUrl != null
                    && attachmentUrl.length() > 500) {
                throw new IllegalArgumentException(
                        "Đường dẫn tài liệu không được vượt quá 500 ký tự."
                );
            }
        }

        regulation.setTitle(title);
        regulation.setStatus(status);
        regulation.setAttachmentUrl(attachmentUrl);
    }
}
