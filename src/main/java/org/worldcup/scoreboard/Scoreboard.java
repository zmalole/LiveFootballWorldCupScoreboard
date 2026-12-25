package org.worldcup.scoreboard;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NavigableSet;
import java.util.TreeSet;

/** Keeps the scores of the matches in progress. It can be used from several threads at once. */
public final class Scoreboard {

    /** Highest total score first; if tied, the most recently started first. */
    private static final Comparator<LiveMatch> SUMMARY_ORDER = Comparator.comparingLong(LiveMatch::totalScore)
            .thenComparingLong(LiveMatch::startNumber)
            .reversed();

    /** Holds each match twice, under its home and its away team. */
    private final Map<String, LiveMatch> matchesByTeam = new HashMap<>();

    /** Holds the same matches, always sorted. */
    private final NavigableSet<LiveMatch> sortedMatches = new TreeSet<>(SUMMARY_ORDER);

    private long startedMatches;

    /**
     * Adds a match between the two teams with the score 0 - 0. Outer spaces around the names are removed.
     *
     * @throws IllegalArgumentException if a name is missing or blank, or both name the same team, ignoring case
     * @throws IllegalStateException if either team is already in a match in progress
     */
    public synchronized void startMatch(String homeTeam, String awayTeam) {
        String home = cleanName(homeTeam, "Home");
        String away = cleanName(awayTeam, "Away");
        if (key(home).equals(key(away))) {
            throw new IllegalArgumentException(home + " cannot play against itself");
        }
        requireNotPlaying(home);
        requireNotPlaying(away);
        LiveMatch match = new LiveMatch(new Match(home, away, 0, 0), startedMatches++);
        matchesByTeam.put(key(home), match);
        matchesByTeam.put(key(away), match);
        sortedMatches.add(match);
    }

    private void requireNotPlaying(String team) {
        if (matchesByTeam.containsKey(key(team))) {
            throw new IllegalStateException(team + " is already playing");
        }
    }

    private static String cleanName(String team, String side) {
        if (team == null || team.isBlank()) {
            throw new IllegalArgumentException(side + " team name is missing or blank");
        }
        return team.strip();
    }

    /** Two names with the same key mean the same team. */
    private static String key(String team) {
        return team.toLowerCase(Locale.ROOT);
    }

    /** Returns an unmodifiable snapshot of the matches in progress, in no particular order. */
    public synchronized List<Match> getSummary() {
        return sortedMatches.stream().map(LiveMatch::match).toList();
    }

    /** A match and its place in the order of starts, which is unique. */
    private record LiveMatch(Match match, long startNumber) {

        /** A {@code long}, because scores have no upper limit and an {@code int} sum could overflow. */
        long totalScore() {
            return (long) match.homeScore() + match.awayScore();
        }
    }
}
