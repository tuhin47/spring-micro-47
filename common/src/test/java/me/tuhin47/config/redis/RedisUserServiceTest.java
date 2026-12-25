package me.tuhin47.config.redis;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

@ExtendWith(MockitoExtension.class)
class RedisUserServiceTest {

    @Mock
    private RedisUserRepo redisUserRepo;

    @Test
    void evictsEmailKeyWithoutCheckingWhetherItExists() {
        RedisUserService redisUserService = new RedisUserService(redisUserRepo);

        redisUserService.evictUserByEmail("user@example.com");

        verify(redisUserRepo).deleteById("user@example.com");
        verifyNoMoreInteractions(redisUserRepo);
    }
}