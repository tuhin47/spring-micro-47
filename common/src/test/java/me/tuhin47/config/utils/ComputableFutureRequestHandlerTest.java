package me.tuhin47.config.utils;

import io.micrometer.tracing.Tracer;
import me.tuhin47.config.exception.apierror.CustomException;
import me.tuhin47.payload.response.BaseResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

class ComputableFutureRequestHandlerTest {

    @Test
    void propagatesOriginalExceptionAndClearsFailedFutures() {
        ComputableFutureRequestHandler handler = new ComputableFutureRequestHandler(mock(Tracer.class));
        CustomException firstException = new CustomException("First failure", "FIRST_FAILURE", 404);
        handler.addResponse(() -> {
            throw firstException;
        });

        assertSame(firstException, assertThrows(CustomException.class, handler::getResponseList));

        CustomException secondException = new CustomException("Second failure", "SECOND_FAILURE", 500);
        handler.addResponse(() -> {
            throw secondException;
        });

        assertSame(secondException, assertThrows(CustomException.class, handler::getResponseList));
    }

    @Test
    void returnsSuccessfulResponsesWhenAnotherFutureFailsAndErrorsAreIgnored() {
        ComputableFutureRequestHandler handler = new ComputableFutureRequestHandler(mock(Tracer.class));
        handler.addResponse(() -> {
            throw new CustomException("Failure", "FAILURE", 500);
        });
        TestResponse expectedResponse = new TestResponse("success");
        handler.addResponse(() -> ResponseEntity.ok(expectedResponse));

        assertEquals(java.util.Arrays.asList(null, expectedResponse), handler.getResponseList(false));
    }

    @Test
    void keepsResponsesIsolatedAcrossConcurrentCalls() throws Exception {
        CyclicBarrier bothRequestsAdded = new CyclicBarrier(2);
        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            var firstResponse = executor.submit(() -> {
                ComputableFutureRequestHandler handler = new ComputableFutureRequestHandler(mock(Tracer.class));
                handler.addResponse(() -> ResponseEntity.ok(new TestResponse("first")));
                bothRequestsAdded.await(5, TimeUnit.SECONDS);
                return handler.getResponseList();
            });
            var secondResponse = executor.submit(() -> {
                ComputableFutureRequestHandler handler = new ComputableFutureRequestHandler(mock(Tracer.class));
                handler.addResponse(() -> ResponseEntity.ok(new TestResponse("second")));
                bothRequestsAdded.await(5, TimeUnit.SECONDS);
                return handler.getResponseList();
            });

            assertEquals(List.of(new TestResponse("first")), firstResponse.get(5, TimeUnit.SECONDS));
            assertEquals(List.of(new TestResponse("second")), secondResponse.get(5, TimeUnit.SECONDS));
        } finally {
            executor.shutdownNow();
        }
    }

    private record TestResponse(String value) implements BaseResponse {
    }
}