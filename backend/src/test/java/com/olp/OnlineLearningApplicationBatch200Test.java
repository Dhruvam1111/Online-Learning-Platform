package com.olp;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class OnlineLearningApplicationBatch200Test {
    @Test void applicationConfigurationCanBeConstructed(){assertNotNull(new OnlineLearningApplication());assertTrue(OnlineLearningApplication.class.isAnnotationPresent(org.springframework.boot.autoconfigure.SpringBootApplication.class));}
}
