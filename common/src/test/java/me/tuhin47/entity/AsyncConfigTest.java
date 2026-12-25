package me.tuhin47.entity;

import org.junit.jupiter.api.Test;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertTrue;

class AsyncConfigTest {

    @Test
    void taskExecutorRunsTasksOnVirtualThreads() throws Exception {
        var executor = new AsyncConfig().taskExecutor();
        CompletableFuture<Boolean> virtualThread = new CompletableFuture<>();
        executor.execute(() -> virtualThread.complete(Thread.currentThread().isVirtual()));

        assertTrue(virtualThread.get(5, TimeUnit.SECONDS));
    }
}