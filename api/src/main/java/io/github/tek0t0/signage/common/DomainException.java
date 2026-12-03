package io.github.tek0t0.signage.common;

/**
 * Base class of all business errors. {@link ApiExceptionHandler} turns it into a Problem Details response
 * with the exception's {@link ErrorCode} and HTTP status.
 *
 * <p>The message becomes the client-visible {@code detail} of the response. Never put internal details,
 * another organization's data or credentials in it.
 */
public abstract class DomainException extends RuntimeException {
    private final ErrorCode code;

    protected DomainException(ErrorCode code, String detail) {
        super(detail);
        this.code = code;
    }

    public ErrorCode code() {
        return this.code;
    }
}
