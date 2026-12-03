package com.olp.config;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.scheduling.config.TaskManagementConfigUtils;

class PaymentSchedulingBatch67Test {
    @Test
    void configurationRegistersSchedulingProcessor() {
        try (var context = new AnnotationConfigApplicationContext(PaymentScheduling.class)) {
            assertNotNull(context.getBean(PaymentScheduling.class));
            assertTrue(context.containsBean(TaskManagementConfigUtils.SCHEDULED_ANNOTATION_PROCESSOR_BEAN_NAME));
        }
    }
}
