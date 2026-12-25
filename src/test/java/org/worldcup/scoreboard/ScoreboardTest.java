package org.worldcup.scoreboard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ScoreboardTest {

    private final Scoreboard scoreboard = new Scoreboard();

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

    private void assertRejected(
            Class<? extends RuntimeException> type, String message, String homeTeam, String awayTeam) {
        RuntimeException rejection = assertThrows(type, () -> scoreboard.startMatch(homeTeam, awayTeam));
        assertEquals(message, rejection.getMessage());
    }
}
