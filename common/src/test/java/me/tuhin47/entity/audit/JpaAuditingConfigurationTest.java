package me.tuhin47.entity.audit;

import me.tuhin47.config.security.AuthenticatedUser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class JpaAuditingConfigurationTest {

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void usesAuthenticatedUsersInternalIdAsAuditor() {
        AuthenticatedUser user = new AuthenticatedUser("user-123", "user@example.com", "Test User", Set.of("ROLE_USER"));
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(user, null, Set.of()));

        Optional<String> auditor = new JpaAuditingConfiguration().auditorProvider().getCurrentAuditor();

        assertEquals(Optional.of("user-123"), auditor);
    }
}