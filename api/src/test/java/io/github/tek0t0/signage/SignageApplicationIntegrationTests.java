package io.github.tek0t0.signage;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class SignageApplicationIntegrationTests {

    @Test
    void contextLoads() {}
}
