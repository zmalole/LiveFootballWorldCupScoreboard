# Test the summary with ZGC, Shenandoah and Epsilon

## Context

At 1,000,000 matches the summary takes 76 ms, about 100 times longer than at 100,000. The explanation so far: a young collection moves the tree nodes closer together, and at 1,000,000 none runs during the measurement. Only G1 and ParallelGC were tested. You asked about ZGC, Shenandoah and Epsilon, which also test this explanation:

- **Epsilon** never collects or moves anything. If the explanation is right, 100,000 matches should stay slow (about 5-6 ms instead of 0.7 ms), and the jump to 1,000,000 should shrink to roughly 10-15 times.
- **ZGC and Shenandoah** move objects while the program runs. The time should depend on whether a collection ran and in what order it copied the objects. I have no firm prediction for that order.

All four modes (ZGC, Shenandoah, generational Shenandoah, Epsilon) start on the installed Corretto 25.0.5.1.

## Scope

Everything runs in the scratch copy, `/private/tmp/claude-501/s/007098829775/scratchpad/bench`. **No project file changes**: not the code, `pom.xml`, `README.md` or `docs/prd/performance-test.md`. Production code stays as it is, whatever the result.

## Steps

1. **Original benchmark.** Run the unchanged `ScoreboardBenchmark.getSummary` at 100,000 and 1,000,000 with G1 (as the control), ZGC, Shenandoah, generational Shenandoah and Epsilon. Keep the 4 GB heap and the original iterations and forks. Save the GC logs, to see whether collections ran before or during measurement.
2. **Controlled test.** Run the existing `Layout` benchmark (`summary` and `walkTree`) at the same sizes, with no collection, a full one, or 8 GB of garbage after filling.
   - Epsilon runs only the "no collection" case: 8 GB of garbage does not fit in its heap.
   - `Layout` prints the distance between nodes by reading 4-byte references. ZGC uses 8-byte references, so this printout is switched off for ZGC.
3. **Starting matches.** Run `startAllMatches` at the same sizes with every collector except Epsilon, which would run out of memory. This shows whether a faster summary costs slower starts.

Runs go one after another, never in parallel, so they do not disturb each other. Expect about 25 minutes in total; the laptop should be on power and otherwise idle.

## Verification

- G1 must reproduce the earlier result (about 0.7 ms and 74 ms). If not, the comparison is not valid and I will say so.
- Each GC log must name the intended collector, and Epsilon's must show no collections.
- Report failed runs (such as out of memory) as failed, not as missing.
- `git status` must show no new project changes.

## Result

An answer in the chat: a table of times per collector, whether the explanation held, and what remains unproven. Updating `docs/prd/performance-test.md` stays a separate decision for you.
