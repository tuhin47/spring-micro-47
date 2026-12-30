package me.tuhin47.jwt;

import me.tuhin47.config.redis.RedisUserService;
import me.tuhin47.config.redis.UserRedis;
import me.tuhin47.config.security.AuthenticatedUser;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Collection;
import java.util.List;
import java.util.Map;

@Component
public class AuthenticatedUserJwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private final RedisUserService redisUserService;

    public AuthenticatedUserJwtAuthenticationConverter(RedisUserService redisUserService) {
        this.redisUserService = redisUserService;
    }

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Object emailClaim = jwt.getClaims().get("email");
        String email = emailClaim instanceof String ? (String) emailClaim : null;
        if (!StringUtils.hasText(email)) {
            throw invalidToken();
        }

        UserRedis user = redisUserService.getUser(email).orElseThrow(AuthenticatedUserJwtAuthenticationConverter::invalidToken);
        Collection<GrantedAuthority> authorities = getRealmAuthorities(jwt);
        AuthenticatedUser principal = AuthenticatedUser.from(user, authorities);
        return new AuthenticatedUserAuthenticationToken(jwt, principal, authorities);
    }

    private static Collection<GrantedAuthority> getRealmAuthorities(Jwt jwt) {
        Object realmAccessClaim = jwt.getClaims().get("realm_access");
        if (!(realmAccessClaim instanceof Map<?, ?> realmAccess) || !(realmAccess.get("roles") instanceof Collection<?> roles)) {
            return List.of();
        }

        return roles.stream()
                    .filter(String.class::isInstance)
                    .map(String.class::cast)
                    .map(role -> (GrantedAuthority) new SimpleGrantedAuthority(role))
                    .toList();
    }

    private static OAuth2AuthenticationException invalidToken() {
        return new OAuth2AuthenticationException(new OAuth2Error(OAuth2ErrorCodes.INVALID_TOKEN, "Bearer token could not be mapped to a local account", null));
    }
}