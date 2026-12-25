package org.worldcup.scoreboard.model;

/**
 * A match, the keys of its teams, and its place in the order of starts, which is unique. Internal: not part of the
 * library's API.
 */
public record LiveMatch(String homeKey, String awayKey, Match match, long startNumber) {

    /** A {@code long}, because scores have no upper limit and an {@code int} sum could overflow. */
    public long totalScore() {
        return (long) match.homeScore() + match.awayScore();
    }
}
