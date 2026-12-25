package me.tuhin47.config.decoder;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import feign.Response;
import feign.codec.ErrorDecoder;
import lombok.extern.slf4j.Slf4j;
import me.tuhin47.config.exception.apierror.CustomException;
import org.springframework.http.HttpStatus;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.util.List;

@Slf4j
public class CustomErrorDecoder implements ErrorDecoder {

    @Override
    public Exception decode(String s, Response response) {

        log.info("::{}", response.request().url());
        log.info("::{}", response.request().headers());

        try (var in = response.body().asInputStream()) {
            JsonMapper objectMapper = JsonMapper.builder().build();
            ErrorResponse errorResponse = objectMapper.readValue(in, ErrorResponse.class);
            ApiErrorResponse apiError = errorResponse.apiError();

            return new CustomException(apiError.message(), apiError.status(), response.status());
        } catch (IOException e) {
            throw new CustomException("Internal Server Error", "INTERNAL_SERVER_ERROR", HttpStatus.SERVICE_UNAVAILABLE.value());
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record ErrorResponse(@JsonProperty("apierror") ApiErrorResponse apiError) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record ApiErrorResponse(String debugMessage,
                                    String message,
                                    String status,
                                    List<Object> subErrors,
                                    String timestamp) {
    }
}
