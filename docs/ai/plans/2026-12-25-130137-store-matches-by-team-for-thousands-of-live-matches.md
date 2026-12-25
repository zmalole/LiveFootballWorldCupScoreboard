# Store matches by team, for thousands of live matches

## Context

The scoreboard must support thousands of live matches. Today `Scoreboard#matches` is an `ArrayList`, so each start scans every match, and the planned update, finish and find operations would too. The previous plan (`ConcurrentCalls`) is complete, so this one replaces it.

**Choice:** `LinkedHashMap<String, Match>` keyed by team name, with two entries per match (home and away).

## Performance

`n` is the number of live matches. These are expected costs from how each structure works, not measurements.

| Structure | Start | Update | Finish | Find by team | Ordered summary |
|---|---|---|---|---|---|
| `ArrayList` (current) | O(n) | O(n) | O(n) | O(n) | O(n log n) |
| `LinkedHashMap` by home/away pair | O(n) | O(1) | O(1) | O(n) | O(n log n) |
| **`LinkedHashMap` by team** | **O(1)** | **O(1)** | **O(1)** | **O(1)** | **O(n log n)** |
| `TreeSet` in summary order | O(n) | O(n) | O(n) | O(n) | O(n) |
| Map by team + `TreeSet` | O(log n) | O(log n) | O(log n) | O(1) | O(n) |
| `ConcurrentHashMap` by team, plus a lock for writes | O(1) | O(1) | O(1) | O(1) | O(n log n) |
| `CopyOnWriteArrayList` / `AtomicReference<List>` | O(n) | O(n) | O(n) | O(n) | O(n log n) |

Why by team:

- It is the only single structure with direct lookup for every operation that also keeps start order.
- Replacing a value keeps its position, so no start counter is needed.
- Adding a `TreeSet` saves only the sorting: the summary must still copy all matches. It would slow every write and add a second structure to keep in sync.
- `ConcurrentHashMap` loses start order and still needs a lock to check two teams at once.

Trade-off: every write must change both entries of a match. The existing lock makes that one atomic step.

## Changes

This is a pure refactoring: same API, same behaviour, no new scenario. The ATDD hook will ask you to confirm the `src/main` edit, because all tests pass.

`src/main/java/org/worldcup/scoreboard/Scoreboard.java`:

```java
/** Holds each match twice, under its home and its away team, in the order the matches started. */
private final Map<String, Match> matchesByTeam = new LinkedHashMap<>();

// startMatch, after cleanName:
if (key(home).equals(key(away))) { /* throws as before */ }
requireNotPlaying(home);
requireNotPlaying(away);
Match match = new Match(home, away, 0, 0);
matchesByTeam.put(key(home), match);
matchesByTeam.put(key(away), match);

private void requireNotPlaying(String team) {
    if (matchesByTeam.containsKey(key(team))) { /* throws as before */ }
}

private static String key(String team) {
    return team.toLowerCase(Locale.ROOT);
}

public synchronized List<Match> getSummary() {
    return matchesByTeam.values().stream().distinct().toList();
}
```

`distinct()` is safe because two live matches can never have the same teams. `toLowerCase` can differ from `equalsIgnoreCase` for rare letters such as the Turkish "İ"; `key` becomes the only place that defines equal names.

Documentation:

- `README.md`: state the assumption of thousands of live matches, add the storage decision, and correct the rows on the start counter, sorting and the lock, which rely on "few matches".
- `docs/prd/get-summary.md`: start order comes from the map, not a counter; sorting per call is kept because the summary copies every match anyway.
- `docs/prd/start-new-match.md`: correct the reason for the simple lock.

## Later operations (not in this plan)

- **Update:** look up the home team, check the away team, then replace both entries.
- **Finish:** remove both entries.
- **Summary:** copy under the lock, then reverse and stable-sort by total outside it, so sorting does not block writers.

## Verification

- `mvn verify` with JDK 25 is green: the same 31 tests pass and the format check passes.
- A throwaway benchmark in the scratchpad, not added to the project, compares the old and new versions with 1,000 and 10,000 matches for starting and reading. I report the measured times. No timing test is added, because those fail randomly on slow machines.

Nothing is committed.
