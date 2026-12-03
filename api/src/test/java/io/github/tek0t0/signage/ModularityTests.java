package io.github.tek0t0.signage;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

/**
 * Checks the module boundaries (ADR-001, coding standards): every direct sub-package of
 * {@code io.github.tek0t0.signage} is a module; modules may only use each other's public API (types in
 * the module's base package, not its sub-packages), and there are no dependency cycles. Reads the compiled
 * classes; no Spring context, so it runs as a fast unit test.
 */
class ModularityTests {

    private static final ApplicationModules MODULES = ApplicationModules.of(SignageApplication.class);

    @Test
    void verifiesModuleBoundaries() {
        MODULES.verify();
    }
}
