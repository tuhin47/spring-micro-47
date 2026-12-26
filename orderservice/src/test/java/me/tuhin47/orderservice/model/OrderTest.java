package me.tuhin47.orderservice.model;

import me.tuhin47.config.security.AuthenticatedUser;
import me.tuhin47.utils.RoleUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderTest {

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void ownerIsMatchedByAuthenticatedUserInternalId() {
        AuthenticatedUser user = new AuthenticatedUser("user-123", "user@example.com", "Test User", Set.of(RoleUtils.ROLE_USER));
        setCurrentUser(user);
        Order order = new Order();
        order.setCreatedBy("user-123");

        assertTrue(order.isOwner());
    }

    @Test
    void adminCanAccessOrdersOwnedByAnotherUser() {
        AuthenticatedUser user = new AuthenticatedUser("admin-123", "admin@example.com", "Admin", Set.of(RoleUtils.ROLE_ADMIN));
        setCurrentUser(user);
        Order order = new Order();
        order.setCreatedBy("user-123");

        assertTrue(order.isOwner());
    }

    @Test
    void nonOwnerCannotAccessAnotherUsersOrder() {
        AuthenticatedUser user = new AuthenticatedUser("user-123", "user@example.com", "Test User", Set.of(RoleUtils.ROLE_USER));
        setCurrentUser(user);
        Order order = new Order();
        order.setCreatedBy("other-user");

        assertFalse(order.isOwner());
    }

    private static void setCurrentUser(AuthenticatedUser user) {
        var authorities = user.getAuthorityNames().stream().map(SimpleGrantedAuthority::new).collect(Collectors.toSet());
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(user, null, authorities));
    }
}