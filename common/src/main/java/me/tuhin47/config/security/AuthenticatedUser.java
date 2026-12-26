package me.tuhin47.config.security;

import lombok.Value;
import me.tuhin47.config.redis.UserRedis;
import org.springframework.security.core.GrantedAuthority;

import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;

@Value
public class AuthenticatedUser {

    String userId;
    String email;
    String displayName;
    Set<String> authorityNames;

    public AuthenticatedUser(String userId, String email, String displayName, Set<String> authorityNames) {
        this.userId = userId;
        this.email = email;
        this.displayName = displayName;
        this.authorityNames = Set.copyOf(authorityNames);
    }

    public static AuthenticatedUser from(UserRedis user, Collection<? extends GrantedAuthority> authorities) {
        Set<String> authorityNames = authorities.stream()
                                                .map(GrantedAuthority::getAuthority)
                                                .collect(Collectors.toSet());
        return new AuthenticatedUser(user.getUserId(), user.getEmail(), user.getDisplayName(), authorityNames);
    }
}