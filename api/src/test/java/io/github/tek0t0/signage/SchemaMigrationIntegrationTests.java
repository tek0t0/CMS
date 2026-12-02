package io.github.tek0t0.signage;

import static org.assertj.core.api.Assertions.assertThat;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class SchemaMigrationIntegrationTests {

    private static final long MB = 1024L * 1024;

    private final JdbcClient jdbcClient;
    private final Flyway flyway;

    @Autowired
    SchemaMigrationIntegrationTests(JdbcClient jdbcClient, Flyway flyway) {
        this.jdbcClient = jdbcClient;
        this.flyway = flyway;
    }

    @Test
    void flywayAppliesV1() {
        var current = flyway.info().current();

        assertThat(current).isNotNull();
        assertThat(current.getVersion().getVersion()).isEqualTo("1");
    }

    @Test
    void freePlanIsSeeded() {
        var plan = jdbcClient.sql("""
                        SELECT max_screens, total_storage_bytes, max_image_bytes, max_video_bytes, show_watermark
                        FROM plan
                        WHERE code = 'FREE'
                        """).query(PlanRow.class).single();

        assertThat(plan.maxScreens()).isEqualTo(3);
        assertThat(plan.totalStorageBytes()).isEqualTo(500 * MB);
        assertThat(plan.maxImageBytes()).isEqualTo(10 * MB);
        assertThat(plan.maxVideoBytes()).isEqualTo(50 * MB);
        assertThat(plan.showWatermark()).isTrue();
    }

    record PlanRow(
            int maxScreens, long totalStorageBytes, long maxImageBytes, long maxVideoBytes, boolean showWatermark) {}
}
