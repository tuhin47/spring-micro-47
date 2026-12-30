package me.tuhin47.jwt;

import me.tuhin47.config.redis.RedisUserService;
import me.tuhin47.config.redis.UserRedis;
import me.tuhin47.config.security.AuthenticatedUser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthenticatedUserJwtAuthenticationConverterTest {

    @Mock
    private RedisUserService redisUserService;

    @Test
    void mapsJwtEmailToSharedPrincipalAndPreservesRealmRoles() {
        UserRedis user = new UserRedis("user@example.com", "user-123", "Test User", "password", "local", Set.of("ROLE_LOCAL"), "private-secret");
        when(redisUserService.getUser("user@example.com")).thenReturn(Optional.of(user));
        Jwt jwt = jwt("user@example.com");

        AbstractAuthenticationToken authentication = new AuthenticatedUserJwtAuthenticationConverter(redisUserService).convert(jwt);

        AuthenticatedUser principal = assertInstanceOf(AuthenticatedUser.class, authentication.getPrincipal());
        assertTrue(authentication.isAuthenticated());
        assertEquals("user-123", principal.getUserId());
        assertEquals("user@example.com", principal.getEmail());
        assertEquals("Test User", principal.getDisplayName());
        assertEquals(Set.of("ROLE_USER", "ROLE_ADMIN"), principal.getAuthorityNames());
        assertEquals(Set.of(new SimpleGrantedAuthority("ROLE_USER"), new SimpleGrantedAuthority("ROLE_ADMIN")), Set.copyOf(authentication.getAuthorities()));
        assertEquals(jwt, authentication.getCredentials());
        verify(redisUserService).getUser("user@example.com");
    }

    @Test
    void rejectsJwtWithoutEmailClaim() {
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "none").claim("sub", "user-123").build();

        assertThrows(OAuth2AuthenticationException.class, () -> new AuthenticatedUserJwtAuthenticationConverter(redisUserService).convert(jwt));

        verifyNoInteractions(redisUserService);
    }

    @Test
    void rejectsJwtWhenEmailHasNoLocalAccount() {
        when(redisUserService.getUser("missing@example.com")).thenReturn(Optional.empty());

        assertThrows(OAuth2AuthenticationException.class, () -> new AuthenticatedUserJwtAuthenticationConverter(redisUserService).convert(jwt("missing@example.com")));

        verify(redisUserService).getUser("missing@example.com");
    }

    private static Jwt jwt(String email) {
        return Jwt.withTokenValue("token")
                  .header("alg", "none")
                  .claim("email", email)
                  .claim("realm_access", Map.of("roles", List.of("ROLE_USER", "ROLE_ADMIN")))
                  .build();
    }
}