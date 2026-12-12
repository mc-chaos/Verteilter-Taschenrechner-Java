package io.github.mcchaos.distributedcalculator.frontend.pending;

import jakarta.annotation.PreDestroy;
import java.time.Duration;
import java.util.Map;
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
        private String status = PENDING;
        private String result;
        private String errorCode;
        private long resolvedAtNanos;
        private ScheduledFuture<?> timeoutTask;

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

        synchronized boolean expire() {
            if (!PENDING.equals(status)) {
                return false;
            }
            status = TIMEOUT;
            errorCode = TIMEOUT;
            resolvedAtNanos = System.nanoTime();
            return true;
        }

        synchronized Snapshot snapshot() {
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
     * Registers a pending entry and starts its timeout.
     *
     * <p>Correlation IDs are unique per request (a frontend-generated UUID).
     * Arming an ID that is already pending or still within its grace period is
     * rejected with {@link IllegalStateException} instead of silently replacing
     * the existing entry: replacing it would orphan the old timeout task, which
     * could later disarm the new consumer. Callers must use a fresh ID.</p>
     */
    public void arm(String correlationId, Runnable onTimeout) {
        Entry entry = new Entry();
        if (entries.putIfAbsent(correlationId, entry) != null) {
            throw new IllegalStateException("Correlation id already in use: " + correlationId);
        }
        ScheduledFuture<?> task = scheduler.schedule(() -> {
            if (entry.expire()) {
                onTimeout.run();
            }
        }, timeout.toMillis(), TimeUnit.MILLISECONDS);
        entry.setTimeoutTask(task);
    }

    /** Resolves a pending entry; returns false when it already timed out. */
    public boolean complete(String correlationId, String result, String errorCode) {
        Entry entry = entries.get(correlationId);
        return entry != null && entry.resolve(result, errorCode);
    }

    /** Current view, or {@code null} for an unknown or cleaned-up ID. */
    public Snapshot get(String correlationId) {
        Entry entry = entries.get(correlationId);
        return entry == null ? null : entry.snapshot();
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
