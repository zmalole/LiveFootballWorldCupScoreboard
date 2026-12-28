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
| Garbage collector | G1, the JVM's default on this machine; not set explicitly |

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
- The summary takes less than 1 ms up to 100,000 matches. At 1,000,000 it is about 100 times slower than at 100,000, for 10 times the matches. The garbage collector causes most of this jump, not the scoreboard's algorithm: see [below](#why-the-summary-jumps-at-1000000-matches).
- The error margins of this run were not recorded.

## After the team name fix

Measured on 2026-12-25 on the same machine, after team names began to match regardless of how accented letters are stored:

| Live matches | Start one match | Get a summary |
|---:|---:|---:|
| 100 | 0.24 ± 0.02 µs | 0.0005 ms |
| 1,000 | 0.27 ± 0.01 µs | 0.007 ms |
| 10,000 | 0.32 ± 0.01 µs | 0.078 ms |
| 100,000 | 0.53 ± 0.07 µs | 0.81 ± 0.11 ms |
| 1,000,000 | 0.59 ± 0.05 µs | 39 ± 0.3 ms |

- Starting a match takes about 20 to 50% longer than in the baseline, because preparing a name for comparison does more work.
- The code of the summary did not change, but its times did. At 1,000,000 matches, a run shortly before this one gave 57 ms. The cause was not investigated; the memory state described below is a likely one.

## After simplifying team names

Measured on 2026-12-28 on the same machine, after team names were assumed to contain only English letters. The previous code was measured again just before, for a fair comparison:

| Live matches | Start one match, before | Start one match, after | Get a summary, after |
|---:|---:|---:|---:|
| 100 | 0.23 ± 0.001 µs | 0.11 ± 0.01 µs | 0.0005 ms |
| 1,000 | 0.28 ± 0.03 µs | 0.15 ± 0.01 µs | 0.007 ms |
| 10,000 | 0.32 ± 0.005 µs | 0.19 ± 0.004 µs | 0.074 ± 0.016 ms |
| 100,000 | 0.53 ± 0.07 µs | 0.31 ± 0.02 µs | 1.0 ± 0.15 ms |
| 1,000,000 | 0.59 ± 0.04 µs | 0.35 ± 0.05 µs | 21 ± 13 ms |

- Starting a match takes about 40 to 50% less time, because preparing a name for comparison does less work.
- The code of the summary did not change. Its time at 1,000,000 matches varied widely in both runs (54 ± 22 ms before), so the difference is not a reliable improvement.

## After checking the characters in team names

Measured on 2026-12-28 on the same machine, after names with anything but English letters and spaces began to be rejected. The previous code was measured again just before:

| Live matches | Start one match, before | Start one match, after | Get a summary, after |
|---:|---:|---:|---:|
| 100 | 0.106 ± 0.002 µs | 0.117 ± 0.001 µs | 0.0005 ms |
| 1,000 | 0.149 ± 0.005 µs | 0.158 ± 0.003 µs | 0.006 ms |
| 10,000 | 0.184 ± 0.004 µs | 0.204 ± 0.003 µs | 0.081 ± 0.005 ms |
| 100,000 | 0.327 ± 0.054 µs | 0.329 ± 0.027 µs | 1.0 ± 0.15 ms |
| 1,000,000 | 0.339 ± 0.036 µs | 0.362 ± 0.027 µs | 24 ± 26 ms |

- Up to 10,000 matches, starting a match takes about 6 to 11% longer (0.01 to 0.02 µs), because every character is checked. At larger sizes the difference is within the error margins.
- The benchmark now numbers its teams with letters instead of digits, such as "Home BC" instead of "Home 12". The names have the same length as before, and both columns use them.
- The code of the summary did not change.

## Why the summary jumps at 1,000,000 matches

Investigated on 2026-12-25 on the same machine and code. The two sizes were measured in different memory states:

- **Reading the summary walks a tree.** `InMemoryScoreboard` keeps the matches sorted in a `TreeSet`. The walk goes from node to node, so it is faster when neighbouring nodes are close together in memory.
- **New nodes are far apart.** Starting a match also creates temporary objects, which leave gaps between the nodes.
- **G1 closes the gaps.** A young collection copies the objects that are still in use closer together. The typical distance between neighbouring nodes falls to about a quarter.
- **Only the smaller size benefits.** At 100,000 matches, the benchmark triggers these collections during warm-up, and the time falls from about 6.4 ms to 0.8 ms. At 1,000,000 the only collection runs very early, and none runs during measurement.

In the same memory state, the time grows much closer to the number of matches:

| G1, state before measuring | 100,000 | 1,000,000 | Ratio |
|---|---:|---:|---:|
| No collection after filling | 6.4 ms | 75 ms | 12× |
| After young collections | 0.76 ms | 15 ms | 20× |
| Original benchmark (mixed states) | 0.77 ms | 75 ms | 97× |

### Other garbage collectors

The unchanged `getSummary` benchmark, with only the collector replaced:

| Collector | 100,000 | 1,000,000 | Ratio | Collections during the run |
|---|---:|---:|---:|---|
| G1 | 0.77 ± 0.11 ms | 75 ± 3.4 ms | 97× | 100,000: three per JVM run; 1,000,000: one, very early |
| Epsilon | 6.7 ± 0.03 ms | 76 ± 0.9 ms | 11× | None |
| Shenandoah | 6.7 ± 0.05 ms | 82 ± 0.3 ms | 12× | None that affected the times |
| Shenandoah, generational | 6.7 ± 0.07 ms | 83 ± 0.4 ms | 12× | None that affected the times |
| ZGC | 2.4 ± 3.1 ms | 24 ± 1.8 ms | About 10× | Several |

- **Epsilon** never collects, so its 11× confirms the explanation. It never frees memory, so it is not an option for a real application.
- **Shenandoah** gains less from a collection than G1: after a forced one, 1,000,000 matches still take about 67 ms.
- **ZGC** is the fastest here at 1,000,000. Its average at 100,000 is unreliable, because the time was still falling during the measurement and ended at 1.2 to 1.6 ms.

### What this means

- `InMemoryScoreboard` does not need to change. With thousands of matches the summary takes far less than 1 ms, and even the slowest collector takes about 7 ms at 100,000.
- 75 ms is realistic for a scoreboard that has just been filled. With G1, it should approach 15 ms once young collections have run.
- The application that uses the library chooses the collector, not the library.

### Not proven

- **CPU cache:** without a collection, the time per match also rises between 30,000 and 100,000 matches. This fits the data outgrowing the 12 MB L2 cache, but cache misses were not measured.
- **ZGC:** walking the tree alone took 67 to 75 ms, but the whole summary took 24 ms. Perhaps the repeated summaries make ZGC move the nodes into reading order. This was not tested.

The extra measurements used temporary benchmarks that are not in the repository.

## Limits

- **Scores:** every match is 0 - 0. Sorting by different totals is not measured.
- **Threads:** one thread makes all calls, so waiting for the lock is not measured. Other operations wait while a summary is copied.
- **Missing operations:** updating a score, finishing a match and finding a team's match have no benchmark yet. They are added in the [final run](#final-run).

## Final run

When all operations are built:

- [ ] Add benchmarks for updating a score, finishing a match and finding a team's match
- [ ] Keep `startAllMatches` and `getSummary` unchanged, so that they stay comparable with the baseline. Measure a summary with different scores in a separate benchmark
- [ ] Set G1 explicitly (`-XX:+UseG1GC`) in the benchmark's JVM arguments. This matches the baseline
- [ ] Add a separate summary benchmark that forces young collections after filling. Otherwise a small change in memory use could trigger a collection and make the 1,000,000 result about 5 times faster, with no real improvement. `System.gc()` is not enough: it runs a full collection, after which the summary still takes about 53 ms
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
