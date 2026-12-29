package io.github.mcchaos.distributedcalculator.frontend.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Frontend configuration for the SOAP backend and the JMS reply timeout.
 */
@ConfigurationProperties(prefix = "calculator")
public class FrontendProperties {

    private final Backend backend = new Backend();
    private Duration replyTimeout = Duration.ofSeconds(4);

    public Backend getBackend() {
        return backend;
    }

    public Duration getReplyTimeout() {
        return replyTimeout;
    }

    public void setReplyTimeout(Duration replyTimeout) {
        this.replyTimeout = replyTimeout;
    }

    public static class Backend {

        private String uri = "http://localhost:8082";

        public String getUri() {
            return uri;
        }

        public void setUri(String uri) {
            this.uri = uri;
        }
    }
}
