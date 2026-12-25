# Describe the benchmark in docs/prd/performance-test.md

## Context

`ScoreboardBenchmark` exists and has been run once on the current data model, but only the README describes it, briefly. You will run it again when the assignment is complete. The new document explains what is measured and how, and keeps today's times as a baseline, so the final run can be compared even after the README table is replaced.

## Change

Create one file, `docs/prd/performance-test.md`. No code, `pom.xml` or README changes. The benchmark is not run now: the baseline is copied from `README.md`, whose times were measured on the current `Scoreboard` code (commit `d78d287`).

Proposed content:

````markdown
# Performance test

Status: baseline measured with only "Start a new match" built; final run pending

## Goal

Thousands of matches can be live at once, so the scoreboard must stay fast as it grows. The benchmark shows how the time of each operation changes from 100 to 1,000,000 live matches. It has no pass/fail limits, because they would fail randomly on slow machines.

## What is measured

[ScoreboardBenchmark](../../src/test/java/org/worldcup/scoreboard/ScoreboardBenchmark.java) uses JMH, the OpenJDK benchmark tool.

| Benchmark | What it does | How to read the result |
|---|---|---|
| `startAllMatches` | Fills an empty scoreboard with all the matches | Divide by the number of matches to get the average time of one start |
| `getSummary` | Reads the summary of a scoreboard that is already full | Time of one call |

Each runs with 100, 1,000, 10,000, 100,000 and 1,000,000 live matches.

| Setting | Value |
|---|---|
| Result | Average time, in microseconds (µs) |
| Warm-up | 3 iterations of 1 second |
| Measurement | 5 iterations of 1 second |
| JVM runs (forks) | 2 for each benchmark and size |
| Heap | 4 GB, fixed |

## How to run

Use JDK 25, close other heavy programs and connect the laptop to power:

```shell
mvn test-compile exec:exec
```

The run takes about three minutes. It is not part of `mvn verify`.

## Baseline

Measured on 2026-12-25 on an Apple M1 Pro with JDK 25, using the code in commit `d78d287`:

| Live matches | Start one match | Get a summary |
|---:|---:|---:|
| 100 | 0.16 µs | 0.0005 ms |
| 1,000 | 0.20 µs | 0.005 ms |
| 10,000 | 0.27 µs | 0.055 ms |
| 100,000 | 0.37 µs | 0.79 ms |
| 1,000,000 | 0.44 µs | 76 ms |

- Starting a match stays below half a microsecond at every size.
- The summary takes less than 1 ms up to 100,000 matches. At 1,000,000 it is about 100 times slower than at 100,000, for 10 times the matches. The cause is not known.
- The error margins of this run were not recorded.

## Limits

- **Scores:** every match is 0 - 0, because scores cannot be updated yet. Sorting by different totals is not measured.
- **Threads:** one thread makes all calls, so waiting for the lock is not measured. Other operations wait while a summary is copied.
- **Missing operations:** updating a score, finishing a match and finding a team's match have no benchmark, because they are not built yet.

## Final run

When all operations are built:

- [ ] Add benchmarks for updating a score, finishing a match and finding a team's match
- [ ] Keep `startAllMatches` and `getSummary` unchanged, so that they stay comparable with the baseline. Measure a summary with different scores in a separate benchmark
- [ ] Run on the same machine, JDK and heap size as the baseline
- [ ] Record the date, commit, times and error margins below
- [ ] Explain differences larger than the error margins
- [ ] Update the "Performance" section in `README.md`

| Live matches | Start one match | Get a summary | Update a score | Finish a match | Find a team's match |
|---:|---:|---:|---:|---:|---:|
| 100 | | | | | |
| 1,000 | | | | | |
| 10,000 | | | | | |
| 100,000 | | | | | |
| 1,000,000 | | | | | |
````

The "Final run" checklist includes benchmarks for the three operations that do not exist yet. An earlier plan already said that each gets its own benchmark when it is built.

## Verification

- Compare the settings with the annotations in `ScoreboardBenchmark.java`, and the baseline with the table in `README.md`.
- Check that the relative link to `ScoreboardBenchmark.java` resolves from `docs/prd/`.
- No Maven run is needed, because neither `src` nor `pom.xml` changes. Nothing is committed.
