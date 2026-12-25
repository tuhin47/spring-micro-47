package me.tuhin47.auth.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.tuhin47.auth.model.Privilege;
import me.tuhin47.auth.model.Role;
import me.tuhin47.auth.model.User;
import me.tuhin47.auth.repo.PrivilegeRepository;
import me.tuhin47.auth.repo.RoleRepository;
import me.tuhin47.config.redis.RedisUserService;
import me.tuhin47.entity.BaseEntity;
import me.tuhin47.entity.EntityStatus;
import me.tuhin47.entity.EntitySuccessEvent;
import me.tuhin47.entity.EntitySuccessHandler;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Slf4j
public class AuthServiceEntitySuccessHandler implements EntitySuccessHandler {

    private final RedisUserService redisUserService;
    private final RoleRepository roleRepository;
    private final PrivilegeRepository privilegeRepository;

    @Override
    @Async("taskExecutor")
    @Transactional
    public void executeTask(final EntitySuccessEvent event) {
        log.info("Executing entity success Entity{}", event);
        BaseEntity<?> entity = event.getEntity();
        if (entity instanceof User user) {
            redisUserService.evictUserByEmail(user.getEmail());
        } else if (entity instanceof Privilege privilege) {
            privilegeRepository.findById(privilege.getId())
                .ifPresentOrElse(
                    persistedPrivilege -> persistedPrivilege.getUsers().forEach(this::evictUserRedis),
                    () -> {
                        if (event.getStatus() == EntityStatus.DELETED) {
                            privilege.getUsers().forEach(this::evictUserRedis);
                        }
                    }
                );
        } else if (entity instanceof Role role) {
            roleRepository.findById(role.getId())
                .ifPresentOrElse(
                    persistedRole -> persistedRole.getUsers().forEach(this::evictUserRedis),
                    () -> {
                        if (event.getStatus() == EntityStatus.DELETED) {
                            role.getUsers().forEach(this::evictUserRedis);
                        }
                    }
                );
        }
    }

    private void evictUserRedis(User user) {
        redisUserService.evictUserByEmail(user.getEmail());
    }

}
