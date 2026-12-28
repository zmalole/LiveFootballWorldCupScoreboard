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
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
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
    void rejectionShowsTheTeamNameWithOtherCharacters() {
        String message = " team name can contain only English letters and spaces: ";
        // The first four are next to the letters in the character table. The last one is a non-breaking space.
        for (String character : List.of("@", "[", "`", "{", "\t", "\u00A0")) {
            String name = "South" + character + "Korea";
            assertRejected(IllegalArgumentException.class, "Home" + message + name, " " + name, "Canada");
            assertRejected(IllegalArgumentException.class, "Away" + message + name, "Mexico", name + " ");
        }
    }

    @Test
    void firstAndLastLettersOfTheAlphabetAreAccepted() {
        scoreboard.startMatch("AZ", "az a");

        assertEquals(List.of(new Match("AZ", "az a", 0, 0)), scoreboard.getSummary());
    }

    @Test
    void outerTabsAndLineBreaksAreRemovedBeforeTheNameIsChecked() {
        scoreboard.startMatch("\t Mexico\n", "\r\nCanada \t");

        assertEquals(List.of(new Match("Mexico", "Canada", 0, 0)), scoreboard.getSummary());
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
                scoreboard.startMatch("Home " + TeamNumbers.inLetters(i), "Away " + TeamNumbers.inLetters(i));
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

    /** The total of the first match does not fit in an {@code int}. */
    @Test
    void veryHighTotalComesFirstInTheSummary() {
        scoreboard.startMatch("Mexico", "Canada");
        scoreboard.updateScore("Mexico", "Canada", Integer.MAX_VALUE, Integer.MAX_VALUE);
        scoreboard.startMatch("Spain", "Brazil");
        scoreboard.updateScore("Spain", "Brazil", 1, 0);

        assertEquals(
                List.of(
                        new Match("Mexico", "Canada", Integer.MAX_VALUE, Integer.MAX_VALUE),
                        new Match("Spain", "Brazil", 1, 0)),
                scoreboard.getSummary());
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
            String home = "Home " + TeamNumbers.inLetters(i);
            String away = "Away " + TeamNumbers.inLetters(i);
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

    @Test
    void finishedMatchIsReturnedWithItsFinalScoreAndRemoved() {
        scoreboard.startMatch(" Mexico ", "Canada");
        scoreboard.updateScore("Mexico", "Canada", 0, 5);

        Match finished = scoreboard.finishMatch("MEXICO", " canada");

        assertEquals(new Match("Mexico", "Canada", 0, 5), finished);
        assertEquals(List.of(), scoreboard.getSummary());
    }

    @Test
    void finishingAfterSeveralUpdatesLeavesNoEntryBehind() {
        scoreboard.startMatch("Mexico", "Canada");
        scoreboard.updateScore("Mexico", "Canada", 1, 0);
        scoreboard.updateScore("Mexico", "Canada", 1, 1);
        scoreboard.updateScore("Mexico", "Canada", 0, 1);

        scoreboard.finishMatch("Mexico", "Canada");

        assertEquals(List.of(), scoreboard.getSummary());
    }

    @Test
    void bothTeamsCanPlayOtherTeamsAfterAFinish() {
        scoreboard.startMatch("Mexico", "Canada");
        scoreboard.finishMatch("Mexico", "Canada");

        scoreboard.startMatch("Spain", "Mexico");
        scoreboard.startMatch("Canada", "Brazil");

        assertEquals(
                Set.of(new Match("Spain", "Mexico", 0, 0), new Match("Canada", "Brazil", 0, 0)),
                Set.copyOf(scoreboard.getSummary()));
    }

    @Test
    void finishingOneOfTwoTiedMatchesKeepsTheOther() {
        scoreboard.startMatch("Mexico", "Canada");
        scoreboard.startMatch("Spain", "Brazil");

        scoreboard.finishMatch("Mexico", "Canada");

        assertEquals(List.of(new Match("Spain", "Brazil", 0, 0)), scoreboard.getSummary());
    }

    @Test
    void finishDoesNotChangeAnEarlierSummary() {
        scoreboard.startMatch("Mexico", "Canada");
        List<Match> summary = scoreboard.getSummary();

        scoreboard.finishMatch("Mexico", "Canada");

        assertEquals(List.of(new Match("Mexico", "Canada", 0, 0)), summary);
    }

    @Test
    void finishRejectionSaysWhatIsWrong() {
        assertFinishRejected(IllegalArgumentException.class, "Home team name is missing or blank", null, "Canada");
        assertFinishRejected(IllegalArgumentException.class, "Away team name is missing or blank", "Mexico", " ");
        assertFinishRejected(IllegalStateException.class, "Mexico - Canada is not in progress", " Mexico", "Canada");
    }

    /** Repeated, because the finish can come before the first update or after the last one. */
    @Test
    void finalScoreIsThatOfTheLastSuccessfulUpdate() throws Exception {
        for (int attempt = 0; attempt < 200; attempt++) {
            Scoreboard board = new InMemoryScoreboard();
            board.startMatch("Mexico", "Canada");
            AtomicInteger lastScore = new AtomicInteger();
            AtomicReference<Match> finished = new AtomicReference<>();
            Runnable update = () -> {
                for (int score = 1; score <= 1000; score++) {
                    board.updateScore("Mexico", "Canada", score, score);
                    lastScore.set(score);
                }
            };
            Runnable finish = () -> finished.set(board.finishMatch("Mexico", "Canada"));

            List<Optional<RuntimeException>> outcomes = ConcurrentCalls.run(List.of(update, finish));

            assertEquals(Optional.empty(), outcomes.getLast());
            assertEquals(new Match("Mexico", "Canada", lastScore.get(), lastScore.get()), finished.get());
            assertEquals(List.of(), board.getSummary());
        }
    }

    @Test
    void foundMatchDoesNotChangeAfterAnUpdateOrAFinish() {
        scoreboard.startMatch("Mexico", "Canada");
        Optional<Match> found = scoreboard.findMatch("Canada");

        scoreboard.updateScore("Mexico", "Canada", 0, 5);
        scoreboard.finishMatch("Mexico", "Canada");

        assertEquals(Optional.of(new Match("Mexico", "Canada", 0, 0)), found);
    }

    @Test
    void findRejectionSaysWhatIsWrong() {
        assertFindRejected("Team name is missing or blank", null);
        assertFindRejected("Team name is missing or blank", " ");
        assertFindRejected("Team name can contain only English letters and spaces: Türkiye", " Türkiye ");
    }

    /** The teams are looked up in turn, because the match is stored under each of them. */
    @Test
    void bothTeamsAlwaysFindTheLatestScore() throws Exception {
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
                for (String team : List.of("Mexico", "Canada")) {
                    Match match = scoreboard.findMatch(team).orElseThrow();
                    assertEquals(match.homeScore(), match.awayScore(), "Both scores come from the same update");
                    assertTrue(match.homeScore() >= score, "The score went back");
                    score = match.homeScore();
                }
            }
        };

        List<Optional<RuntimeException>> outcomes = ConcurrentCalls.run(List.of(update, read, read));

        assertEquals(List.of(Optional.empty(), Optional.empty(), Optional.empty()), outcomes);
    }

    private void assertFindRejected(String message, String team) {
        IllegalArgumentException rejection =
                assertThrows(IllegalArgumentException.class, () -> scoreboard.findMatch(team));
        assertEquals(message, rejection.getMessage());
    }

    private void assertRejected(
            Class<? extends RuntimeException> type, String message, String homeTeam, String awayTeam) {
        RuntimeException rejection = assertThrows(type, () -> scoreboard.startMatch(homeTeam, awayTeam));
        assertEquals(message, rejection.getMessage());
    }

    private void assertFinishRejected(
            Class<? extends RuntimeException> type, String message, String homeTeam, String awayTeam) {
        RuntimeException rejection = assertThrows(type, () -> scoreboard.finishMatch(homeTeam, awayTeam));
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
