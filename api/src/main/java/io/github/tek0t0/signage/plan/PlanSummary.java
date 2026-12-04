package io.github.tek0t0.signage.plan;

/**
 * The plan an organization is on, for display. Code that enforces limits checks entitlements, never the
 * plan code.
 */
public record PlanSummary(String code) {}
