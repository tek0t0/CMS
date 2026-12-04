package io.github.tek0t0.signage;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import java.util.UUID;
import org.springframework.data.repository.Repository;

/**
 * Tenant isolation rules for Spring Data repositories that hold tenant data (BR-1). A repository method
 * without the organization in its query is a cross-tenant leak waiting to happen, so:
 *
 * <ol>
 *   <li>Tenant repositories extend only {@link Repository}. {@code CrudRepository}, {@code JpaRepository}
 *       and friends bring {@code findById(id)} and {@code findAll()}, which ignore the organization.
 *   <li>Every query method they declare filters by organization: its name contains {@code OrganizationId}
 *       ({@code findByIdAndOrganizationId}, {@code countByOrganizationId}, ...). Only {@code save...} and
 *       {@code delete(entity)} are exempt: they write an entity that was loaded through a scoped query.
 * </ol>
 *
 * <p>Statements written with JdbcClient (quota counters, item rewrite) are not covered; review them.
 */
final class TenantRepositoryRules {

    private TenantRepositoryRules() {}

    static ArchRule onlyExtendTheBareRepository(String... tenantPackages) {
        return classes()
                .that(areTenantRepositories(tenantPackages))
                .should(new ArchCondition<>("extend no Spring Data interface other than Repository") {
                    @Override
                    public void check(JavaClass repository, ConditionEvents events) {
                        repository.getAllRawInterfaces().stream()
                                .filter(type -> type.getPackageName().startsWith("org.springframework.data"))
                                .filter(type -> !type.isEquivalentTo(Repository.class))
                                .forEach(type -> events.add(SimpleConditionEvent.violated(
                                        repository,
                                        repository.getName() + " extends " + type.getName()
                                                + ", whose inherited methods are not scoped by organization")));
                    }
                })
                .allowEmptyShould(true);
    }

    static ArchRule queryMethodsFilterByOrganization(String... tenantPackages) {
        return methods()
                .that()
                .areDeclaredInClassesThat(areTenantRepositories(tenantPackages))
                .and(areQueryMethods())
                .should(new ArchCondition<>("filter by organization (name contains OrganizationId)") {
                    @Override
                    public void check(JavaMethod method, ConditionEvents events) {
                        if (!method.getName().contains("OrganizationId")) {
                            events.add(SimpleConditionEvent.violated(
                                    method, method.getFullName() + " does not filter by organization"));
                        }
                    }
                })
                .allowEmptyShould(true);
    }

    private static DescribedPredicate<JavaClass> areTenantRepositories(String... tenantPackages) {
        return DescribedPredicate.describe(
                "are Spring Data repositories in " + String.join(", ", tenantPackages),
                type -> type.isInterface()
                        && type.isAssignableTo(Repository.class)
                        && type.getPackage().getName().matches(String.join("|", tenantPackages)));
    }

    private static DescribedPredicate<JavaMethod> areQueryMethods() {
        return DescribedPredicate.describe(
                "are query methods (not save... or delete(entity))",
                method -> !method.getName().startsWith("save") && !isDeleteOfLoadedEntity(method));
    }

    /** {@code delete(entity)}; {@code delete(UUID id)} is a query by id and must be scoped. */
    private static boolean isDeleteOfLoadedEntity(JavaMethod method) {
        return method.getName().equals("delete")
                && method.getRawParameterTypes().size() == 1
                && !method.getRawParameterTypes().getFirst().isEquivalentTo(UUID.class);
    }
}
