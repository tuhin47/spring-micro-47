package me.tuhin47.config.utils;

import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.tuhin47.payload.response.BaseResponse;
import org.springframework.context.annotation.Scope;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import static org.springframework.beans.factory.config.ConfigurableBeanFactory.SCOPE_PROTOTYPE;

@Slf4j
@RequiredArgsConstructor
@Component
@Scope(value = SCOPE_PROTOTYPE)
public class ComputableFutureRequestHandler {

    private final Tracer tracer;
    private final List<CompletableFuture> completableFutures = new ArrayList<>();
    private boolean throwError = true;

    public void init() {
        completableFutures.clear();
    }

    public <T extends BaseResponse> CompletableFuture<ResponseEntity<T>> addResponse(Supplier<ResponseEntity<T>> response) {
        CompletableFuture<ResponseEntity<T>> computableFutureResponse = getComputableFutureResponse(response);
        completableFutures.add(computableFutureResponse);
        return computableFutureResponse;
    }


    public List<BaseResponse> getResponseList() {
        return getResponseList(HttpStatus.OK, true);
    }

    public List<BaseResponse> getResponseList(boolean throwError) {
        return getResponseList(HttpStatus.OK, throwError);
    }

    public List<BaseResponse> getResponseList(HttpStatus status, boolean throwError) {
        try {
            this.throwError = throwError;
            joinAll();
            return completableFutures.stream().map(future -> {
                                         try {
                                             return getResponseFromResponseEntity(future, status);
                                         } catch (CompletionException exception) {
                                             if (throwError) {
                                                 throw exception;
                                             }
                                             return null;
                                         }
                                     })
                                     .collect(Collectors.toList());
        } finally {
            destroy();
        }
    }

    public void joinAll() {
        try {
            CompletableFuture.allOf(completableFutures.toArray(new CompletableFuture[0])).join();
        } catch (CompletionException exception) {
            if (throwError) {
                Throwable cause = exception.getCause();
                if (cause instanceof RuntimeException runtimeException) {
                    throw runtimeException;
                }
                if (cause instanceof Error error) {
                    throw error;
                }
                throw exception;
            }

        }
    }

    public void destroy() {
        completableFutures.clear();
    }

    public static BaseResponse getResponseFromResponseEntity(CompletableFuture<ResponseEntity<BaseResponse>> responseFuture, HttpStatus status) {
        ResponseEntity<BaseResponse> entity = responseFuture.join();
        return entity.getStatusCode() == status ? entity.getBody() : null;
    }

    private <T extends BaseResponse> CompletableFuture<ResponseEntity<T>> getComputableFutureResponse(Supplier<ResponseEntity<T>> response) {
        RequestAttributes requestAttributes = RequestContextHolder.getRequestAttributes();
        Span span = tracer.currentSpan();
        return CompletableFuture.supplyAsync(() -> {
            try (Tracer.SpanInScope _ = tracer.withSpan(span)) {
                log.debug("setting request attributes");
                RequestContextHolder.setRequestAttributes(requestAttributes);
                return response.get();
            } finally {
                RequestContextHolder.resetRequestAttributes();
            }
        });
    }
}
