package io.github.tek0t0.signage.organization;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class OrganizationServiceTests {

    @Test
    void organizationNameComesFromTheEmailLocalPart() {
        assertThat(OrganizationService.organizationNameFor("anna@example.com")).isEqualTo("anna's organization");
    }

    @Test
    void organizationNameHasAFallbackWithoutUsableEmail() {
        assertThat(OrganizationService.organizationNameFor(null)).isEqualTo("My organization");
        assertThat(OrganizationService.organizationNameFor("@example.com")).isEqualTo("My organization");
        assertThat(OrganizationService.organizationNameFor("no-at-sign")).isEqualTo("My organization");
    }

    @Test
    void organizationNameIsCappedAt100Characters() {
        String longEmail = "a".repeat(200) + "@example.com";

        assertThat(OrganizationService.organizationNameFor(longEmail)).hasSize(100);
    }
}
