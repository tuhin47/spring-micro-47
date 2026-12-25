package me.tuhin47.auth.config;

import me.tuhin47.auth.model.User;
import me.tuhin47.auth.payload.mapper.UserMapper;
import me.tuhin47.auth.repo.RoleRepository;
import me.tuhin47.auth.repo.UserRepository;
import me.tuhin47.auth.service.impl.MyRequestBean;
import me.tuhin47.auth.service.impl.UserServiceImpl;
import me.tuhin47.config.redis.RedisUserService;
import me.tuhin47.config.redis.UserRedis;
import me.tuhin47.jwt.TokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DelegatingUserDetailsServiceTest {

    @Mock
    private RedisUserService redisUserService;
    @Mock
    private UserRepository userRepository;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private TokenProvider tokenProvider;
    @Mock
    private UserMapper userMapper;
    @Mock
    private ApplicationEventPublisher applicationEventPublisher;
    @Mock
    private MyRequestBean myRequestBean;
    @Mock
    private ApplicationContext applicationContext;

    private DelegatingUserDetailsService userDetailsService;

    @BeforeEach
    void setUp() {
        UserServiceImpl userService = new UserServiceImpl(
            userRepository,
            roleRepository,
            passwordEncoder,
            tokenProvider,
            redisUserService,
            userMapper,
            applicationEventPublisher,
            myRequestBean,
            applicationContext
        );
        userDetailsService = new DelegatingUserDetailsService(redisUserService, userService);
    }

    @Test
    void returnsCachedUserWithoutReloadingFromDatabase() {
        String email = "user@example.com";
        UserRedis cachedUser = userRedis(email, "cached");
        when(redisUserService.getUser(email)).thenReturn(Optional.of(cachedUser));

        assertSame(cachedUser, userDetailsService.loadUserByUsername(email));

        verifyNoInteractions(userRepository, userMapper);
    }

    @Test
    void repairsCacheFromCurrentDatabaseUserAfterCacheMiss() {
        String email = "user@example.com";
        User user = new User();
        user.setEmail(email);
        UserRedis refreshedUser = new UserRedis(
            email, "user-id", "current", "password", "local", Set.of("ROLE_ADMIN", "READ_PRIVILEGE"), null
        );
        when(redisUserService.getUser(email)).thenReturn(Optional.empty());
        when(userRepository.findByEmail(email)).thenReturn(user);
        when(userMapper.toUserRedis(user)).thenReturn(refreshedUser);
        when(redisUserService.saveLocalUser(refreshedUser)).thenReturn(refreshedUser);

        assertSame(refreshedUser, userDetailsService.loadUserByUsername(email));

        verify(userRepository).findByEmail(email);
        verify(userMapper).toUserRedis(user);
        verify(redisUserService).saveLocalUser(refreshedUser);
        assertEquals(Set.of("ROLE_ADMIN", "READ_PRIVILEGE"), refreshedUser.getAuthorityNames());
    }

    @Test
    void rejectsCacheMissWhenUserNoLongerExistsInDatabase() {
        String email = "deleted@example.com";
        when(redisUserService.getUser(email)).thenReturn(Optional.empty());
        when(userRepository.findByEmail(email)).thenReturn(null);

        assertThrows(UsernameNotFoundException.class, () -> userDetailsService.loadUserByUsername(email));
    }

    private UserRedis userRedis(String email, String displayName) {
        return new UserRedis(email, "user-id", displayName, "password", "local", Set.of("ROLE_USER"), null);
    }
}