package io.github.tek0t0.signage;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

// Throwaway (F-06): proves that a failing test blocks the merge. Never merged.
class CiBlocksFailingTestTests {

    @Test
    void failsOnPurpose() {
        assertThat(1 + 1).isEqualTo(3);
    }
}
