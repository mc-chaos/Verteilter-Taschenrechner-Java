package io.github.mcchaos.distributedcalculator.frontend.session;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Wires the BFF session clocks and the server-side refresh service. */
@Configuration
public class SessionConfig {

    @Bean
    SessionPolicy sessionPolicy() {
        return new SessionPolicy();
    }

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    BffSessionService bffSessionService(SessionPolicy sessionPolicy,
                                        TokenRefreshClient tokenRefreshClient,
                                        Clock clock) {
        return new BffSessionService(sessionPolicy, tokenRefreshClient, clock);
    }
}
