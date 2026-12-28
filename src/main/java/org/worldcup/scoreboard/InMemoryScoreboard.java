package org.worldcup.scoreboard;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableSet;
import java.util.Optional;
import java.util.TreeSet;
import org.worldcup.scoreboard.model.LiveMatch;
import org.worldcup.scoreboard.model.Match;
import org.worldcup.scoreboard.model.Side;
import org.worldcup.scoreboard.util.Scores;
import org.worldcup.scoreboard.util.TeamNames;

/** Keeps the matches in memory. One lock protects each operation. */
public final class InMemoryScoreboard implements Scoreboard {

    /** Highest total score first; if tied, the most recently started first. */
    private static final Comparator<LiveMatch> SUMMARY_ORDER = Comparator.comparingLong(LiveMatch::totalScore)
            .thenComparingLong(LiveMatch::startNumber)
            .reversed();

    /** Holds each match twice, under its home and its away team. */
    private final Map<String, LiveMatch> matchesByTeam = new HashMap<>();

    /** Holds the same matches, always sorted. */
    private final NavigableSet<LiveMatch> sortedMatches = new TreeSet<>(SUMMARY_ORDER);

    private long startedMatches;

    @Override
    public synchronized void startMatch(String homeTeam, String awayTeam) {
        String home = TeamNames.cleanName(homeTeam, Side.HOME);
        String away = TeamNames.cleanName(awayTeam, Side.AWAY);
        String homeKey = TeamNames.key(home);
        String awayKey = TeamNames.key(away);
        if (homeKey.equals(awayKey)) {
            throw new IllegalArgumentException(home + " cannot play against itself");
        }
        requireNotPlaying(home, homeKey);
        requireNotPlaying(away, awayKey);
        add(new LiveMatch(homeKey, awayKey, new Match(home, away, 0, 0), startedMatches++));
    }

    @Override
    public synchronized void updateScore(String homeTeam, String awayTeam, int homeScore, int awayScore) {
        String home = TeamNames.cleanName(homeTeam, Side.HOME);
        String away = TeamNames.cleanName(awayTeam, Side.AWAY);
        Scores.requireNotNegative(homeScore, Side.HOME);
        Scores.requireNotNegative(awayScore, Side.AWAY);
        LiveMatch old = findLiveMatch(home, away);
        Match match = new Match(old.match().homeTeam(), old.match().awayTeam(), homeScore, awayScore);
        // The score decides the place in the sorted set, so the match is taken out and added again.
        sortedMatches.remove(old);
        add(new LiveMatch(old.homeKey(), old.awayKey(), match, old.startNumber()));
    }

    @Override
    public synchronized Match finishMatch(String homeTeam, String awayTeam) {
        String home = TeamNames.cleanName(homeTeam, Side.HOME);
        String away = TeamNames.cleanName(awayTeam, Side.AWAY);
        LiveMatch finished = findLiveMatch(home, away);
        matchesByTeam.remove(finished.homeKey());
        matchesByTeam.remove(finished.awayKey());
        sortedMatches.remove(finished);
        return finished.match();
    }

    /** Stores the match under both teams, replacing any earlier version there, and in the sorted set. */
    private void add(LiveMatch match) {
        matchesByTeam.put(match.homeKey(), match);
        matchesByTeam.put(match.awayKey(), match);
        sortedMatches.add(match);
    }

    /** Both teams are checked, because each could be playing on the other side or against another team. */
    private LiveMatch findLiveMatch(String home, String away) {
        String homeKey = TeamNames.key(home);
        LiveMatch match = matchesByTeam.get(homeKey);
        if (match == null
                || !match.homeKey().equals(homeKey)
                || !match.awayKey().equals(TeamNames.key(away))) {
            throw new IllegalStateException(home + " - " + away + " is not in progress");
        }
        return match;
    }

    private void requireNotPlaying(String team, String key) {
        if (matchesByTeam.containsKey(key)) {
            throw new IllegalStateException(team + " is already playing");
        }
    }

    @Override
    public synchronized List<Match> getSummary() {
        return sortedMatches.stream().map(LiveMatch::match).toList();
    }

    @Override
    public synchronized Optional<Match> findMatch(String team) {
        String key = TeamNames.key(TeamNames.cleanName(team));
        return Optional.ofNullable(matchesByTeam.get(key)).map(LiveMatch::match);
    }
}
