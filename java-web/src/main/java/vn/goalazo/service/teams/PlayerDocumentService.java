package vn.goalazo.service.teams;

import vn.goalazo.dao.teams.PlayerDocumentRepository;
import vn.goalazo.dao.teams.PlayerRepository;
import vn.goalazo.dao.teams.TeamRepository;
import vn.goalazo.model.teams.Player;
import vn.goalazo.model.teams.PlayerDocument;
import vn.goalazo.model.teams.SeasonRegistrationInfo;
import vn.goalazo.model.teams.Team;
import vn.goalazo.model.teams.TeamsActor;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.*;
import java.util.regex.Pattern;

/**
 * Business service for MOD-03-02 (identity, medical, insurance document verification).
 * Enforces private file keys (never public URLs or path traversal) and recomputes player eligibility.
 */
public final class PlayerDocumentService {
    private static final Set<String> REQUIRED_DOC_TYPES = Set.of(
        PlayerDocument.TYPE_IDENTITY,
        PlayerDocument.TYPE_MEDICAL,
        PlayerDocument.TYPE_INSURANCE
    );
    private static final Set<String> VALID_VERIFY_STATUSES = Set.of(
        PlayerDocument.STATUS_PENDING,
        PlayerDocument.STATUS_APPROVED,
        PlayerDocument.STATUS_REJECTED
    );
    private static final Pattern SAFE_PRIVATE_KEY = Pattern.compile("^[a-zA-Z0-9._\\-/:]{3,500}$");

    private final TeamRepository teamRepo;
    private final PlayerRepository playerRepo;
    private final PlayerDocumentRepository docRepo;

    public PlayerDocumentService(TeamRepository teamRepo, PlayerRepository playerRepo, PlayerDocumentRepository docRepo) {
        this.teamRepo = teamRepo;
        this.playerRepo = playerRepo;
        this.docRepo = docRepo;
    }

    /** Submit a player document reference stored in private storage (never public/ or Git). */
    public PlayerDocument submitDocument(TeamsActor actor, long playerId, String docType, String privateFileKey) throws SQLException {
        Player player = playerRepo.findById(playerId)
            .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy cầu thủ."));
        Team team = teamRepo.findById(player.getTeamId())
            .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đội bóng."));
        SeasonRegistrationInfo season = teamRepo.findSeasonInfo(team.getSeasonId())
            .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy mùa giải."));
        TeamsAuthorization.requireTeamManager(actor, team, season);
        TeamService.requireRosterEditable(actor,season);

        String cleanType = validateDocType(docType);
        String cleanKey = validatePrivateFileKey(privateFileKey);

        PlayerDocument doc = new PlayerDocument(
            0L, playerId, cleanType, cleanKey, PlayerDocument.STATUS_PENDING, null, null
        );
        long id = docRepo.insert(doc);
        doc.setDocumentId(id);
        // A pending replacement invalidates eligibility in the same use case.
        playerRepo.updateEligible(playerId,false);
        return doc;
    }

    /**
     * BTC verifies a player document and atomically updates players.eligible:
     * a player is eligible iff their latest identity, medical, and insurance documents are all approved.
     */
    public PlayerDocument verifyDocument(TeamsActor actor, long documentId, String verifyStatus) throws SQLException {
        PlayerDocument doc = docRepo.findById(documentId)
            .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy giấy tờ cầu thủ."));
        Player player = playerRepo.findById(doc.getPlayerId())
            .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy cầu thủ."));
        Team team = teamRepo.findById(player.getTeamId())
            .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đội bóng."));
        SeasonRegistrationInfo season = teamRepo.findSeasonInfo(team.getSeasonId())
            .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy mùa giải."));
        TeamsAuthorization.requireOrganizerInSeason(actor, season);
        TeamService.requireRosterEditable(actor,season);

        if (verifyStatus == null || !VALID_VERIFY_STATUSES.contains(verifyStatus)) {
            throw new IllegalArgumentException("Trạng thái thẩm định không hợp lệ (pending, approved, rejected).");
        }

        List<PlayerDocument> existing = docRepo.findByPlayer(player.getPlayerId());
        boolean newEligible = computeEligibilityAfterUpdate(existing, documentId, verifyStatus);
        LocalDateTime now = LocalDateTime.now();

        docRepo.verifyAndUpdateEligibility(documentId, player.getPlayerId(), verifyStatus, actor.getUserId(), now, newEligible);
        doc.setVerifyStatus(verifyStatus);
        doc.setVerifiedBy(actor.getUserId());
        doc.setVerifiedAt(now);
        return doc;
    }

    /** Restricted read: only team coach or BTC can inspect a player's document statuses. */
    public List<PlayerDocument> listDocumentsForManage(TeamsActor actor, long playerId) throws SQLException {
        Player player = playerRepo.findById(playerId)
            .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy cầu thủ."));
        Team team = teamRepo.findById(player.getTeamId())
            .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đội bóng."));
        SeasonRegistrationInfo season = teamRepo.findSeasonInfo(team.getSeasonId())
            .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy mùa giải."));
        TeamsAuthorization.requireTeamManager(actor, team, season);
        return docRepo.findByPlayer(playerId);
    }

    static boolean computeEligibilityAfterUpdate(List<PlayerDocument> docs, long updatedDocId, String updatedStatus) {
        Map<String, String> latestByType = new HashMap<>();
        List<PlayerDocument> sorted = new ArrayList<>(docs);
        sorted.sort(Comparator.comparingLong(PlayerDocument::getDocumentId).reversed());
        for (PlayerDocument d : sorted) {
            String status = d.getDocumentId() == updatedDocId ? updatedStatus : d.getVerifyStatus();
            latestByType.putIfAbsent(d.getDocType(), status);
        }
        for (String required : REQUIRED_DOC_TYPES) {
            if (!PlayerDocument.STATUS_APPROVED.equals(latestByType.get(required))) {
                return false;
            }
        }
        return true;
    }

    static String validateDocType(String docType) {
        if (docType == null || !REQUIRED_DOC_TYPES.contains(docType.trim().toLowerCase())) {
            throw new IllegalArgumentException("Loại giấy tờ không hợp lệ (chỉ chấp nhận identity, medical, insurance).");
        }
        return docType.trim().toLowerCase();
    }

    static String validatePrivateFileKey(String key) {
        if (key == null || key.isBlank()) {
            throw new IllegalArgumentException("Khóa lưu trữ riêng tư (private_file_key) không được để trống.");
        }
        String trimmed = key.trim();
        String lower = trimmed.toLowerCase();
        if (!lower.startsWith("private/") || trimmed.endsWith("/") || trimmed.contains("//") || trimmed.contains(":") || trimmed.contains("..") || trimmed.startsWith("/") || trimmed.contains("\\")
                || lower.startsWith("http://") || lower.startsWith("https://")
                || lower.startsWith("public/") || lower.contains("/public/")
                || lower.startsWith("assets/") || !SAFE_PRIVATE_KEY.matcher(trimmed).matches()) {
            throw new IllegalArgumentException("private_file_key không hợp lệ: không được dùng đường dẫn public, URL hoặc ký tự thoát thư mục.");
        }
        return trimmed;
    }
}
