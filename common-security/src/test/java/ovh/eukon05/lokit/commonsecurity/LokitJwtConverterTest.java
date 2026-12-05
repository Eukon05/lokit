package ovh.eukon05.lokit.commonsecurity;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class LokitJwtConverterTest {
    @Test
    void convertsNestedRoleClaimsAndDefaultScopes() {
        Jwt jwt = jwt(Map.of(
                "scope", "decision:read",
                "realm_access", Map.of("roles", Arrays.asList("LOKIT_ADMIN", 42, null)),
                "resource_access", Map.of("lokit", Map.of("roles", List.of("AUDITOR")))
        ));

        Collection<String> authorities = new LokitJwtConverter(List.of(
                "realm_access.roles",
                "resource_access.lokit.roles"
        )).convert(jwt).stream().map(GrantedAuthority::getAuthority).toList();

        assertThat(authorities).containsExactlyInAnyOrder(
                "SCOPE_decision:read",
                "ROLE_LOKIT_ADMIN",
                "ROLE_AUDITOR"
        );
    }

    @Test
    void ignoresMissingMalformedAndNonCollectionRoleClaims() {
        Jwt jwt = jwt(Map.of(
                "scalar", "not-a-list",
                "nested", Map.of("roles", "not-a-list"),
                "list", Arrays.asList("VALID", 42, null)
        ));

        Collection<String> authorities = new LokitJwtConverter(Arrays.asList(
                "missing.roles",
                "scalar.roles",
                "nested.roles",
                "list",
                null,
                " "
        )).convert(jwt).stream().map(GrantedAuthority::getAuthority).toList();

        assertThat(authorities).containsExactly("ROLE_VALID");
    }

    @Test
    void acceptsNullRoleClaimConfiguration() {
        assertThat(new LokitJwtConverter(null).convert(jwt(Map.of()))).isEmpty();
    }

    private static Jwt jwt(Map<String, Object> claims) {
        return Jwt.withTokenValue("token")
                .header("alg", "none")
                .issuedAt(Instant.EPOCH)
                .expiresAt(Instant.MAX)
                .claims(existing -> existing.putAll(claims))
                .build();
    }
}
