package io.github.tek0t0.signage;

import com.atlassian.oai.validator.OpenApiInteractionValidator;
import com.atlassian.oai.validator.report.LevelResolver;
import com.atlassian.oai.validator.report.ValidationReport;
import java.nio.file.Path;

/**
 * Validator for the real contract ({@code contracts/openapi.yaml}): use it in integration tests with
 * {@code assertThat(result).matches(openApi().isValid(ApiContract.VALIDATOR))} to prove responses match the
 * contract. Loaded as a file (tests run in {@code api/}).
 *
 * <p>The security requirement is not checked: tests authenticate with Spring Security's {@code jwt()}
 * post-processor, which sets the security context directly and sends no {@code Authorization} header.
 */
public final class ApiContract {

    public static final OpenApiInteractionValidator VALIDATOR = OpenApiInteractionValidator.createForSpecificationUrl(
                    Path.of("../contracts/openapi.yaml").toUri().toString())
            .withLevelResolver(LevelResolver.create()
                    .withLevel("validation.request.security.missing", ValidationReport.Level.IGNORE)
                    .build())
            .build();

    private ApiContract() {}
}
