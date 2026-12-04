package com.lms.architecture;

import com.lms.LmsApplication;
import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

import static org.assertj.core.api.Assertions.assertThat;

class ModularityTest {

    private final ApplicationModules modules = ApplicationModules.of(LmsApplication.class);

    @Test
    void declaresExactlyTheExpectedModules() {
        assertThat(modules.stream().map(module -> module.getIdentifier().toString()))
                .containsExactlyInAnyOrder(
                        "identity", "course", "media", "learning", "assessment", "engagement",
                        "payment", "promotion", "review", "flashcard", "shared");
    }

    @Test
    void modulesRespectBoundaries() {
        modules.verify();
    }
}
