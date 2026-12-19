package io.github.mcchaos.distributedcalculator.backend.calculation;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * Records business metrics for every calculation dispatched through the
 * configured {@link Calculator}.
 *
 * <p>Two meters are kept per basic operation: a counter for usage and a
 * timer with an explicit percentile histogram, so p50, p95 and p99 can be
 * derived downstream. The operation tag is restricted to the four basic
 * operators or {@code unknown}; user input never becomes an unbounded tag
 * value.</p>
 */
final class MeteredCalculator implements Calculator {

    static final String USAGE_METRIC = "calculator.operations";
    static final String DURATION_METRIC = "calculator.operation.duration";
    static final String OPERATION_TAG = "operation";
    static final String UNKNOWN_OPERATION = "unknown";

    private static final Set<String> BASIC_OPERATIONS = Set.of("add", "sub", "mul", "div");

    private static final Set<String> TAGGED_OPERATIONS =
            Set.of("add", "sub", "mul", "div", UNKNOWN_OPERATION);

    private final Calculator delegate;
    private final Map<String, Counter> usage;
    private final Map<String, Timer> duration;

    MeteredCalculator(Calculator delegate, MeterRegistry registry) {
        this.delegate = delegate;
        Map<String, Counter> counters = new HashMap<>();
        Map<String, Timer> timers = new HashMap<>();
        for (String operation : TAGGED_OPERATIONS) {
            counters.put(operation, Counter.builder(USAGE_METRIC)
                    .description("Calculations dispatched per basic operation")
                    .tag(OPERATION_TAG, operation)
                    .register(registry));
            timers.put(operation, Timer.builder(DURATION_METRIC)
                    .description("Duration of a dispatched calculation per basic operation")
                    .tag(OPERATION_TAG, operation)
                    .publishPercentileHistogram()
                    .minimumExpectedValue(Duration.ofNanos(1_000))
                    .maximumExpectedValue(Duration.ofSeconds(10))
                    .register(registry));
        }
        this.usage = Map.copyOf(counters);
        this.duration = Map.copyOf(timers);
    }

    @Override
    public CalculationService.Evaluation evaluate(String a, String b, String operator) {
        String operation = operator != null && BASIC_OPERATIONS.contains(operator)
                ? operator
                : UNKNOWN_OPERATION;
        long startedAt = System.nanoTime();
        try {
            return delegate.evaluate(a, b, operator);
        } finally {
            usage.get(operation).increment();
            duration.get(operation).record(System.nanoTime() - startedAt, TimeUnit.NANOSECONDS);
        }
    }
}
