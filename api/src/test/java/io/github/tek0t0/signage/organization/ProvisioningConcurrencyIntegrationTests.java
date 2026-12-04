package io.github.tek0t0.signage.organization;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.tek0t0.signage.TestcontainersConfiguration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * First login from several tabs at once: parallel first calls must create exactly one organization, and
 * every call must answer with it.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class ProvisioningConcurrencyIntegrationTests {

    private static final int PARALLEL_CALLS = 8;

    @Autowired
    OrganizationService organizationService;

    @Autowired
    JdbcClient jdbcClient;

    @Test
    void parallelFirstCallsCreateExactlyOneOrganization() throws Exception {
        String subject = UUID.randomUUID().toString();
        long organizationsBefore = count("organization");
        long subscriptionsBefore = count("subscription");

        CountDownLatch start = new CountDownLatch(1);
        List<Future<MeResponse>> results = new ArrayList<>();
        try (ExecutorService executor = Executors.newFixedThreadPool(PARALLEL_CALLS)) {
            Callable<MeResponse> firstLogin = () -> {
                start.await();
                return organizationService.me(subject, "owner@example.com", true);
            };
            for (int i = 0; i < PARALLEL_CALLS; i++) {
                results.add(executor.submit(firstLogin));
            }
            start.countDown();
            Set<UUID> organizationIds = new HashSet<>();
            for (Future<MeResponse> result : results) {
                organizationIds.add(result.get().organization().id());
            }

            assertThat(organizationIds).hasSize(1);
        }
        assertThat(count("organization") - organizationsBefore).isEqualTo(1);
        assertThat(count("subscription") - subscriptionsBefore).isEqualTo(1);
        assertThat(jdbcClient
                        .sql("SELECT count(*) FROM membership WHERE external_user_id = :subject")
                        .param("subject", subject)
                        .query(Long.class)
                        .single())
                .isEqualTo(1);
    }

    private long count(String table) {
        return jdbcClient.sql("SELECT count(*) FROM " + table).query(Long.class).single();
    }
}
