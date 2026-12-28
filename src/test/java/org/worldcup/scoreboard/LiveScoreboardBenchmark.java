package org.worldcup.scoreboard;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.concurrent.TimeUnit;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Level;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;
import org.worldcup.scoreboard.model.Match;

/**
 * Measures calls to a scoreboard that already has up to a million live matches. {@link ScoreboardBenchmark} is
 * separate, so that its results stay comparable with earlier runs.
 */
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@Warmup(iterations = 3, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(
        value = 2,
        jvmArgs = {"-Xms4g", "-Xmx4g", "-XX:+UseG1GC"})
public class LiveScoreboardBenchmark {

    private static final int SEED = 2026;

    /** Matches at 0 - 0, and the same teams in a shuffled order for the measured calls. */
    @State(Scope.Benchmark)
    public static class LiveMatches {

        @Param({"100", "1000", "10000", "100000", "1000000"})
        public int liveMatches;

        String[] shuffledHomeTeams;
        String[] shuffledAwayTeams;
        Scoreboard scoreboard;
        int next;

        private String[] homeTeams;
        private String[] awayTeams;

        /** The only setup method for the whole run, because JMH does not call those of a superclass first. */
        @Setup
        public final void prepare() {
            startMatches();
            afterStart();
        }

        /** Extra steps for a scoreboard that already has all its matches. */
        void afterStart() {}

        private void startMatches() {
            List<Integer> numbers = new ArrayList<>();
            for (int i = 0; i < liveMatches; i++) {
                numbers.add(i);
            }
            homeTeams = teams("Home ", numbers);
            awayTeams = teams("Away ", numbers);
            Collections.shuffle(numbers, new Random(SEED));
            shuffledHomeTeams = teams("Home ", numbers);
            shuffledAwayTeams = teams("Away ", numbers);
            fillScoreboard();
        }

        void fillScoreboard() {
            scoreboard = new InMemoryScoreboard();
            for (int i = 0; i < liveMatches; i++) {
                scoreboard.startMatch(homeTeams[i], awayTeams[i]);
            }
        }

        private static String[] teams(String side, List<Integer> numbers) {
            return numbers.stream()
                    .map(number -> side + TeamNumbers.inLetters(number))
                    .toArray(String[]::new);
        }
    }

    /** Refills the scoreboard before each measured call. JMH does not count this time. */
    public static class RefilledMatches extends LiveMatches {

        @Setup(Level.Invocation)
        public void refill() {
            fillScoreboard();
        }
    }

    /** Matches with random scores from 0 to 5 for each team. */
    public static class MatchesWithScores extends LiveMatches {

        private int[] homeScores;
        private int[] awayScores;

        @Override
        void afterStart() {
            Random random = new Random(SEED);
            homeScores = random.ints(liveMatches, 0, 6).toArray();
            awayScores = random.ints(liveMatches, 0, 6).toArray();
            for (int i = 0; i < liveMatches; i++) {
                updateNext();
            }
        }

        /** Each home score differs from the previous one, so the match always moves in the summary. */
        void updateNext() {
            int i = next;
            homeScores[i] = homeScores[i] == 5 ? 0 : homeScores[i] + 1;
            scoreboard.updateScore(shuffledHomeTeams[i], shuffledAwayTeams[i], homeScores[i], awayScores[i]);
            next = i + 1 == liveMatches ? 0 : i + 1;
        }
    }

    public static class CollectedMatches extends LiveMatches {

        @Override
        void afterStart() {
            forceYoungCollections();
        }
    }

    public static class CollectedMatchesWithScores extends MatchesWithScores {

        @Override
        void afterStart() {
            super.afterStart();
            forceYoungCollections();
        }
    }

    /** Written to, so that the JVM cannot skip creating the garbage. */
    public static volatile Object garbage;

    /**
     * Creates about 8 GB of garbage, twice the heap. The young collections move the matches closer together in memory,
     * as in an application that has been running for a while. {@code System.gc()} does not have this effect.
     */
    private static void forceYoungCollections() {
        for (int i = 0; i < 8_000_000; i++) {
            garbage = new byte[1_000];
        }
    }

    @Benchmark
    public void updateScore(MatchesWithScores matches) {
        matches.updateNext();
    }

    /** Empties a full scoreboard. Divide the result by the number of matches to get the cost of one finish. */
    @Benchmark
    public Match finishAllMatches(RefilledMatches matches) {
        Match last = null;
        for (int i = 0; i < matches.liveMatches; i++) {
            last = matches.scoreboard.finishMatch(matches.shuffledHomeTeams[i], matches.shuffledAwayTeams[i]);
        }
        return last;
    }

    /** Looks for home teams in one round and away teams in the next. */
    @Benchmark
    public Optional<Match> findMatch(LiveMatches matches) {
        int i = matches.next;
        matches.next = i + 1 == 2 * matches.liveMatches ? 0 : i + 1;
        return matches.scoreboard.findMatch(
                i < matches.liveMatches
                        ? matches.shuffledHomeTeams[i]
                        : matches.shuffledAwayTeams[i - matches.liveMatches]);
    }

    @Benchmark
    public List<Match> getSummaryAfterYoungCollections(CollectedMatches matches) {
        return matches.scoreboard.getSummary();
    }

    @Benchmark
    public List<Match> getSummaryWithScores(CollectedMatchesWithScores matches) {
        return matches.scoreboard.getSummary();
    }
}
