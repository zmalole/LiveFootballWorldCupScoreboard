package org.worldcup.scoreboard;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/** Runs calls at the same time, each on its own thread. */
public final class ConcurrentCalls {

    private static final int TIMEOUT_SECONDS = 30;

    private ConcurrentCalls() {}

    /**
     * Returns the exception of each call, or empty if it succeeded. A call that does not finish in time is interrupted
     * and makes this method fail; a call that ignores the interruption blocks it.
     */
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
}
