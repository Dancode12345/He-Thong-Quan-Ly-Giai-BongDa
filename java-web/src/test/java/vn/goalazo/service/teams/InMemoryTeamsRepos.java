package vn.goalazo.service.teams;

import vn.goalazo.dao.teams.MatchLineupRepository;
import vn.goalazo.dao.teams.PlayerDocumentRepository;
import vn.goalazo.dao.teams.PlayerRepository;
import vn.goalazo.dao.teams.TeamRepository;
import vn.goalazo.model.teams.*;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

/**
 * In-memory repositories for fast, deterministic unit testing of all 8 teams modules without requiring SQL Server.
 */
final class InMemoryTeamsRepos {
    private final AtomicLong teamSeq = new AtomicLong(1);
    private final AtomicLong playerSeq = new AtomicLong(1);
    private final AtomicLong docSeq = new AtomicLong(1);
    private final AtomicLong lineupSeq = new AtomicLong(1);

    final Map<Long, SeasonRegistrationInfo> seasons = new LinkedHashMap<>();
    final Map<Long, Team> teams = new LinkedHashMap<>();
    final Map<Long, Player> players = new LinkedHashMap<>();
    final Map<Long, PlayerDocument> documents = new LinkedHashMap<>();
    final Map<Long, MatchContext> matches = new LinkedHashMap<>();
    final Map<String, List<MatchLineupEntry>> lineups = new LinkedHashMap<>();

    final TeamRepository teamRepo = new TeamRepository() {
        @Override
        public Optional<SeasonRegistrationInfo> findSeasonInfo(long seasonId) {
            return Optional.ofNullable(seasons.get(seasonId));
        }

        @Override
        public Optional<Team> findById(long teamId) {
            Team t = teams.get(teamId);
            return t == null ? Optional.empty() : Optional.of(copyTeam(t));
        }

        @Override
        public List<Team> findBySeason(long seasonId, String statusFilter) {
            List<Team> result = new ArrayList<>();
            for (Team t : teams.values()) {
                if (t.getSeasonId() == seasonId && (statusFilter == null || statusFilter.equals(t.getStatus()))) {
                    result.add(copyTeam(t));
                }
            }
            return result;
        }

        @Override
        public boolean existsNameInSeason(long seasonId, String name, Long excludeTeamId) {
            String norm = name.trim().toLowerCase(Locale.ROOT);
            for (Team t : teams.values()) {
                if (t.getSeasonId() == seasonId
                        && t.getName().trim().toLowerCase(Locale.ROOT).equals(norm)
                        && (excludeTeamId == null || t.getTeamId() != excludeTeamId)) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public long insert(Team team) {
            long id = teamSeq.getAndIncrement();
            Team copy = copyTeam(team);
            copy.setTeamId(id);
            teams.put(id, copy);
            return id;
        }

        @Override
        public void updateReviewStatus(long teamId, String status, String reviewNote) {
            Team t = teams.get(teamId);
            if (t != null) {
                t.setStatus(status);
                t.setReviewNote(reviewNote);
            }
        }

        @Override
        public void updateClubProfile(long teamId, String shortName, String city, String homeColor,
                                      String awayColor, String coachName, String managementJson) {
            Team t = teams.get(teamId);
            if (t != null) {
                t.setShortName(shortName);
                t.setCity(city);
                t.setHomeColor(homeColor);
                t.setAwayColor(awayColor);
                t.setCoachName(coachName);
                t.setManagementJson(managementJson);
            }
        }

        @Override
        public void setSeasonRegistrationClosed(long seasonId, boolean closed) {
            SeasonRegistrationInfo old = seasons.get(seasonId);
            if (old != null) {
                seasons.put(seasonId, new SeasonRegistrationInfo(
                    old.getSeasonId(), old.getCompetitionId(), old.getName(),
                    old.getPlayersPerSide(), old.getStatus(), closed
                ));
            }
        }
    };

    final PlayerRepository playerRepo = new PlayerRepository() {
        @Override
        public Optional<Player> findById(long playerId) {
            Player p = players.get(playerId);
            return p == null ? Optional.empty() : Optional.of(copyPlayer(p));
        }

        @Override
        public List<Player> findByTeam(long teamId, boolean eligibleOnly) {
            List<Player> result = new ArrayList<>();
            for (Player p : players.values()) {
                if (p.getTeamId() == teamId && (!eligibleOnly || p.isEligible())) {
                    result.add(copyPlayer(p));
                }
            }
            return result;
        }

        @Override
        public int countEligibleWithJersey(long teamId) {
            int count = 0;
            for (Player p : players.values()) {
                if (p.getTeamId() == teamId && p.isEligible() && p.getJerseyNumber() != null) {
                    count++;
                }
            }
            return count;
        }

        @Override
        public boolean existsJerseyInTeam(long teamId, int jerseyNumber, Long excludePlayerId) {
            for (Player p : players.values()) {
                if (p.getTeamId() == teamId
                        && p.getJerseyNumber() != null
                        && p.getJerseyNumber() == jerseyNumber
                        && (excludePlayerId == null || p.getPlayerId() != excludePlayerId)) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public long insert(Player player) {
            long id = playerSeq.getAndIncrement();
            Player copy = copyPlayer(player);
            copy.setPlayerId(id);
            players.put(id, copy);
            return id;
        }

        @Override
        public void update(Player player) {
            Player existing = players.get(player.getPlayerId());
            if (existing != null) {
                existing.setFullName(player.getFullName());
                existing.setBirthDate(player.getBirthDate());
                existing.setPosition(player.getPosition());
                existing.setJerseyNumber(player.getJerseyNumber());
                existing.setPhotoUrl(player.getPhotoUrl());
            }
        }

        @Override
        public void updateJerseyNumber(long playerId, Integer jerseyNumber) {
            Player p = players.get(playerId);
            if (p != null) {
                p.setJerseyNumber(jerseyNumber);
            }
        }

        @Override
        public void swapJerseyNumbers(long teamId, long playerAId, Integer jerseyA, long playerBId, Integer jerseyB) {
            Player a = players.get(playerAId);
            Player b = players.get(playerBId);
            if (a != null && b != null) {
                a.setJerseyNumber(jerseyB);
                b.setJerseyNumber(jerseyA);
            }
        }

        @Override
        public void updateEligible(long playerId, boolean eligible) {
            Player p = players.get(playerId);
            if (p != null) {
                p.setEligible(eligible);
            }
        }

        @Override
        public void delete(long playerId) {
            players.remove(playerId);
        }
    };

    final PlayerDocumentRepository docRepo = new PlayerDocumentRepository() {
        @Override
        public Optional<PlayerDocument> findById(long documentId) {
            PlayerDocument d = documents.get(documentId);
            return d == null ? Optional.empty() : Optional.of(copyDoc(d));
        }

        @Override
        public List<PlayerDocument> findByPlayer(long playerId) {
            List<PlayerDocument> result = new ArrayList<>();
            for (PlayerDocument d : documents.values()) {
                if (d.getPlayerId() == playerId) {
                    result.add(copyDoc(d));
                }
            }
            return result;
        }

        @Override
        public long insert(PlayerDocument document) {
            long id = docSeq.getAndIncrement();
            PlayerDocument copy = copyDoc(document);
            copy.setDocumentId(id);
            documents.put(id, copy);
            return id;
        }

        @Override
        public void verifyAndUpdateEligibility(long documentId, long playerId, String verifyStatus,
                                               long verifiedBy, LocalDateTime verifiedAt, boolean newEligible) {
            PlayerDocument d = documents.get(documentId);
            if (d != null) {
                d.setVerifyStatus(verifyStatus);
                d.setVerifiedBy(verifiedBy);
                d.setVerifiedAt(verifiedAt);
            }
            Player p = players.get(playerId);
            if (p != null) {
                p.setEligible(newEligible);
            }
        }
    };

    final MatchLineupRepository lineupRepo = new MatchLineupRepository() {
        @Override
        public Optional<MatchContext> findMatchContext(long matchId) {
            return Optional.ofNullable(matches.get(matchId));
        }

        @Override
        public List<MatchLineupEntry> findByMatchAndTeam(long matchId, long teamId) {
            List<MatchLineupEntry> list = lineups.getOrDefault(matchId + ":" + teamId, List.of());
            List<MatchLineupEntry> copies = new ArrayList<>(list.size());
            for (MatchLineupEntry e : list) {
                copies.add(copyLineup(e));
            }
            return copies;
        }

        @Override
        public void replaceLineup(long matchId, long teamId, List<MatchLineupEntry> entries) {
            List<MatchLineupEntry> stored = new ArrayList<>(entries.size());
            for (MatchLineupEntry e : entries) {
                MatchLineupEntry c = copyLineup(e);
                c.setLineupId(lineupSeq.getAndIncrement());
                stored.add(c);
            }
            lineups.put(matchId + ":" + teamId, stored);
        }

        @Override
        public void approveLineup(long matchId, long teamId, long approvedBy, LocalDateTime approvedAt) {
            List<MatchLineupEntry> list = lineups.getOrDefault(matchId + ":" + teamId, List.of());
            for (MatchLineupEntry e : list) {
                e.setApprovedBy(approvedBy);
                e.setApprovedAt(approvedAt);
            }
        }
    };

    void addSeason(SeasonRegistrationInfo season) {
        seasons.put(season.getSeasonId(), season);
    }

    void addMatch(MatchContext match) {
        matches.put(match.getMatchId(), match);
    }

    private static Team copyTeam(Team t) {
        return new Team(t.getTeamId(), t.getSeasonId(), t.getGroupId(), t.getGroupCode(), t.getCoachUserId(),
            t.getName(), t.getShortName(), t.getCity(), t.getLogoUrl(), t.getHomeColor(), t.getAwayColor(),
            t.getCoachName(), t.getManagementJson(), t.getStatus(), t.getReviewNote());
    }

    private static Player copyPlayer(Player p) {
        return new Player(p.getPlayerId(), p.getTeamId(), p.getFullName(), p.getBirthDate(),
            p.getPosition(), p.getJerseyNumber(), p.isEligible(), p.getPhotoUrl());
    }

    private static PlayerDocument copyDoc(PlayerDocument d) {
        return new PlayerDocument(d.getDocumentId(), d.getPlayerId(), d.getDocType(),
            d.getPrivateFileKey(), d.getVerifyStatus(), d.getVerifiedBy(), d.getVerifiedAt());
    }

    private static MatchLineupEntry copyLineup(MatchLineupEntry e) {
        return new MatchLineupEntry(e.getLineupId(), e.getMatchId(), e.getTeamId(), e.getPlayerId(),
            e.getPlayerName(), e.getPosition(), e.getJerseyNumber(), e.getSelectionType(),
            e.isCaptain(), e.getMatchStatus(), e.getApprovedBy(), e.getApprovedAt());
    }
}
