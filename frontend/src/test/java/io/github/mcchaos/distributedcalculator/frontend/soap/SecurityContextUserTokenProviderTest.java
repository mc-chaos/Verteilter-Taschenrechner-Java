package io.github.mcchaos.distributedcalculator.frontend.soap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

class SecurityContextUserTokenProviderTest {

    private final SecurityContextUserTokenProvider provider = new SecurityContextUserTokenProvider();

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void returnsTheBearerTokenOfTheAuthenticatedRequest() {
        Jwt jwt = Jwt.withTokenValue("user-token")
                .header("alg", "none")
                .claim("sub", "user")
                .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));

        assertThat(provider.currentUserToken()).isEqualTo("user-token");
    }

    @Test
    void rejectsRequestsWithoutAUserToken() {
        assertThatThrownBy(provider::currentUserToken)
                .isInstanceOf(TokenExchangeException.class);
    }
}
