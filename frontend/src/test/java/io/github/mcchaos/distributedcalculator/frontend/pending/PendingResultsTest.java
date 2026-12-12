package io.github.mcchaos.distributedcalculator.frontend.pending;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.mcchaos.distributedcalculator.frontend.pending.PendingResults.Snapshot;
import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PendingResultsTest {

    private PendingResults pending;

    @BeforeEach
    void setUp() {
        pending = new PendingResults(Duration.ofSeconds(4), Duration.ofSeconds(60));
    }

    @AfterEach
    void tearDown() {
        pending.shutdown();
    }

    @Test
    void rejectsDuplicateCorrelationId() {
        pending.arm("duplicate", () -> {
        });

        assertThatThrownBy(() -> pending.arm("duplicate", () -> {
        }))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("duplicate");
    }

    @Test
    void resolvesAnArmedEntry() {
        pending.arm("id", () -> {
        });

        assertThat(pending.complete("id", "42", null)).isTrue();
        assertThat(pending.get("id"))
                .extracting(Snapshot::status, Snapshot::result)
                .containsExactly(PendingResults.DONE, "42");
    }

    @Test
    void unknownCorrelationIdIsNull() {
        assertThat(pending.get("missing")).isNull();
    }

    @Test
    void expiresAfterTimeoutAndRunsTheCallback() throws InterruptedException {
        PendingResults shortLived = new PendingResults(Duration.ofMillis(50), Duration.ofSeconds(60));
        CountDownLatch timedOut = new CountDownLatch(1);
        try {
            shortLived.arm("slow", timedOut::countDown);

            assertThat(timedOut.await(2, TimeUnit.SECONDS)).isTrue();
            assertThat(shortLived.get("slow"))
                    .extracting(Snapshot::status, Snapshot::errorCode)
                    .containsExactly(PendingResults.TIMEOUT, PendingResults.TIMEOUT);
        } finally {
            shortLived.shutdown();
        }
    }
}
