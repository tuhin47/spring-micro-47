package me.tuhin47.auth.service.impl;

import me.tuhin47.auth.exception.OAuth2AuthenticationProcessingException;
import me.tuhin47.auth.model.Role;
import me.tuhin47.auth.model.User;
import me.tuhin47.auth.payload.mapper.UserMapper;
import me.tuhin47.auth.payload.request.SignUpRequest;
import me.tuhin47.auth.repo.RoleRepository;
import me.tuhin47.auth.repo.UserRepository;
import me.tuhin47.auth.security.oauth2.LocalUser;
import me.tuhin47.auth.security.oauth2.SocialProvider;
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
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceImplKeycloakRegistrationTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private TokenProvider tokenProvider;
    @Mock
    private RedisUserService redisUserService;
    @Mock
    private UserMapper userMapper;
    @Mock
    private ApplicationEventPublisher applicationEventPublisher;
    @Mock
    private MyRequestBean myRequestBean;
    @Mock
    private ApplicationContext applicationContext;

    private UserServiceImpl userService;

    @BeforeEach
    void setUp() {
        userService = new UserServiceImpl(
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
    }

    @Test
    void createsLocalUserForNewEmailAndReusesItOnRepeatLogin() {
        String email = "user@example.com";
        Role userRole = new Role("ROLE_USER");
        AtomicReference<User> createdUser = new AtomicReference<>();
        when(userRepository.findByEmail(email)).thenAnswer(invocation -> createdUser.get());
        when(roleRepository.findByName(anyString())).thenReturn(userRole);
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        UserRedis userRedis = new UserRedis(email, "local-user-id", "Keycloak User", "encoded-password", "keycloak", Set.of("ROLE_USER"), null);
        when(userMapper.toUserRedis(any(User.class))).thenReturn(userRedis);
        when(redisUserService.saveLocalUser(userRedis)).thenReturn(userRedis);
        when(userMapper.toEntity(any(SignUpRequest.class), same(userService))).thenAnswer(invocation -> {
            SignUpRequest request = invocation.getArgument(0);
            User user = new User();
            user.setId("local-user-id");
            user.setEmail(request.getEmail());
            user.setDisplayName(request.getDisplayName());
            user.setProviderUserId(request.getProviderUserId());
            user.setProvider(request.getSocialProvider());
            user.setPassword("encoded-password");
            user.setEnabled(true);
            createdUser.set(user);
            return user;
        });

        LocalUser firstLogin = userService.processUserRegistration("keycloak", claims(email, "Keycloak User"), null, null);

        assertEquals("local-user-id", firstLogin.getUserId());
        assertEquals(SocialProvider.KEYCLOAK, createdUser.get().getProvider());
        assertEquals("keycloak-user-id", createdUser.get().getProviderUserId());
        verify(redisUserService).saveLocalUser(userRedis);

        createdUser.get().setProvider(SocialProvider.LOCAL);
        when(userRepository.findByEmail(email)).thenReturn(createdUser.get());
        LocalUser repeatedLogin = userService.processUserRegistration("keycloak", claims(email, "Updated Name"), null, null);

        assertEquals(firstLogin.getUserId(), repeatedLogin.getUserId());
        assertEquals("Updated Name", createdUser.get().getDisplayName());
        assertEquals(SocialProvider.KEYCLOAK, createdUser.get().getProvider());
        verify(userRepository, times(2)).save(createdUser.get());
        verify(redisUserService, times(2)).saveLocalUser(userRedis);
    }

    @Test
    void rejectsMissingNameClaim() {
        assertThrows(OAuth2AuthenticationProcessingException.class, () -> userService.processUserRegistration(
            "keycloak", Map.of("sub", "keycloak-user-id", "email", "user@example.com"), null, null
        ));

        verifyNoInteractions(userRepository);
    }

    @Test
    void rejectsMissingEmailClaim() {
        assertThrows(OAuth2AuthenticationProcessingException.class, () -> userService.processUserRegistration(
            "keycloak", Map.of("sub", "keycloak-user-id", "name", "Keycloak User"), null, null
        ));

        verifyNoInteractions(userRepository);
    }

    @Test
    void rejectsEmailOwnedByAnotherNonLocalProvider() {
        User existingUser = new User();
        existingUser.setEmail("user@example.com");
        existingUser.setProvider(SocialProvider.FACEBOOK);
        when(userRepository.findByEmail(existingUser.getEmail())).thenReturn(existingUser);

        OAuth2AuthenticationProcessingException exception = assertThrows(
            OAuth2AuthenticationProcessingException.class,
            () -> userService.processUserRegistration("keycloak", claims(existingUser.getEmail(), "Keycloak User"), null, null)
        );

        assertTrue(exception.getMessage().contains(SocialProvider.FACEBOOK.getProviderType()));
        verify(userRepository, never()).save(any(User.class));
    }

    private Map<String, Object> claims(String email, String name) {
        return Map.of(
            "sub", "keycloak-user-id",
            "name", name,
            "email", email
        );
    }
}