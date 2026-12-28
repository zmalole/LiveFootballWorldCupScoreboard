package org.worldcup.scoreboard.steps;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import io.cucumber.datatable.DataTable;
import io.cucumber.java.ParameterType;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.worldcup.scoreboard.ConcurrentCalls;
import org.worldcup.scoreboard.InMemoryScoreboard;
import org.worldcup.scoreboard.Scoreboard;
import org.worldcup.scoreboard.model.Match;

public class ScoreboardSteps {

    private static final Pattern CHARACTER_CODE = Pattern.compile("\\\\u([0-9A-F]{4})");

    private Scoreboard scoreboard;
    private RuntimeException rejection;
    private Match finishedMatch;

    private final List<Match> startedMatches = new ArrayList<>();
    private List<Optional<RuntimeException>> outcomes;

    private List<Scoreboard> scoreboards;
    private final List<List<Optional<RuntimeException>>> outcomesPerScoreboard = new ArrayList<>();

    /**
     * A quoted team name, or the word {@code missing} for no name at all. A backslash, {@code u} and four hex digits
     * stand for the character with that code.
     */
    @ParameterType("\"([^\"]*)\"|missing")
    public String team(String name) {
        if (name == null) {
            return null;
        }
        return CHARACTER_CODE.matcher(name).replaceAll(code -> Character.toString(Integer.parseInt(code.group(1), 16)));
    }

    @Given("an empty scoreboard")
    public void anEmptyScoreboard() {
        scoreboard = new InMemoryScoreboard();
    }

    @Given("a match in progress between home team {string} and away team {string}")
    public void aMatchInProgress(String homeTeam, String awayTeam) {
        scoreboard.startMatch(homeTeam, awayTeam);
    }

    @Given("a match in progress with the score {string} {int} - {int} {string}")
    public void aMatchInProgressWithTheScore(String homeTeam, int homeScore, int awayScore, String awayTeam) {
        scoreboard.startMatch(homeTeam, awayTeam);
        scoreboard.updateScore(homeTeam, awayTeam, homeScore, awayScore);
    }

    @Given("the match between home team {string} and away team {string} is finished")
    public void theMatchIsFinished(String homeTeam, String awayTeam) {
        scoreboard.finishMatch(homeTeam, awayTeam);
    }

    @When("I start a match between home team {team} and away team {team}")
    public void iStartAMatch(String homeTeam, String awayTeam) {
        scoreboard.startMatch(homeTeam, awayTeam);
    }

    @When("I try to start a match between home team {team} and away team {team}")
    public void iTryToStartAMatch(String homeTeam, String awayTeam) {
        try {
            scoreboard.startMatch(homeTeam, awayTeam);
        } catch (RuntimeException e) {
            rejection = e;
        }
    }

    @When("I update the score to {team} {int} - {int} {team}")
    public void iUpdateTheScore(String homeTeam, int homeScore, int awayScore, String awayTeam) {
        scoreboard.updateScore(homeTeam, awayTeam, homeScore, awayScore);
    }

    @When("I try to update the score to {team} {int} - {int} {team}")
    public void iTryToUpdateTheScore(String homeTeam, int homeScore, int awayScore, String awayTeam) {
        try {
            scoreboard.updateScore(homeTeam, awayTeam, homeScore, awayScore);
        } catch (RuntimeException e) {
            rejection = e;
        }
    }

    @When("I finish the match between home team {team} and away team {team}")
    public void iFinishTheMatch(String homeTeam, String awayTeam) {
        finishedMatch = scoreboard.finishMatch(homeTeam, awayTeam);
    }

    @When("I try to finish the match between home team {team} and away team {team}")
    public void iTryToFinishTheMatch(String homeTeam, String awayTeam) {
        try {
            scoreboard.finishMatch(homeTeam, awayTeam);
        } catch (RuntimeException e) {
            rejection = e;
        }
    }

    @Then("the final score is {string} {int} - {int} {string}")
    public void theFinalScoreIs(String homeTeam, int homeScore, int awayScore, String awayTeam) {
        assertEquals(new Match(homeTeam, awayTeam, homeScore, awayScore), finishedMatch);
    }

    @Then("the match/update/finish is rejected as invalid input")
    public void isRejectedAsInvalidInput() {
        assertInstanceOf(IllegalArgumentException.class, rejection);
    }

    @Then("the match/update/finish is rejected as a conflict")
    public void isRejectedAsAConflict() {
        assertInstanceOf(IllegalStateException.class, rejection);
    }

    @Then("the scoreboard shows no matches")
    public void theScoreboardShowsNoMatches() {
        assertEquals(List.of(), scoreboard.getSummary());
    }

    @Then("the scoreboard shows {string} {int} - {int} {string}")
    public void theScoreboardShows(String homeTeam, int homeScore, int awayScore, String awayTeam) {
        assertEquals(List.of(new Match(homeTeam, awayTeam, homeScore, awayScore)), scoreboard.getSummary());
    }

    @Then("the scoreboard shows these matches in any order:")
    public void theScoreboardShowsInAnyOrder(DataTable table) {
        List<Match> expected = table.asMaps().stream()
                .map(row -> new Match(
                        row.get("home team"),
                        row.get("away team"),
                        Integer.parseInt(row.get("home score")),
                        Integer.parseInt(row.get("away score"))))
                .toList();
        assertSameMatches(expected, scoreboard.getSummary());
    }

    @When("{int} threads each start {int} different matches at the same time")
    public void threadsStartDifferentMatches(int threads, int matchesPerThread) throws Exception {
        List<Runnable> calls = new ArrayList<>();
        for (int thread = 0; thread < threads; thread++) {
            List<Match> matches = new ArrayList<>();
            for (int i = 0; i < matchesPerThread; i++) {
                String id = thread + "-" + i;
                matches.add(new Match("Home " + id, "Away " + id, 0, 0));
            }
            startedMatches.addAll(matches);
            calls.add(() -> matches.forEach(match -> scoreboard.startMatch(match.homeTeam(), match.awayTeam())));
        }
        outcomes = ConcurrentCalls.run(calls);
    }

    @Then("every start succeeds")
    public void everyStartSucceeds() {
        assertEquals(List.of(), outcomes.stream().flatMap(Optional::stream).toList());
    }

    @Then("the scoreboard shows all {int} matches at 0 - 0")
    public void theScoreboardShowsAllMatches(int count) {
        assertEquals(count, startedMatches.size());
        assertSameMatches(startedMatches, scoreboard.getSummary());
    }

    @Given("{int} empty scoreboards")
    public void emptyScoreboards(int count) {
        scoreboards = Stream.<Scoreboard>generate(InMemoryScoreboard::new)
                .limit(count)
                .toList();
    }

    @Given("a match in progress on each scoreboard between home team {string} and away team {string}")
    public void aMatchInProgressOnEachScoreboard(String homeTeam, String awayTeam) {
        scoreboards.forEach(board -> board.startMatch(homeTeam, awayTeam));
    }

    @When(
            "{int} threads start a match between home team {string} and away team {string} on each scoreboard at the same time")
    public void threadsStartTheSameMatch(int threads, String homeTeam, String awayTeam) throws Exception {
        for (Scoreboard board : scoreboards) {
            Runnable start = () -> board.startMatch(homeTeam, awayTeam);
            outcomesPerScoreboard.add(ConcurrentCalls.run(Collections.nCopies(threads, start)));
        }
    }

    @When(
            "{int} threads finish the match between home team {string} and away team {string} on each scoreboard at the same time")
    public void threadsFinishTheSameMatch(int threads, String homeTeam, String awayTeam) throws Exception {
        for (Scoreboard board : scoreboards) {
            Runnable finish = () -> board.finishMatch(homeTeam, awayTeam);
            outcomesPerScoreboard.add(ConcurrentCalls.run(Collections.nCopies(threads, finish)));
        }
    }

    @Then("exactly one start/finish succeeds on each scoreboard")
    public void exactlyOneCallSucceeds() {
        for (List<Optional<RuntimeException>> results : outcomesPerScoreboard) {
            assertEquals(1, results.stream().filter(Optional::isEmpty).count(), "Number of successful calls");
        }
    }

    @Then("every other start/finish is rejected as a conflict")
    public void everyOtherCallIsRejectedAsAConflict() {
        outcomesPerScoreboard.stream()
                .flatMap(List::stream)
                .flatMap(Optional::stream)
                .forEach(exception -> assertInstanceOf(IllegalStateException.class, exception));
    }

    @Then("each scoreboard shows {string} {int} - {int} {string}")
    public void eachScoreboardShows(String homeTeam, int homeScore, int awayScore, String awayTeam) {
        List<Match> expected = List.of(new Match(homeTeam, awayTeam, homeScore, awayScore));
        scoreboards.forEach(board -> assertEquals(expected, board.getSummary()));
    }

    @Then("each scoreboard shows no matches")
    public void eachScoreboardShowsNoMatches() {
        scoreboards.forEach(board -> assertEquals(List.of(), board.getSummary()));
    }

    /** Compares sizes too, so that a duplicate match is not missed. */
    private static void assertSameMatches(List<Match> expected, List<Match> actual) {
        assertEquals(expected.size(), actual.size(), () -> "Number of matches in " + actual);
        assertEquals(Set.copyOf(expected), Set.copyOf(actual));
    }
}
