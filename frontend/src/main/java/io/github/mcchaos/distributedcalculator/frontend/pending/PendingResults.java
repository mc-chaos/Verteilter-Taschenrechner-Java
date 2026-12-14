package io.github.mcchaos.distributedcalculator.frontend.pending;

import jakarta.annotation.PreDestroy;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.function.Consumer;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * In-memory store of in-flight calculations.
 *
 * <p>An entry is armed before the SOAP request is sent. After 4 s without a
 * reply it becomes {@code timeout}. Resolved entries (done, error, timeout)
 * stay readable for a 60 s grace period and are then removed, so a later
 * {@code GET} answers 404.</p>
 */
@Component
public class PendingResults {

    public static final String PENDING = "pending";
    public static final String DONE = "done";
    public static final String ERROR = "error";
    public static final String TIMEOUT = "timeout";

    /** Immutable view of one entry. */
    public record Snapshot(String status, String result, String errorCode) {
    }

    private static final class Entry {
        private final String owner;
        private String status = PENDING;
        private String result;
        private String errorCode;
        private long resolvedAtNanos;
        private Instant resolvedAt;
        private ScheduledFuture<?> timeoutTask;
        private Consumer<Instant> timeoutAction;
        private boolean timeoutActionTaken;

        Entry(String owner) {
            this.owner = owner;
        }

        synchronized boolean resolve(String result, String errorCode) {
            if (!PENDING.equals(status)) {
                return false;
            }
            status = errorCode == null ? DONE : ERROR;
            this.result = result;
            this.errorCode = errorCode;
            resolvedAtNanos = System.nanoTime();
            cancelTimeout();
            return true;
        }

        /**
         * Decides the timeout. Returns the decision time, or {@code null} when
         * the entry was already resolved.
         */
        synchronized Instant expire() {
            if (!PENDING.equals(status)) {
                return null;
            }
            status = TIMEOUT;
            errorCode = TIMEOUT;
            resolvedAt = Instant.now();
            resolvedAtNanos = System.nanoTime();
            return resolvedAt;
        }

        /**
         * Registers the timeout action. Returns the decision time when the
         * timeout already happened, so the caller can run the action at once.
         */
        synchronized Instant registerTimeoutAction(Consumer<Instant> action) {
            if (timeoutAction != null || timeoutActionTaken) {
                return null;
            }
            if (TIMEOUT.equals(status)) {
                timeoutActionTaken = true;
                return resolvedAt;
            }
            timeoutAction = action;
            return null;
        }

        /** Hands the timeout action out exactly once. */
        synchronized Consumer<Instant> takeTimeoutAction() {
            Consumer<Instant> action = timeoutAction;
            timeoutAction = null;
            timeoutActionTaken = true;
            return action;
        }

        synchronized Snapshot snapshot() {
            return new Snapshot(status, result, errorCode);
        }

        /**
         * Owner-only view of the locked entry.
         *
         * <p>The owner check and the state read happen under the same lock, so a
         * repeated read sees either the pre-transition state with its owner or
         * the timeout state, never a mixture (VC-H4). Resolved entries are
         * served only within the grace window, also before the sweep runs.</p>
         */
        synchronized Snapshot ownedSnapshot(String callerSub, long graceNanos) {
            if (owner == null || !owner.equals(callerSub)) {
                return null;
            }
            if (!PENDING.equals(status) && System.nanoTime() - resolvedAtNanos > graceNanos) {
                return null;
            }
            return new Snapshot(status, result, errorCode);
        }

        synchronized boolean resolved() {
            return !PENDING.equals(status);
        }

        synchronized long resolvedAtNanos() {
            return resolvedAtNanos;
        }

        synchronized void setTimeoutTask(ScheduledFuture<?> task) {
            timeoutTask = task;
        }

        synchronized void cancelTimeout() {
            if (timeoutTask != null) {
                timeoutTask.cancel(false);
            }
        }
    }

    private final Map<String, Entry> entries = new ConcurrentHashMap<>();
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
        Thread thread = new Thread(runnable, "pending-results");
        thread.setDaemon(true);
        return thread;
    });
    private final Duration timeout;
    private final Duration grace;

    public PendingResults(@Value("${calculator.reply-timeout:4s}") Duration timeout,
                          @Value("${calculator.cleanup-grace:60s}") Duration grace) {
        this.timeout = timeout;
        this.grace = grace;
        scheduler.scheduleWithFixedDelay(this::sweep, 5, 5, TimeUnit.SECONDS);
    }

    /**
     * Registers a pending entry without an armed principal.
     *
     * <p>Kept for the pending-package tests; such an entry is never served to a
     * caller by {@link #get(String, String)} because no principal matches.</p>
     */
    public void arm(String correlationId, Runnable onTimeout) {
        arm(correlationId, null, onTimeout);
    }

    /**
     * Registers a pending entry armed with the validated principal.
     *
     * <p>Correlation IDs are unique per request (a frontend-generated UUID).
     * Arming an ID that is already pending or still within its grace period is
     * rejected with {@link IllegalStateException} instead of silently replacing
     * the existing entry: replacing it would orphan the old timeout task, which
     * could later disarm the new consumer. Callers must use a fresh ID.</p>
     *
     * @param owner the validated principal {@code sub}, never request input
     */
    public void arm(String correlationId, String owner, Runnable onTimeout) {
        Entry entry = new Entry(owner);
        if (entries.putIfAbsent(correlationId, entry) != null) {
            throw new IllegalStateException("Correlation id already in use: " + correlationId);
        }
        ScheduledFuture<?> task = scheduler.schedule(() -> {
            Instant decidedAt = entry.expire();
            if (decidedAt != null) {
                onTimeout.run();
                Consumer<Instant> action = entry.takeTimeoutAction();
                if (action != null) {
                    action.accept(decidedAt);
                }
            }
        }, timeout.toMillis(), TimeUnit.MILLISECONDS);
        entry.setTimeoutTask(task);
    }

    /**
     * Registers an action for the timeout decision of an armed entry.
     *
     * <p>The action receives the expiry decision time and runs on the timeout
     * thread after the timeout was recorded. When the entry already expired,
     * the action runs at once on the calling thread. It runs at most once.</p>
     */
    public void onTimeout(String correlationId, Consumer<Instant> action) {
        Entry entry = entries.get(correlationId);
        if (entry == null) {
            return;
        }
        Instant decidedAt = entry.registerTimeoutAction(action);
        if (decidedAt != null) {
            action.accept(decidedAt);
        }
    }

    /** Resolves a pending entry; returns false when it already timed out. */
    public boolean complete(String correlationId, String result, String errorCode) {
        Entry entry = entries.get(correlationId);
        return entry != null && entry.resolve(result, errorCode);
    }

    /** Raw current view; package-private for the store's own tests. */
    Snapshot get(String correlationId) {
        Entry entry = entries.get(correlationId);
        return entry == null ? null : entry.snapshot();
    }

    /**
     * Owner-only view for the read path.
     *
     * <p>Returns the snapshot only when the entry exists and was armed for the
     * caller; a foreign caller gets {@code null} exactly like an unknown ID and
     * falls through to the stored predicate. Admin is not special: the store
     * serves its armed owner only, in every status (VC-H7).</p>
     */
    public Snapshot get(String correlationId, String callerSub) {
        Entry entry = entries.get(correlationId);
        if (entry == null || callerSub == null) {
            return null;
        }
        return entry.ownedSnapshot(callerSub, grace.toNanos());
    }

    /** Drops an entry immediately, e.g. when the SOAP send failed. */
    public void remove(String correlationId) {
        Entry entry = entries.remove(correlationId);
        if (entry != null) {
            entry.cancelTimeout();
        }
    }

    private void sweep() {
        long now = System.nanoTime();
        long graceNanos = grace.toNanos();
        entries.entrySet().removeIf(entry -> {
            Entry value = entry.getValue();
            return value.resolved() && now - value.resolvedAtNanos() > graceNanos;
        });
    }

    @PreDestroy
    void shutdown() {
        scheduler.shutdownNow();
    }
}
