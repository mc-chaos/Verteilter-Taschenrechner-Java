package io.github.mcchaos.distributedcalculator.frontend.config;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Maps the {@code roles} claim of a bearer access token to Spring authorities.
 * The mapping is the one fixed by the design: {@code admin} becomes
 * {@code ROLE_ADMIN}, {@code user} becomes {@code ROLE_USER}. Unknown roles are
 * ignored; no role is ever derived from request input.
 */
public final class RolesClaimConverter implements Converter<Jwt, Collection<GrantedAuthority>> {

    public static final String ROLES_CLAIM = "roles";
    static final Map<String, String> ROLE_MAPPING = Map.of(
            "admin", "ROLE_ADMIN",
            "user", "ROLE_USER");

    @Override
    public Collection<GrantedAuthority> convert(Jwt jwt) {
        return mapRoles(jwt.getClaims().get(ROLES_CLAIM));
    }

    /**
     * Maps a raw {@code roles} claim value to Spring authorities. Shared by the
     * bearer converter and the OIDC login, so both paths map a role the same way.
     */
    public static Collection<GrantedAuthority> mapRoles(Object claim) {
        if (!(claim instanceof Collection<?> roles)) {
            return List.of();
        }
        return roles.stream()
                .filter(String.class::isInstance)
                .map(String.class::cast)
                .map(ROLE_MAPPING::get)
                .filter(Objects::nonNull)
                .map(SimpleGrantedAuthority::new)
                .collect(Collectors.toUnmodifiableSet());
    }
}
