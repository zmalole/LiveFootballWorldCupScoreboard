# Refactor to option 4: map by team plus a sorted set

## Context

Measuring four data models showed that keeping matches permanently sorted gives the fastest sorted summary, which is what the PRD requires: 0.08 ms at 10,000 live matches and 36 ms at 1,000,000 (today's model would need about 1 ms and 255 ms). You chose this model, option 4. It replaces the earlier plan for a list and a set, which was stopped after the measurements.

## Changes

**`src/main/java/org/worldcup/scoreboard/Scoreboard.java`**: same API, exceptions and messages. The ATDD hook will ask you to confirm the edit.

```java
/** Highest total score first; if tied, the most recently started first. */
private static final Comparator<LiveMatch> SUMMARY_ORDER = Comparator.comparingLong(LiveMatch::totalScore)
        .thenComparingLong(LiveMatch::startNumber)
        .reversed();

/** Holds each match twice, under its home and its away team. */
private final Map<String, LiveMatch> matchesByTeam = new HashMap<>();

/** Holds the same matches, always sorted. */
private final NavigableSet<LiveMatch> sortedMatches = new TreeSet<>(SUMMARY_ORDER);

private long startedMatches;

// startMatch, after the unchanged checks:
LiveMatch match = new LiveMatch(new Match(home, away, 0, 0), startedMatches++);
matchesByTeam.put(key(home), match);
matchesByTeam.put(key(away), match);
sortedMatches.add(match);

public synchronized List<Match> getSummary() {
    return sortedMatches.stream().map(LiveMatch::match).toList();
}

private record LiveMatch(Match match, long startNumber) {
    long totalScore() {
        return (long) match.homeScore() + match.awayScore();
    }
}
```

- **Start number:** the tree needs it to break ties, and to tell apart matches with equal totals. It is unique, so the set never drops a match.
- **`long` total:** scores have no upper limit, so an `int` sum could overflow and sort wrongly.

**The order is not promised yet.** All scores are still 0 - 0, so the visible effect is that the newest match comes first. `getSummary()` keeps its "in no particular order" documentation, and I add no order tests: the "Get a summary" feature will promise the order with its own scenarios. Until then, the comparison by total score is not tested.

**Documentation**

- `README.md`: storage, start order (a counter instead of the map), sorting (permanent instead of per call) and lock rows; new times in "Performance", and its note about the unsorted summary.
- `docs/prd/get-summary.md`: the decisions on start order and sorting, and the sentence saying this operation adds the ordering.
- `docs/prd/start-new-match.md`: the storage decision.

## Trade-offs

- Starting a match costs up to about 0.2 µs more, and memory use grows.
- The lock is held for the whole summary, about 36 ms at 1,000,000 matches.
- A score update will have to remove the match from the set and insert it again, plus replace both map entries. Its speed is not measured; it gets a benchmark when that operation is built.

## Verification

1. `mvn -B clean verify` on JDK 25 passes with the same 31 tests, including the thread scenarios, and the format check.
2. The full `ScoreboardBenchmark` run (`mvn test-compile exec:exec`) at all five sizes, compared with the README times and with the prototype.
3. I report before and after for every size, including anything that got worse.

Nothing is committed.
