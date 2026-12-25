# Benchmarks for 100 to 1,000,000 live matches

## Context

The scoreboard must support thousands of live matches. So far its speed was measured only with a throwaway program at 1,000 and 10,000 matches. You asked for benchmark tests in the project at 100, 1,000, 10,000, 100,000 and 1,000,000 live matches. The previous plan (matches stored by team) is complete, so this one replaces it.

## Approach

Use **JMH**, the OpenJDK benchmark tool. It handles warm-up, separate JVMs and unused results, which hand-written timing in JUnit easily gets wrong.

- **Run by hand, not in `mvn verify`:** the run takes minutes, and the hook that runs `mvn verify` when I finish has a 240-second limit.
- **No pass/fail time limits:** they would fail randomly on slow machines. The benchmarks report times only.
- **Only existing operations:** starting matches and reading the summary. Update, finish and find get their own benchmark when they are built.

## Changes

No change to `src/main`, so no new scenario is needed.

**`src/test/java/org/worldcup/scoreboard/ScoreboardBenchmark.java`** (new; Surefire does not run it, because its name does not end in `Test`):

```java
@State(Scope.Benchmark)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@Warmup(iterations = 3, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(value = 2, jvmArgs = {"-Xms4g", "-Xmx4g"})
public class ScoreboardBenchmark {

    @Param({"100", "1000", "10000", "100000", "1000000"})
    public int liveMatches;

    private String[] homeTeams;
    private String[] awayTeams;
    private Scoreboard scoreboard;

    @Setup
    public void prepare() { /* create the names, fill scoreboard using startAllMatches() */ }

    /** Fills an empty scoreboard. Divide by the number of matches for the cost of one start. */
    @Benchmark
    public Scoreboard startAllMatches() { ... }

    @Benchmark
    public List<Match> getSummary() { return scoreboard.getSummary(); }
}
```

`startAllMatches` measures the whole fill because a match cannot be finished yet: starting single matches would keep growing the scoreboard during the measurement. The result is therefore the average cost while growing to that size.

**`pom.xml`**

- Add `jmh-core` with test scope, so users of the library do not get it. Use the latest stable version, checked at implementation.
- Register `jmh-generator-annprocess` as the annotation processor for test compilation. Recent JDKs no longer run processors found only on the classpath.
- Configure `exec-maven-plugin` to start `org.openjdk.jmh.Main` in its own JVM with the test classpath. It is not bound to any build phase.

**`README.md`**

- Add a short "Performance" section: the command, a table of measured times for all five sizes, and the machine and JDK used. It says that the summary is not sorted yet, so its times will rise.

```shell
mvn test-compile exec:exec
```

## Verification

1. `mvn -B clean verify` on JDK 25 passes with the same 31 tests and the format check, and runs no benchmark.
2. Run the full benchmark with the command above. All ten combinations (two operations, five sizes) must finish without errors, including 1,000,000 matches in the 4 GB heap.
3. Compare 1,000 and 10,000 with the earlier results: about 0.16 µs per start, and 0.04 ms and 0.5 ms per summary. Explain any large difference.
4. Report all measured times, including any size where the time per match rises noticeably.

If a size reveals a performance problem, I report it and do not change `Scoreboard`. Nothing is committed.
