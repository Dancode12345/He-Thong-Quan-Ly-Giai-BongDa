package vn.goalazo.model.results;
/** Pending or official result; a draw has no winner. */
public record MatchResult(int home, int away, String type, Integer penaltyHome,
                          Integer penaltyAway, Long winner, String reason) {}
