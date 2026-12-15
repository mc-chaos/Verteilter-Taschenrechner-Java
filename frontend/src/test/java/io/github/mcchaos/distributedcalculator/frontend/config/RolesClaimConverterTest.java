package io.github.mcchaos.distributedcalculator.frontend.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

class RolesClaimConverterTest {

    private final RolesClaimConverter converter = new RolesClaimConverter();

    @Test
    void mapsAdminToRoleAdmin() {
        assertThat(converter.convert(token(List.of("admin"))))
                .extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_ADMIN");
    }

    @Test
    void mapsUserToRoleUser() {
        assertThat(converter.convert(token(List.of("user"))))
                .extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_USER");
    }

    @Test
    void ignoresUnknownRoles() {
        assertThat(converter.convert(token(List.of("admin", "unknown"))))
                .extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_ADMIN");
    }

    @Test
    void yieldsNoAuthorityWithoutRolesClaim() {
        assertThat(converter.convert(token(null))).isEmpty();
    }

    private static Jwt token(List<String> roles) {
        Instant now = Instant.now();
        Jwt.Builder builder = Jwt.withTokenValue("token")
                .header("alg", "RS256")
                .issuer("https://localhost:8443/auth/v1/")
                .subject("user-1")
                .audience(List.of("frontend"))
                .issuedAt(now.minusSeconds(10))
                .expiresAt(now.plusSeconds(300));
        if (roles != null) {
            builder.claim("roles", roles);
        }
        return builder.build();
    }
}
