package io.github.tek0t0.signage;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

/**
 * Architecture rules that Spring Modulith cannot express (coding standards). Module boundaries and cycles
 * are checked by {@link ModularityTests}.
 */
class ArchitectureTests {

    /** Modules whose repositories hold tenant data. Add a module here when it gets tenant tables. */
    private static final String[] TENANT_PACKAGES = {
        "io\\.github\\.tek0t0\\.signage\\.media",
        "io\\.github\\.tek0t0\\.signage\\.playlist",
        "io\\.github\\.tek0t0\\.signage\\.screen"
    };

    private static final JavaClasses APPLICATION = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("io.github.tek0t0.signage");

    @Test
    void tenantRepositoriesOnlyExtendTheBareRepository() {
        TenantRepositoryRules.onlyExtendTheBareRepository(TENANT_PACKAGES).check(APPLICATION);
    }

    @Test
    void tenantRepositoryQueriesFilterByOrganization() {
        TenantRepositoryRules.queryMethodsFilterByOrganization(TENANT_PACKAGES).check(APPLICATION);
    }

    // The rules pass on the application while its tenant modules are still empty; these prove they would
    // catch a violation (sample repositories in archsamples.tenant, outside the application packages).

    private static final JavaClasses SAMPLES = new ClassFileImporter().importPackages("archsamples.tenant");

    @Test
    void ruleRejectsRepositoryWithInheritedUnscopedMethods() {
        assertThatThrownBy(() -> TenantRepositoryRules.onlyExtendTheBareRepository("archsamples\\.tenant")
                        .check(SAMPLES))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining(
                        "UnscopedCrudRepository extends org.springframework.data.repository.CrudRepository")
                .hasMessageNotContaining("ScopedRepository extends");
    }

    @Test
    void ruleRejectsQueryWithoutOrganization() {
        assertThatThrownBy(() -> TenantRepositoryRules.queryMethodsFilterByOrganization("archsamples\\.tenant")
                        .check(SAMPLES))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("ScopedRepository.findByName(java.lang.String) does not filter by organization")
                .hasMessageContaining("ScopedRepository.delete(java.util.UUID) does not filter by organization")
                .hasMessageNotContaining("findByIdAndOrganizationId")
                .hasMessageNotContaining("ScopedRepository.save(")
                .hasMessageNotContaining("delete(archsamples");
    }
}
