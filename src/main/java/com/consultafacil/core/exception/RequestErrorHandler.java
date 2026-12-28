package com.consultafacil.core.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.InvalidDataAccessApiUsageException;
import org.springframework.data.core.PropertyReferenceException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;

/** Runs before {@link GlobalExceptionHandler}, whose catch-all would answer these with 500. */
@Slf4j
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestErrorHandler {

    @ExceptionHandler({ServiceUnavailableException.class, MultipartException.class,
            PropertyReferenceException.class, InvalidDataAccessApiUsageException.class})
    public ResponseEntity<ErrorResponse> handle(Exception ex, WebRequest request) {
        HttpStatus status = statusFor(ex, request);
        if (status == HttpStatus.INTERNAL_SERVER_ERROR) {
            log.error("Unexpected error", ex);
        } else {
            log.warn("Request rejected: {}", ex.getMessage());
        }
        String message = ex instanceof ServiceUnavailableException ? ex.getMessage() : status.getReasonPhrase();
        ErrorResponse body = new ErrorResponse(status, message, request.getDescription(false).replace("uri=", ""));
        return new ResponseEntity<>(body, status);
    }

    private HttpStatus statusFor(Exception ex, WebRequest request) {
        if (ex instanceof ServiceUnavailableException) return HttpStatus.SERVICE_UNAVAILABLE;
        if (ex instanceof MaxUploadSizeExceededException) return HttpStatus.valueOf(413);
        if (ex instanceof MultipartException || ex instanceof PropertyReferenceException) return HttpStatus.BAD_REQUEST;
        // A sort field unknown to a JPQL query only fails when the query is built.
        return request.getParameter("sort") != null ? HttpStatus.BAD_REQUEST : HttpStatus.INTERNAL_SERVER_ERROR;
    }
}
