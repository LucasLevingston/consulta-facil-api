package com.consultafacil.core.exception;

import org.junit.jupiter.api.Test;
import org.springframework.dao.InvalidDataAccessApiUsageException;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import static org.assertj.core.api.Assertions.assertThat;

class RequestErrorHandlerTest {

    private final RequestErrorHandler handler = new RequestErrorHandler();

    @Test
    void uploadAboveTheLimitIsContentTooLarge() {
        var response = handler.handle(new MaxUploadSizeExceededException(1), request());

        assertThat(response.getStatusCode().value()).isEqualTo(413);
    }

    @Test
    void dataAccessMisuseWithoutSortParameterStaysAServerError() {
        var response = handler.handle(new InvalidDataAccessApiUsageException("bug"), request());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
    }

    private ServletWebRequest request() {
        return new ServletWebRequest(new MockHttpServletRequest());
    }
}
