package io.github.mcchaos.distributedcalculator.frontend.pending;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * In-memory store of in-flight calculation entries. Resolved entries are kept
 * for the 60 second grace period and then swept.
 */
@Component
public class PendingResults {

    public static final Duration GRACE = Duration.ofSeconds(60);
    public static final String TIMEOUT = "TIMEOUT";

    public enum Status {
        PENDING, DONE, ERROR, TIMEOUT
    }

    public record Snapshot(
            String a,
            String b,
            String operator,
            Status status,
            String result,
            String errorCode,
            Instant createdAt,
            Instant resolvedAt) {
    }

    private final ConcurrentHashMap<String, Snapshot> entries = new ConcurrentHashMap<>();

    public void arm(String correlationId, String a, String b, String operator) {
        entries.put(correlationId, new Snapshot(
                a, b, operator, Status.PENDING, null, null, Instant.now(), null));
    }

    public Snapshot get(String correlationId) {
        return entries.get(correlationId);
    }

    public Snapshot remove(String correlationId) {
        return entries.remove(correlationId);
    }

    public Snapshot complete(String correlationId, String result, String errorCode) {
        AtomicReference<Snapshot> outcome = new AtomicReference<>();
        entries.computeIfPresent(correlationId, (key, current) -> {
            if (current.status() != Status.PENDING) {
                return current;
            }
            Snapshot resolved = new Snapshot(
                    current.a(),
                    current.b(),
                    current.operator(),
                    errorCode != null ? Status.ERROR : Status.DONE,
                    errorCode != null ? null : result,
                    errorCode,
                    current.createdAt(),
                    Instant.now());
            outcome.set(resolved);
            return resolved;
        });
        return outcome.get();
    }

    public Snapshot expire(String correlationId) {
        return expire(correlationId, null);
    }

    public Snapshot expire(String correlationId, Consumer<Snapshot> beforePublish) {
        AtomicReference<Snapshot> outcome = new AtomicReference<>();
        entries.computeIfPresent(correlationId, (key, current) -> {
            if (current.status() != Status.PENDING) {
                return current;
            }
            Snapshot resolved = new Snapshot(
                    current.a(),
                    current.b(),
                    current.operator(),
                    Status.TIMEOUT,
                    null,
                    TIMEOUT,
                    current.createdAt(),
                    Instant.now());
            if (beforePublish != null) {
                beforePublish.accept(resolved);
            }
            outcome.set(resolved);
            return resolved;
        });
        return outcome.get();
    }

    public boolean isExpiredTimeout(Snapshot snapshot, Instant now) {
        return snapshot != null
                && snapshot.status() == Status.TIMEOUT
                && snapshot.resolvedAt() != null
                && snapshot.resolvedAt().isBefore(now.minus(GRACE));
    }

    @Scheduled(fixedDelayString = "5000")
    public void sweep() {
        Instant cutoff = Instant.now().minus(GRACE);
        entries.entrySet().removeIf(entry -> {
            Snapshot snapshot = entry.getValue();
            return snapshot.status() != Status.PENDING
                    && snapshot.resolvedAt() != null
                    && snapshot.resolvedAt().isBefore(cutoff);
        });
    }
}
