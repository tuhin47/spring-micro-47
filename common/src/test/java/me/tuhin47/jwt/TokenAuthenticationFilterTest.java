package me.tuhin47.jwt;

import me.tuhin47.config.redis.UserRedis;
import me.tuhin47.config.security.AuthenticatedUser;
import me.tuhin47.utils.RoleUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetailsService;

import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TokenAuthenticationFilterTest {

    @Mock
    private TokenProvider tokenProvider;

    @Mock
    private UserDetailsService userDetailsService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void installsSharedPrincipalWithLocalAccountIdentityAndAuthorities() throws Exception {
        UserRedis user = new UserRedis("user@example.com", "user-123", "Test User", "password", "local", Set.of(RoleUtils.ROLE_USER), "private-secret");
        when(tokenProvider.validateToken("local-token")).thenReturn(true);
        when(tokenProvider.getUserIdFromToken("local-token")).thenReturn(user.getEmail());
        when(tokenProvider.isAuthenticated("local-token")).thenReturn(true);
        when(userDetailsService.loadUserByUsername(user.getEmail())).thenReturn(user);

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer local-token");
        new TokenAuthenticationFilter(tokenProvider, userDetailsService).doFilter(request, new MockHttpServletResponse(), new MockFilterChain());

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(authentication);
        assertTrue(authentication.getPrincipal() instanceof AuthenticatedUser);
        assertEquals(Set.of(RoleUtils.ROLE_USER), authentication.getAuthorities().stream().map(authority -> authority.getAuthority()).collect(Collectors.toSet()));
        AuthenticatedUser principal = (AuthenticatedUser) authentication.getPrincipal();
        assertEquals("user-123", principal.getUserId());
        assertEquals("user@example.com", principal.getEmail());
        assertEquals("Test User", principal.getDisplayName());
        assertEquals(Set.of(RoleUtils.ROLE_USER), principal.getAuthorityNames());
        assertFalse(principal.toString().contains("password"));
        assertFalse(principal.toString().contains("private-secret"));
        assertThrows(NoSuchFieldException.class, () -> AuthenticatedUser.class.getDeclaredField("password"));
        assertThrows(NoSuchFieldException.class, () -> AuthenticatedUser.class.getDeclaredField("secret"));
    }

    @Test
    void installsPreVerificationRoleOnSharedPrincipalForTemporaryToken() throws Exception {
        UserRedis user = new UserRedis("user@example.com", "user-123", "Test User", "password", "local", Set.of(RoleUtils.ROLE_USER), "private-secret");
        when(tokenProvider.validateToken("temporary-token")).thenReturn(true);
        when(tokenProvider.getUserIdFromToken("temporary-token")).thenReturn(user.getEmail());
        when(tokenProvider.isAuthenticated("temporary-token")).thenReturn(false);
        when(userDetailsService.loadUserByUsername(user.getEmail())).thenReturn(user);

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer temporary-token");
        new TokenAuthenticationFilter(tokenProvider, userDetailsService).doFilter(request, new MockHttpServletResponse(), new MockFilterChain());

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        AuthenticatedUser principal = (AuthenticatedUser) authentication.getPrincipal();
        Set<String> effectiveAuthorities = Set.of(RoleUtils.ROLE_PRE_VERIFICATION_USER);
        assertEquals(effectiveAuthorities, principal.getAuthorityNames());
        assertEquals(effectiveAuthorities, authentication.getAuthorities().stream().map(authority -> authority.getAuthority()).collect(Collectors.toSet()));
    }
}