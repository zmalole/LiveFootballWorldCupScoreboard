# A data model that is fast for both starting matches and reading the summary

## Context

The benchmarks show that starting a match is fast at every size (0.29 µs at 1,000,000 live matches), but reading the summary is not (15 ms at 100,000 and 380 ms at 1,000,000). The lock is held all that time, so every other operation waits.

The model causes this: `LinkedHashMap` holds each match twice, so a summary walks 2n scattered entries and hashes every match to drop the duplicates. The benchmark plan is complete, so this plan replaces it.

## Options

`n` is the number of live matches. These are expected costs from how each structure works; step 1 measures the main ones.

| Model | Start | Read the summary, unsorted (today) | Read it in final order | Later: update / finish | Main drawback |
|---|---|---|---|---|---|
| 1. Map by team (current) | O(1) | O(n), slow: 2n entries, hashing | plus sorting | O(1) / O(1) | Long lock while reading |
| 2. Same map, duplicates skipped by key instead of `distinct()` | O(1) | O(n): no hashing, still 2n scattered entries | plus sorting | O(1) / O(1) | Only part of the cost goes away |
| **3. List in start order + set of playing teams** | **O(1)** | **O(n), very cheap: copies one block of references** | **plus sorting, outside the lock** | **O(1) / see below** | **Two structures to keep in sync** |
| 4. Map by team + `TreeSet` in summary order | O(log n) | O(n): walks scattered tree nodes | same, no sorting | O(log n) / O(log n) | Every write is slower, more memory |
| 5. Map by team + immutable sorted tree | O(log n) | O(1) to take a snapshot | same, no sorting | O(log n) / O(log n) | New dependency or our own tree; slower to iterate |
| 6. Any model + cached summary | O(1) | O(1) if nothing changed, otherwise a full rebuild | same | unchanged | No help when matches change between reads |

## Recommendation: option 3

- Starting stays O(1): two set lookups, two set inserts and one append.
- The list stores its references side by side, so copying them is about the cheapest O(n) read possible.
- The lock is needed only for the copy. Sorting can then run on the copy without blocking anyone.
- It needs only standard Java collections. Option 6 can be added later without changing the model.

Option 5 is the only one with a constant-time snapshot, but it is not worth its complexity unless even the copy proves too slow.

## Changes

A pure refactoring: same API, exceptions and messages, so no new scenario. The ATDD hook will ask you to confirm the `src/main` edit.

**Step 1: measure before changing the project.** In the scratchpad, compare options 1 to 4 at all five sizes: starting, reading unsorted, and reading in the final order with mixed scores. If option 3 is not clearly the best overall, I stop and show you the numbers.

**Step 2: `src/main/java/org/worldcup/scoreboard/Scoreboard.java`**

```java
/** The matches in progress, in the order they started. */
private final List<Match> matches = new ArrayList<>();

/** The keys of all teams in these matches. */
private final Set<String> playingTeams = new HashSet<>();

// startMatch, after the unchanged checks:
playingTeams.add(key(home));
playingTeams.add(key(away));
matches.add(new Match(home, away, 0, 0));

// requireNotPlaying uses playingTeams.contains(key(team))

public synchronized List<Match> getSummary() {
    return List.copyOf(matches);
}
```

**Step 3: documentation**

- `README.md`: the rows on storage, start order, sorting and the lock, and new times in the "Performance" table.
- `docs/prd/start-new-match.md` and `docs/prd/get-summary.md`: the storage decision and where start order comes from.

## Later operations (not in this plan)

- **Update:** the set becomes a map from team to the match's position in the list, so a match is found and replaced in O(1).
- **Finish:** empty the match's position, and compact the list when half of it is empty. That is O(1) on average, but a compaction is an occasional O(n) pause.
- **Ordered summary:** copy under the lock, then sort outside it.

## Verification

1. `mvn -B clean verify` on JDK 25 passes with the same 31 tests, including the thread scenarios, and the format check.
2. The full `ScoreboardBenchmark` run (`mvn test-compile exec:exec`) at all five sizes. Expected: the summary at 1,000,000 is many times faster than 380 ms, and starting is no slower than today beyond the error margin.
3. I report before and after for every size, including anything that got worse.

Nothing is committed.
