package com.olp;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class OnlineLearningApplicationBatch258Test {
    @Test void mainRejectsMalformedCommandLineWithoutStartingContext() {
        RuntimeException error = assertThrows(RuntimeException.class,
                () -> OnlineLearningApplication.main(new String[]{"--"}));
        Throwable cause = error;
        boolean invalidArgument = false;
        while (cause != null) {
            if (cause instanceof IllegalArgumentException && cause.getMessage() != null
                    && cause.getMessage().contains("Invalid argument syntax")) {
                invalidArgument = true;
                break;
            }
            cause = cause.getCause();
        }
        assertTrue(invalidArgument, "Expected malformed command-line argument: " + error);
    }
}
