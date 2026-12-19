package io.github.mcchaos.distributedcalculator.backend.calculation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.Timer;
import io.micrometer.core.instrument.distribution.DistributionStatisticConfig;
import io.micrometer.core.instrument.distribution.pause.PauseDetector;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.math.BigInteger;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Proves the business metrics contract of TASK-40.6: one usage counter and one
 * duration timer per basic operation, with a percentile histogram so p50, p95
 * and p99 can be derived downstream.
 *
 * <p>The metric names and the {@code operation} tag are the external contract
 * (what an operator sees in otel-tui), so the test names them literally
 * instead of reusing the implementation constants.</p>
 */
class MeteredCalculatorTest {

    private static final String USAGE_METRIC = "calculator.operations";
    private static final String DURATION_METRIC = "calculator.operation.duration";
    private static final String OPERATION_TAG = "operation";
    private static final String[] BASIC_OPERATIONS = {"add", "sub", "mul", "div"};

    private SimpleMeterRegistry registry;
    private MeteredCalculator calculator;

    @BeforeEach
    void setUp() {
        registry = new SimpleMeterRegistry();
        calculator = new MeteredCalculator(calculatorDelegate(), registry);
    }

    private static Calculator calculatorDelegate() {
        return (a, b, operator) -> {
            if ("boom".equals(a)) {
                throw new CalculationException("INVALID_OPERAND");
            }
            return new CalculationService.Evaluation(
                    new BigInteger(a), new BigInteger(b), operator, "42");
        };
    }

    @ParameterizedTest(name = "{0} increments only its own usage counter")
    @ValueSource(strings = {"add", "sub", "mul", "div"})
    void everyBasicOperationHasItsOwnUsageCounter(String operation) {
        calculator.evaluate("2", "3", operation);

        assertThat(usage(operation).count()).isEqualTo(1.0);
        for (String other : BASIC_OPERATIONS) {
            if (!other.equals(operation)) {
                assertThat(usage(other).count())
                        .as("usage counter of %s after one %s", other, operation)
                        .isZero();
            }
        }
    }

    @ParameterizedTest(name = "{0} records exactly one duration sample")
    @ValueSource(strings = {"add", "sub", "mul", "div"})
    void everyBasicOperationRecordsItsDuration(String operation) {
        calculator.evaluate("2", "3", operation);

        Timer timer = duration(operation);
        assertThat(timer.count()).isEqualTo(1);
        assertThat(timer.totalTime(TimeUnit.NANOSECONDS)).isPositive();
    }

    /**
     * The duration timer must be created with a percentile histogram so a
     * backend can derive p50/p95/p99. No registry on this module's test
     * classpath supports aggregable percentiles (the simple registry drops
     * the buckets), so the test captures the {@link DistributionStatisticConfig}
     * the meter is registered with instead of reading exported buckets.
     */
    @ParameterizedTest(name = "{0} duration timer carries a percentile histogram")
    @ValueSource(strings = {"add", "sub", "mul", "div"})
    void durationTimerPublishesAPercentileHistogram(String operation) {
        CapturingRegistry capturing = new CapturingRegistry();
        new MeteredCalculator(calculatorDelegate(), capturing).evaluate("2", "3", operation);

        DistributionStatisticConfig config = capturing.timerConfig(operation);
        assertThat(config).as("distribution config of the %s timer", operation).isNotNull();
        assertThat(config.isPublishingHistogram()).isTrue();
        assertThat(config.getMinimumExpectedValue()).isEqualTo(1_000d);
        assertThat(config.getMaximumExpectedValue()).isEqualTo(10_000_000_000d);
    }

    @Test
    void foreignOperatorNeverBecomesAnUnboundedTagValue() {
        calculator.evaluate("2", "3", "pow");

        assertThat(usage("unknown").count()).isEqualTo(1.0);
        assertThat(usage("add").count()).isZero();
        assertThat(registry.find(USAGE_METRIC).tag(OPERATION_TAG, "pow").counter()).isNull();
        assertThat(registry.find(USAGE_METRIC).meters()).hasSize(BASIC_OPERATIONS.length + 1);
    }

    @Test
    void failedCalculationIsStillObserved() {
        assertThatThrownBy(() -> calculator.evaluate("boom", "3", "add"))
                .isInstanceOf(CalculationException.class)
                .hasMessage("INVALID_OPERAND");

        assertThat(usage("add").count()).isEqualTo(1.0);
        assertThat(duration("add").count()).isEqualTo(1);
    }

    @Test
    void localDispatchPathIsMetered() {
        Calculator local = new DispatchConfig().localCalculator(new CalculationService(), registry);

        assertThat(local.evaluate("2", "3", "add").result()).isEqualTo("5");
        assertThat(usage("add").count()).isEqualTo(1.0);
        assertThat(duration("add").count()).isEqualTo(1);
    }

    private Counter usage(String operation) {
        return registry.get(USAGE_METRIC).tag(OPERATION_TAG, operation).counter();
    }

    private Timer duration(String operation) {
        return registry.get(DURATION_METRIC).tag(OPERATION_TAG, operation).timer();
    }

    /** Keeps the distribution config each timer is registered with. */
    private static final class CapturingRegistry extends SimpleMeterRegistry {

        private final Map<String, DistributionStatisticConfig> timerConfigs = new HashMap<>();

        @Override
        protected Timer newTimer(Meter.Id id, DistributionStatisticConfig config,
                PauseDetector pauseDetector) {
            timerConfigs.put(id.getTag(OPERATION_TAG), config);
            return super.newTimer(id, config, pauseDetector);
        }

        private DistributionStatisticConfig timerConfig(String operation) {
            return timerConfigs.get(operation);
        }
    }
}
