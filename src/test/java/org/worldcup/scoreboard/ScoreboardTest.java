package org.worldcup.scoreboard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.worldcup.scoreboard.model.Match;

class ScoreboardTest {

    private final Scoreboard scoreboard = new InMemoryScoreboard();

    @Test
    void newScoreboardHasNoMatches() {
        assertEquals(List.of(), scoreboard.getSummary());
    }

    @Test
    void startedMatchHasScoreZeroZero() {
        scoreboard.startMatch("Mexico", "Canada");

        assertEquals(List.of(new Match("Mexico", "Canada", 0, 0)), scoreboard.getSummary());
    }

    @Test
    void summaryDoesNotExposeInternalState() {
        List<Match> summary = scoreboard.getSummary();

        scoreboard.startMatch("Mexico", "Canada");

        assertEquals(List.of(), summary);
        Match other = new Match("Spain", "Brazil", 0, 0);
        assertThrows(UnsupportedOperationException.class, () -> summary.add(other));
    }

    @Test
    void teamNameKeepsItsCaseAndInnerSpaces() {
        scoreboard.startMatch(" South  Korea ", "uSA");

        assertEquals(List.of(new Match("South  Korea", "uSA", 0, 0)), scoreboard.getSummary());
    }

    @Test
    void rejectionSaysWhichTeamNameIsMissing() {
        assertRejected(IllegalArgumentException.class, "Home team name is missing or blank", " ", "Canada");
        assertRejected(IllegalArgumentException.class, "Away team name is missing or blank", "Mexico", null);
    }

    @Test
    void rejectionNamesTheTeamPlayingItself() {
        assertRejected(IllegalArgumentException.class, "Mexico cannot play against itself", " Mexico ", "MEXICO");
    }

    @Test
    void rejectionNamesTheTeamAlreadyPlaying() {
        scoreboard.startMatch("Mexico", "Canada");

        assertRejected(IllegalStateException.class, "Canada is already playing", "Spain", "Canada");
    }

    @Test
    void invalidInputIsReportedBeforeAConflict() {
        scoreboard.startMatch("Mexico", "Canada");

        assertRejected(IllegalArgumentException.class, "Away team name is missing or blank", "Mexico", "");
        assertRejected(IllegalArgumentException.class, "Mexico cannot play against itself", "Mexico", "Mexico");
    }

    @Test
    void summaryCanBeReadWhileMatchesStart() throws Exception {
        int matches = 1000;
        Runnable start = () -> {
            for (int i = 0; i < matches; i++) {
                scoreboard.startMatch("Home " + i, "Away " + i);
            }
        };
        Runnable read = () -> {
            int size = 0;
            while (size < matches && !Thread.currentThread().isInterrupted()) {
                int newSize = scoreboard.getSummary().size();
                assertTrue(newSize >= size, "A started match disappeared");
                size = newSize;
            }
        };

        List<Optional<RuntimeException>> outcomes = ConcurrentCalls.run(List.of(start, read, read));

        assertEquals(List.of(Optional.empty(), Optional.empty(), Optional.empty()), outcomes);
    }

    @Test
    void repeatedUpdatesKeepOneEntryForTheMatch() {
        scoreboard.startMatch("Mexico", "Canada");

        scoreboard.updateScore("Mexico", "Canada", 1, 0);
        scoreboard.updateScore("Mexico", "Canada", 1, 1);
        scoreboard.updateScore("Mexico", "Canada", 1, 1);
        scoreboard.updateScore("Mexico", "Canada", 0, 1);

        assertEquals(List.of(new Match("Mexico", "Canada", 0, 1)), scoreboard.getSummary());
    }

    @Test
    void bothTeamsAreStillPlayingAfterAnUpdate() {
        scoreboard.startMatch("Mexico", "Canada");
        scoreboard.updateScore("Mexico", "Canada", 1, 0);

        assertRejected(IllegalStateException.class, "Mexico is already playing", "Mexico", "Spain");
        assertRejected(IllegalStateException.class, "Canada is already playing", "Spain", "Canada");
    }

    @Test
    void scoresHaveNoUpperLimit() {
        scoreboard.startMatch("Mexico", "Canada");

        scoreboard.updateScore("Mexico", "Canada", Integer.MAX_VALUE, Integer.MAX_VALUE);

        assertEquals(
                List.of(new Match("Mexico", "Canada", Integer.MAX_VALUE, Integer.MAX_VALUE)), scoreboard.getSummary());
    }

    @Test
    void updateDoesNotChangeAnEarlierSummary() {
        scoreboard.startMatch("Mexico", "Canada");
        List<Match> summary = scoreboard.getSummary();

        scoreboard.updateScore("Mexico", "Canada", 0, 5);

        assertEquals(List.of(new Match("Mexico", "Canada", 0, 0)), summary);
    }

    @Test
    void updateRejectionSaysWhatIsWrong() {
        assertUpdateRejected(
                IllegalArgumentException.class, "Home team name is missing or blank", null, "Canada", 0, 0);
        assertUpdateRejected(IllegalArgumentException.class, "Away team name is missing or blank", "Mexico", " ", 0, 0);
        assertUpdateRejected(
                IllegalStateException.class, "Mexico - Canada is not in progress", " Mexico", "Canada", 0, 0);
    }

    @Test
    void negativeScoreIsReportedBeforeAMatchThatIsNotInProgress() {
        assertUpdateRejected(IllegalArgumentException.class, "Home score is negative: -1", "Mexico", "Canada", -1, 0);
        assertUpdateRejected(IllegalArgumentException.class, "Away score is negative: -2", "Mexico", "Canada", 0, -2);
    }

    @Test
    void summaryNeverShowsAPartlyUpdatedMatch() throws Exception {
        int updates = 10_000;
        scoreboard.startMatch("Mexico", "Canada");
        Runnable update = () -> {
            for (int score = 1; score <= updates; score++) {
                scoreboard.updateScore("Mexico", "Canada", score, score);
            }
        };
        Runnable read = () -> {
            int score = 0;
            while (score < updates && !Thread.currentThread().isInterrupted()) {
                List<Match> summary = scoreboard.getSummary();
                assertEquals(1, summary.size(), "Number of matches");
                Match match = summary.getFirst();
                assertEquals(match.homeScore(), match.awayScore(), "Both scores come from the same update");
                assertTrue(match.homeScore() >= score, "The score went back");
                score = match.homeScore();
            }
        };

        List<Optional<RuntimeException>> outcomes = ConcurrentCalls.run(List.of(update, read, read));

        assertEquals(List.of(Optional.empty(), Optional.empty(), Optional.empty()), outcomes);
    }

    @Test
    void updatesOfDifferentMatchesAtTheSameTimeAllTakeEffect() throws Exception {
        int matches = 8;
        int updates = 1000;
        List<Runnable> calls = new ArrayList<>();
        Set<Match> expected = new HashSet<>();
        for (int i = 0; i < matches; i++) {
            String home = "Home " + i;
            String away = "Away " + i;
            scoreboard.startMatch(home, away);
            expected.add(new Match(home, away, updates, i));
            int awayScore = i;
            calls.add(() -> {
                for (int score = 1; score <= updates; score++) {
                    scoreboard.updateScore(home, away, score, awayScore);
                }
            });
        }

        List<Optional<RuntimeException>> outcomes = ConcurrentCalls.run(calls);

        assertEquals(Collections.nCopies(matches, Optional.empty()), outcomes);
        List<Match> summary = scoreboard.getSummary();
        assertEquals(matches, summary.size());
        assertEquals(expected, Set.copyOf(summary));
    }

    private void assertRejected(
            Class<? extends RuntimeException> type, String message, String homeTeam, String awayTeam) {
        RuntimeException rejection = assertThrows(type, () -> scoreboard.startMatch(homeTeam, awayTeam));
        assertEquals(message, rejection.getMessage());
    }

    private void assertUpdateRejected(
            Class<? extends RuntimeException> type,
            String message,
            String homeTeam,
            String awayTeam,
            int homeScore,
            int awayScore) {
        RuntimeException rejection =
                assertThrows(type, () -> scoreboard.updateScore(homeTeam, awayTeam, homeScore, awayScore));
        assertEquals(message, rejection.getMessage());
    }
}
