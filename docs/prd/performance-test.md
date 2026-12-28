# Performance test

Status: done; the [final run](#final-run) covers all five operations

## Goal

Thousands of matches can be live at once, so the scoreboard must stay fast as it grows. The benchmark shows how the time of each operation changes from 100 to 1,000,000 live matches. It has no pass/fail limits, because they would fail randomly on slow machines.

## What is measured

The benchmarks use JMH, the OpenJDK benchmark tool. [ScoreboardBenchmark](../../src/test/java/org/worldcup/scoreboard/ScoreboardBenchmark.java) measures the same two operations as in the baseline. Only its team names changed, from digits to letters of the same length:

| Benchmark | What it does | How to read the result |
|---|---|---|
| `startAllMatches` | Fills an empty scoreboard with all the matches | Divide by the number of matches to get the average time of one start |
| `getSummary` | Reads the summary of a scoreboard that is already full | Time of one call |

[LiveScoreboardBenchmark](../../src/test/java/org/worldcup/scoreboard/LiveScoreboardBenchmark.java) was added for the final run. It uses the matches in a shuffled order, because live updates do not arrive in the order of starts:

| Benchmark | What it does | How to read the result |
|---|---|---|
| `updateScore` | Gives the next match a new score, from 0 to 5 for each team | Time of one call |
| `finishAllMatches` | Finishes every match of a full scoreboard. Refilling it is not measured | Divide by the number of matches to get the average time of one finish |
| `findMatch` | Finds the match of the next team | Time of one call |
| `getSummaryAfterYoungCollections` | Reads the summary after 8 GB of garbage has forced young collections. All matches are 0 - 0 | Time of one call |
| `getSummaryWithScores` | The same, but with different scores | Compare with the row above |

Each runs with 100, 1,000, 10,000, 100,000 and 1,000,000 live matches.

| Setting | Value |
|---|---|
| Result | Average time, in microseconds (µs) |
| Warm-up | 3 iterations of 1 second |
| Measurement | 5 iterations of 1 second |
| JVM runs (forks) | 2 for each benchmark and size |
| Heap | 4 GB, fixed |
| Garbage collector | G1. Set explicitly since the final run; before that, it was the JVM's default on this machine |

## How to run

Use JDK 25, close other heavy programs and connect the laptop to power:

```shell
mvn test-compile exec:exec
```

The run takes about 11 minutes. It is not part of `mvn verify`.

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

This section describes the baseline code. The current code behaves differently: see the [final run](#why-the-summary-is-faster-at-1000000-matches).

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

- **Scores:** they are random, from 0 to 5 for each team, and only `updateScore` and `getSummaryWithScores` use them. In the other benchmarks, every match is 0 - 0.
- **Threads:** one thread makes all calls, so waiting for the lock is not measured. Other operations wait while a summary is copied.
- **Memory state:** the summary time at 100,000 matches or more depends on where the garbage collector has placed the matches. Small changes in a benchmark's setup can double it.

## Final run

Measured on 2026-12-28 on the same machine, JDK and heap size as the baseline, using the production code in commit `4cf58f1`:

| Live matches | Start one match | Get a summary | Update a score | Finish a match | Find a team's match |
|---:|---:|---:|---:|---:|---:|
| 100 | 0.123 ± 0.004 µs | 0.0005 ms | 0.188 ± 0.006 µs | 0.078 ± 0.002 µs | 0.036 ± 0.001 µs |
| 1,000 | 0.162 ± 0.003 µs | 0.007 ± 0.001 ms | 0.306 ± 0.011 µs | 0.135 ± 0.003 µs | 0.041 ± 0.001 µs |
| 10,000 | 0.213 ± 0.007 µs | 0.078 ± 0.016 ms | 0.497 ± 0.018 µs | 0.216 ± 0.005 µs | 0.057 ± 0.003 µs |
| 100,000 | 0.350 ± 0.035 µs | 1.3 ± 0.2 ms | 1.61 ± 0.08 µs | 0.496 ± 0.020 µs | 0.232 ± 0.010 µs |
| 1,000,000 | 0.371 ± 0.036 µs | 22 ± 14 ms | 3.2 ± 0.8 µs | 1.36 ± 0.07 µs | 0.48 ± 0.11 µs |

- Starting, updating, finishing and finding take less than 4 µs at every size.
- Updating is the slowest of these four, because the match is taken out of the sorted set and added again.

The two extra summary benchmarks both run after young collections:

| Live matches | All matches 0 - 0 | Different scores |
|---:|---:|---:|
| 100 | 0.0005 ms | 0.0005 ms |
| 1,000 | 0.008 ± 0.001 ms | 0.007 ± 0.0005 ms |
| 10,000 | 0.076 ± 0.015 ms | 0.083 ± 0.028 ms |
| 100,000 | 2.3 ± 0.3 ms | 2.2 ± 0.3 ms |
| 1,000,000 | 30 ± 1 ms | 40 ± 4 ms |

- Up to 100,000 matches, different scores make no measurable difference. At 1,000,000 the summary takes about a third longer. A likely reason is that shuffled updates leave neighbouring matches further apart in memory; this was not proven.

### Compared with earlier runs

To separate changes in the code from changes in the machine, older versions were measured again on the same day:

- **Starting a match:** faster than the baseline (0.16 to 0.44 µs), although the difference at 100,000 matches is within the error margin. A likely reason is that each name is now prepared for comparison only once, instead of two or three times. At 100 matches the result is 5% above the previous run, slightly more than the error margins. Repeated runs of the previous and the current code gave the same time (0.117 µs), so this is variation between runs.
- **Summary at 1,000 and 100,000 matches:** slower than the baseline. Measured again, the baseline code took 0.0056 ± 0.0004 ms and 0.87 ± 0.09 ms. The method that reads the summary did not change. The cause was not found.
- **Summary at 1,000,000 matches:** 22 ms instead of 76 ms. The baseline code still takes 77 ± 4 ms, so the machine is not the reason. The next section explains the difference.

### Why the summary is faster at 1,000,000 matches

- **Less garbage between the matches.** Preparing the names now creates fewer temporary objects. Neighbouring nodes start about 280 bytes apart, instead of about 500, so a new scoreboard is read in about 15 ms even without a collection.
- **One long pause causes the wide error margin.** In every JVM run whose collections were logged, one G1 pause of about 1.1 seconds fell into the fourth measured second. The summaries themselves had filled the heap. The time was about 15 ms before the pause and about 20 ms after it. The final run did not log collections, but shows the same pattern: 16, 38 and 22 ms.
- **Forced young collections no longer help.** They used to make the summary about 5 times faster. Now it takes 30 ms after them, compared with about 15 ms before any. In temporary benchmarks, small changes in the setup, such as creating the team names in another way, moved this result between 15 and 34 ms.

### What the final run means

- `InMemoryScoreboard` does not need to change. Up to 10,000 matches, every operation takes less than 0.1 ms.
- At 1,000,000 matches, a summary takes 15 to 45 ms, depending on the memory state, and other operations wait while it is copied. Reading it continuously can also cause garbage collection pauses of about a second.

### Checklist

- [x] Add benchmarks for updating a score, finishing a match and finding a team's match
- [x] Keep `startAllMatches` and `getSummary` unchanged, so that they stay comparable with the baseline. Measure a summary with different scores in a separate benchmark
- [x] Set G1 explicitly (`-XX:+UseG1GC`) in the benchmark's JVM arguments. This matches the baseline
- [x] Add a separate summary benchmark that forces young collections after filling. `System.gc()` is not enough: it runs a full collection
- [x] Run on the same machine, JDK and heap size as the baseline
- [x] Record the date, commit, times and error margins
- [x] Explain differences larger than the error margins. One is still unexplained: the summary at 1,000 and 100,000 matches
- [x] Update the "Performance" section in `README.md`
