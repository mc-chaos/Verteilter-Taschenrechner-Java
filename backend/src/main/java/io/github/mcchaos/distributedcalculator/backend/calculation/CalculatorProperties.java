package io.github.mcchaos.distributedcalculator.backend.calculation;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration of the dispatch seam.
 *
 * <ul>
 *   <li>{@code dispatch}: {@code local} (default) or {@code remote}.</li>
 *   <li>{@code timeout}: HTTP budget per operator call.</li>
 *   <li>{@code operators}: allow-listed operator name to base URL.</li>
 * </ul>
 */
@ConfigurationProperties(prefix = "calculator")
public class CalculatorProperties {

    private String dispatch = "local";

    private Duration timeout = Duration.ofSeconds(1);

    private Map<String, String> operators = new HashMap<>();

    public String getDispatch() {
        return dispatch;
    }

    public void setDispatch(String dispatch) {
        this.dispatch = dispatch;
    }

    public Duration getTimeout() {
        return timeout;
    }

    public void setTimeout(Duration timeout) {
        this.timeout = timeout;
    }

    public Map<String, String> getOperators() {
        return operators;
    }

    public void setOperators(Map<String, String> operators) {
        this.operators = operators;
    }
}
