# Final performance test run

## Context

All five operations are built, so the "Final run" checklist in `docs/prd/performance-test.md` can be completed. Updating a score, finishing a match and finding a team's match have no benchmark yet, and the summary has only been measured with every match at 0 - 0. The outcome is a filled results table, explained differences from the baseline, and an up-to-date "Performance" section in `README.md`.

This replaces the earlier release plan. `src/main` does not change, whatever the results show.

## Changes

### 1. `src/test/java/org/worldcup/scoreboard/ScoreboardBenchmark.java`

Only add `-XX:+UseG1GC` to the JVM arguments. The methods and the setup stay the same, because extra setup work could change when G1 collects, and so the summary time.

### 2. `src/test/java/org/worldcup/scoreboard/LiveScoreboardBenchmark.java` (new)

Same sizes, iterations, forks, heap and collector. It reuses `TeamNumbers`. A fixed random seed picks matches in a shuffled order, because live updates do not arrive in the order of starts.

| Benchmark | What it does | Reading the result |
|---|---|---|
| `updateScore` | Gives the next match a new score. Scores stay between 0 and 5 and always change, so the match moves in the summary order | Time of one call |
| `finishAllMatches` | Finishes every match in shuffled order. The scoreboard is refilled before each call, outside the measured time | Divide by the number of matches, as with `startAllMatches` |
| `findMatch` | Finds the next team, alternating home and away | Time of one call |
| `getSummaryAfterYoungCollections` | Reads the 0 - 0 summary after 8 GB of short-lived 1 KB arrays forced young collections | Time of one call |
| `getSummaryWithScores` | The same, but with different scores | Compare with the row above: only the scores differ |

- `finishAllMatches` works on whole scoreboards because one finish is too short to time with a refill around it.
- Each benchmark gets only the setup it needs, through separate JMH state classes.

### 3. Documents

- **`docs/prd/performance-test.md`**: describe the new benchmarks, tick the checklist, fill the table with error margins, add the two extra summary results, and update the status, run time and "Limits". Record the date and the commit of the production code (`4cf58f1`). Earlier results stay as they are.
- **`README.md`**, "Performance": new table and notes, and remove "Updating a score is not measured yet".
- **`CLAUDE.md`**, "Current work": point to the performance test instead of the finished feature.

## Running it

1. Run `mvn verify` with JDK 25.
2. Do a short trial of the new benchmarks at 100 and 1,000,000 with GC logging. Check that young collections run after filling and before measuring, and that no call throws an exception.
3. Check that the laptop is on power and mostly idle. **Please close Brave and other heavy programs before approving.** The laptop is on power now, but Brave is running.
4. Run the documented command, `mvn test-compile exec:exec`, once in full, and save the output in the scratchpad. That is 35 combinations with 2 JVM runs each, at least 9.5 minutes of iterations plus setup; I expect 12 to 20 minutes. Nothing else runs meanwhile.
5. Compare with the baseline and the latest results. If a difference exceeds the error margins, look for the cause, repeating single benchmarks if needed. If the cause stays unknown, the document says so.

## Verification

- All 35 combinations finish without errors, and the output names G1.
- `startAllMatches` is compared with the latest run (0.12 to 0.36 µs), and `getSummary` with the baseline (0.0005 to 76 ms).
- `getSummaryAfterYoungCollections` should be near the earlier 0.76 ms at 100,000 and 15 ms at 1,000,000. If not, I investigate before writing conclusions.
- Every number in the documents matches the saved output.
- `mvn verify` passes at the end, and `git diff` shows no change in `src/main` or `pom.xml`.

Nothing is committed or pushed. The changes stay in the working tree for your review.
