package io.github.tek0t0.signage.plan;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Plan settings ({@code signage.plans.*}).
 *
 * @param defaultPlanCode plan every new organization is subscribed to on provisioning
 */
@Validated
@ConfigurationProperties("signage.plans")
record PlanProperties(@NotBlank String defaultPlanCode) {}
