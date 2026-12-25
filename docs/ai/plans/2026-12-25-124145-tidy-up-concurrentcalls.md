# Tidy up `ConcurrentCalls`

## Context

You asked for two refactorings of the test helper `ConcurrentCalls`: extract the callable, and use try-with-resources. `run` currently builds each task in a nested lambda and shuts the thread pool down in a `finally` block. The previous plan (`.gitignore`) is complete, so this one replaces it.

## Change

Only `src/test/java/org/worldcup/scoreboard/ConcurrentCalls.java` changes. The signature of `run` stays the same, so its callers (`ScoreboardTest`, `ScoreboardSteps`) do not change.

```java
public static List<Optional<RuntimeException>> run(List<Runnable> calls) throws Exception {
    CountDownLatch ready = new CountDownLatch(calls.size());
    List<Callable<Optional<RuntimeException>>> tasks = new ArrayList<>();
    for (Runnable call : calls) {
        tasks.add(startTogether(call, ready));
    }
    try (ExecutorService threads = Executors.newFixedThreadPool(calls.size())) {
        List<Optional<RuntimeException>> outcomes = new ArrayList<>();
        for (Future<Optional<RuntimeException>> result :
                threads.invokeAll(tasks, TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
            outcomes.add(result.get());
        }
        return outcomes;
    }
}

/** Waits until every call is ready, then runs this one and returns its exception, or empty if it succeeded. */
private static Callable<Optional<RuntimeException>> startTogether(Runnable call, CountDownLatch ready) {
    return () -> {
        ready.countDown();
        ready.await();
        try {
            call.run();
            return Optional.empty();
        } catch (RuntimeException e) {
            return Optional.of(e);
        }
    };
}
```

`ExecutorService` can be used in try-with-resources since Java 19; the project targets 21.

## One behaviour difference

`close()` waits for running threads to end, while `shutdownNow()` does not. After the 30-second timeout, `invokeAll` still interrupts unfinished calls, so a call that reacts to interruption fails the test as before. A call that ignores interruption, such as one deadlocked on a `synchronized` lock, would hang the build instead of failing it. `Scoreboard` has a single lock, so it cannot deadlock that way today. I accept this, and change the Javadoc of `run` to say that the timeout works by interrupting the call.

## Verification

- `mvn verify` with JDK 25 is green: the same 31 tests pass, with no undefined, pending or skipped steps, and the format check passes.

Nothing is committed.
