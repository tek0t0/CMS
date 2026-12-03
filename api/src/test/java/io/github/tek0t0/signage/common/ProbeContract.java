package io.github.tek0t0.signage.common;

import com.atlassian.oai.validator.OpenApiInteractionValidator;
import com.atlassian.oai.validator.report.LevelResolver;
import com.atlassian.oai.validator.report.ValidationReport;
import java.nio.file.Path;

/**
 * Validator for the probe contract ({@code src/test/resources/openapi-probe.yaml}), whose shared parts are
 * references into the real {@code contracts/openapi.yaml}. Loaded as a file (tests run in {@code api/}) so
 * its relative {@code $ref}s resolve. Request validation is off: the probes send invalid requests on purpose.
 */
final class ProbeContract {

    static final OpenApiInteractionValidator VALIDATOR = OpenApiInteractionValidator.createForSpecificationUrl(
                    Path.of("src/test/resources/openapi-probe.yaml").toUri().toString())
            .withLevelResolver(LevelResolver.create()
                    .withLevel("validation.request", ValidationReport.Level.IGNORE)
                    .build())
            .build();

    private ProbeContract() {}
}
