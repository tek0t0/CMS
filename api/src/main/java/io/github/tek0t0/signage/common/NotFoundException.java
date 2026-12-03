package io.github.tek0t0.signage.common;

public class NotFoundException extends DomainException {
    public NotFoundException() {
        super(ErrorCode.NOT_FOUND, "The requested resource was not found.");
    }
}
