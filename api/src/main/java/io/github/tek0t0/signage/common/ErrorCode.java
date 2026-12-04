package io.github.tek0t0.signage.common;

import org.springframework.http.HttpStatus;

/**
 * Stable error codes returned in the {@code code} field of Problem Details responses. Mirrors the
 * {@code ErrorCode} enum in {@code contracts/openapi.yaml}: add a code to the contract first, and add it
 * here only when the backend starts returning it.
 */
public enum ErrorCode {
    VALIDATION_FAILED(HttpStatus.BAD_REQUEST),
    NOT_FOUND(HttpStatus.NOT_FOUND),
    UNAUTHENTICATED(HttpStatus.UNAUTHORIZED),
    FORBIDDEN(HttpStatus.FORBIDDEN),
    EMAIL_NOT_VERIFIED(HttpStatus.FORBIDDEN),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR);

    private final HttpStatus status;

    ErrorCode(HttpStatus status) {
        this.status = status;
    }

    public HttpStatus status() {
        return this.status;
    }
}
