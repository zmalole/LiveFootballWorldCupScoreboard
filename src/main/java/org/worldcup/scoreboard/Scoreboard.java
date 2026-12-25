package org.worldcup.scoreboard;

import java.text.Normalizer;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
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
        String homeKey = key(home);
        String awayKey = key(away);
        if (homeKey.equals(awayKey)) {
            throw new IllegalArgumentException(home + " cannot play against itself");
        }
        requireNotPlaying(home, homeKey);
        requireNotPlaying(away, awayKey);
        LiveMatch match = new LiveMatch(new Match(home, away, 0, 0), startedMatches++);
        matchesByTeam.put(homeKey, match);
        matchesByTeam.put(awayKey, match);
        sortedMatches.add(match);
    }

    private void requireNotPlaying(String team, String key) {
        if (matchesByTeam.containsKey(key)) {
            throw new IllegalStateException(team + " is already playing");
        }
    }

    private static String cleanName(String team, String side) {
        if (team == null || team.chars().allMatch(Scoreboard::isSpace)) {
            throw new IllegalArgumentException(side + " team name is missing or blank");
        }
        int start = 0;
        int end = team.length();
        while (isSpace(team.charAt(start))) {
            start++;
        }
        while (isSpace(team.charAt(end - 1))) {
            end--;
        }
        return team.substring(start, end);
    }

    /** Includes non-breaking spaces, which {@link Character#isWhitespace} leaves out. */
    private static boolean isSpace(int character) {
        return Character.isWhitespace(character) || Character.isSpaceChar(character);
    }

    /**
     * Two names with the same key mean the same team. An accented letter can be stored as one character or as a letter
     * and a combining accent, so these forms are unified first. Case is then ignored for each character, as in
     * {@link String#equalsIgnoreCase}, because {@link String#toLowerCase} turns "İ" into two characters.
     */
    private static String key(String team) {
        return Normalizer.normalize(team, Normalizer.Form.NFC)
                .codePoints()
                .map(character -> Character.toLowerCase(Character.toUpperCase(character)))
                .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append)
                .toString();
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
