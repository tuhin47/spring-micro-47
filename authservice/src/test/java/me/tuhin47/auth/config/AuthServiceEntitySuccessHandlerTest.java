package me.tuhin47.auth.config;

import me.tuhin47.auth.model.Privilege;
import me.tuhin47.auth.model.Role;
import me.tuhin47.auth.model.User;
import me.tuhin47.auth.repo.PrivilegeRepository;
import me.tuhin47.auth.repo.RoleRepository;
import me.tuhin47.config.redis.RedisUserService;
import me.tuhin47.entity.EntityStatus;
import me.tuhin47.entity.EntitySuccessEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.Set;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceEntitySuccessHandlerTest {

    @Mock
    private RedisUserService redisUserService;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private PrivilegeRepository privilegeRepository;

    @ParameterizedTest
    @EnumSource(EntityStatus.class)
    void evictsUserRedisKeyForEveryUserEvent(EntityStatus status) {
        AuthServiceEntitySuccessHandler handler = new AuthServiceEntitySuccessHandler(
            redisUserService, roleRepository, privilegeRepository
        );
        User user = new User();
        user.setEmail("user@example.com");

        handler.executeTask(new EntitySuccessEvent(user, status));

        verify(redisUserService).evictUserByEmail(user.getEmail());
        verifyNoInteractions(roleRepository, privilegeRepository);
    }

    @Test
    void evictsEveryUserAffectedByPersistedRoleChange() {
        AuthServiceEntitySuccessHandler handler = handler();
        User firstUser = user("first@example.com");
        User secondUser = user("second@example.com");
        Role role = new Role(10L);
        role.setUsers(Set.of(firstUser, secondUser));
        when(roleRepository.findById(role.getId())).thenReturn(Optional.of(role));

        handler.executeTask(new EntitySuccessEvent(role, EntityStatus.UPDATED));

        verify(redisUserService).evictUserByEmail(firstUser.getEmail());
        verify(redisUserService).evictUserByEmail(secondUser.getEmail());
        verifyNoInteractions(privilegeRepository);
    }

    @Test
    void evictsDeletedRoleUsersFromEventEntityWhenRepositoryHasNoRecord() {
        AuthServiceEntitySuccessHandler handler = handler();
        User affectedUser = user("role-user@example.com");
        Role role = new Role(10L);
        role.setUsers(Set.of(affectedUser));
        when(roleRepository.findById(role.getId())).thenReturn(Optional.empty());

        handler.executeTask(new EntitySuccessEvent(role, EntityStatus.DELETED));

        verify(redisUserService).evictUserByEmail(affectedUser.getEmail());
    }

    @Test
    void evictsEveryUserAffectedByPersistedPrivilegeChange() {
        AuthServiceEntitySuccessHandler handler = handler();
        User firstUser = user("first@example.com");
        User secondUser = user("second@example.com");
        Privilege privilege = new Privilege();
        privilege.setId(20L);
        privilege.setUsers(Set.of(firstUser, secondUser));
        when(privilegeRepository.findById(privilege.getId())).thenReturn(Optional.of(privilege));

        handler.executeTask(new EntitySuccessEvent(privilege, EntityStatus.UPDATED));

        verify(redisUserService).evictUserByEmail(firstUser.getEmail());
        verify(redisUserService).evictUserByEmail(secondUser.getEmail());
        verifyNoInteractions(roleRepository);
    }

    @Test
    void evictsDeletedPrivilegeUsersFromEventEntityWhenRepositoryHasNoRecord() {
        AuthServiceEntitySuccessHandler handler = handler();
        User affectedUser = user("privilege-user@example.com");
        Privilege privilege = new Privilege();
        privilege.setId(20L);
        privilege.setUsers(Set.of(affectedUser));
        when(privilegeRepository.findById(privilege.getId())).thenReturn(Optional.empty());

        handler.executeTask(new EntitySuccessEvent(privilege, EntityStatus.DELETED));

        verify(redisUserService).evictUserByEmail(affectedUser.getEmail());
    }

    private AuthServiceEntitySuccessHandler handler() {
        return new AuthServiceEntitySuccessHandler(redisUserService, roleRepository, privilegeRepository);
    }

    private User user(String email) {
        User user = new User();
        user.setEmail(email);
        return user;
    }
}