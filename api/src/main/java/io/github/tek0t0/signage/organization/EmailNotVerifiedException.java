package io.github.tek0t0.signage.organization;

import io.github.tek0t0.signage.common.DomainException;
import io.github.tek0t0.signage.common.ErrorCode;

/** A new user without a verified email tried to get an organization (403 {@code EMAIL_NOT_VERIFIED}). */
class EmailNotVerifiedException extends DomainException {
    EmailNotVerifiedException() {
        super(ErrorCode.EMAIL_NOT_VERIFIED, "Verify your email address before you start.");
    }
}
