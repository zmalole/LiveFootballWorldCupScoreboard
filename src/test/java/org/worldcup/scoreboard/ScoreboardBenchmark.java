package org.worldcup.scoreboard;

import java.util.List;
import java.util.concurrent.TimeUnit;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;
import org.worldcup.scoreboard.model.Match;

/** Measures the scoreboard with up to a million live matches. Run it with {@code mvn test-compile exec:exec}. */
@State(Scope.Benchmark)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@Warmup(iterations = 3, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(
        value = 2,
        jvmArgs = {"-Xms4g", "-Xmx4g", "-XX:+UseG1GC"})
public class ScoreboardBenchmark {

    @Param({"100", "1000", "10000", "100000", "1000000"})
    public int liveMatches;

    private String[] homeTeams;
    private String[] awayTeams;
    private Scoreboard scoreboard;

    @Setup
    public void prepare() {
        homeTeams = new String[liveMatches];
        awayTeams = new String[liveMatches];
        for (int i = 0; i < liveMatches; i++) {
            homeTeams[i] = "Home " + TeamNumbers.inLetters(i);
            awayTeams[i] = "Away " + TeamNumbers.inLetters(i);
        }
        scoreboard = startAllMatches();
    }

    /** Fills an empty scoreboard. Divide the result by the number of matches to get the cost of one start. */
    @Benchmark
    public Scoreboard startAllMatches() {
        Scoreboard filled = new InMemoryScoreboard();
        for (int i = 0; i < liveMatches; i++) {
            filled.startMatch(homeTeams[i], awayTeams[i]);
        }
        return filled;
    }

    @Benchmark
    public List<Match> getSummary() {
        return scoreboard.getSummary();
    }
}
