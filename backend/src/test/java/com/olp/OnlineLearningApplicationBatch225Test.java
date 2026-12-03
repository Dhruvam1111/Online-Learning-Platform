package com.olp;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import static org.junit.jupiter.api.Assertions.*;

class OnlineLearningApplicationBatch225Test {
    @Test
    void applicationIsInstantiableAndConfiguredForSpringBoot() {
        assertNotNull(new OnlineLearningApplication());
        assertTrue(OnlineLearningApplication.class.isAnnotationPresent(SpringBootApplication.class));
    }
}
